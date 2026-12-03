package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.application.service.UserReservationService;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.navigation.NavSection;
import com.example.hotelbooking.ui.navigation.Navigator;
import com.example.hotelbooking.ui.view.PersonalDashboardView;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** Personal overview wired to the active session, the guest's stays and the house photos. */
public final class PersonalDashboardController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final int FEATURED_ROOMS = 4;

    private final UserReservationService reservations;
    private final BookingService bookingService;
    private final RoomImageRepository roomImages;
    private final UiExecutor executor;
    private final PersonalDashboardView view = new PersonalDashboardView();

    public PersonalDashboardController(UserReservationService reservations,
                                       BookingService bookingService,
                                       RoomImageRepository roomImages,
                                       SessionManager session,
                                       UiExecutor executor,
                                       Navigator navigator) {
        this.reservations = Objects.requireNonNull(reservations, "reservations must not be null");
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService must not be null");
        this.roomImages = Objects.requireNonNull(roomImages, "roomImages must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        view.welcome(session.requireUser().firstName());
        view.bookButton().setOnAction(event -> navigator.show(NavSection.NEW_RESERVATION));
        view.reservationsButton().setOnAction(event -> navigator.show(NavSection.MY_RESERVATIONS));
        view.profileButton().setOnAction(event -> navigator.show(NavSection.PROFILE));
        view.setRoomHandler(room -> {
            if (room == null) {
                navigator.show(NavSection.ROOMS);
            } else {
                navigator.startReservation(LocalDate.now(), LocalDate.now().plusDays(1), room);
            }
        });
        loadNextStay();
        loadFeaturedRooms();
    }

    public PersonalDashboardView view() {
        return view;
    }

    private void loadNextStay() {
        executor.submit(reservations::myReservations, list -> list.stream()
                        .filter(Reservation::isBlocking)
                        .filter(reservation -> !reservation.stay().checkOut().isBefore(LocalDate.now()))
                        .min(Comparator.comparing(reservation -> reservation.stay().checkIn()))
                        .ifPresentOrElse(this::showStay,
                                () -> view.upcoming("No upcoming reservation",
                                        "Browse the house and pick your first room.")),
                failure -> view.upcoming("Upcoming stay could not be loaded.",
                        "Your reservations are still saved in My reservations."));
    }

    private void showStay(Reservation reservation) {
        long nights = ChronoUnit.DAYS.between(
                reservation.stay().checkIn(), reservation.stay().checkOut());
        view.upcoming("Room " + reservation.room().number() + "  \u00b7  "
                        + reservation.stay().checkIn().format(DATE) + " \u2014 "
                        + reservation.stay().checkOut().format(DATE),
                nights + (nights == 1 ? " night" : " nights") + "  \u00b7  "
                        + reservation.room().type().label() + "  \u00b7  $"
                        + String.format(Locale.ROOT, "%.2f", reservation.totalPriceCents() / 100.0)
                        + " total  \u00b7  " + reservation.status().label());
    }

    private void loadFeaturedRooms() {
        executor.submit(() -> new Featured(
                        bookingService.listRooms().stream().filter(Room::isActive).toList(),
                        roomImages.imagesByType()),
                featured -> view.setFeaturedRooms(featuredRoomSelection(featured), featured.images()),
                failure -> view.setFeaturedRooms(List.of(), Map.of()));
    }

    /** Rooms with a photograph first, then the rest, capped so the strip stays a strip. */
    private static List<Room> featuredRoomSelection(Featured featured) {
        Stream<Room> withPhoto = featured.rooms().stream()
                .filter(room -> featured.images().containsKey(room.type()));
        Stream<Room> withoutPhoto = featured.rooms().stream()
                .filter(room -> !featured.images().containsKey(room.type()));
        return Stream.concat(withPhoto, withoutPhoto).limit(FEATURED_ROOMS).toList();
    }

    private record Featured(List<Room> rooms, Map<RoomType, Path> images) { }
}
