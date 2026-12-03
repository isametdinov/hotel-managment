package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.navigation.NavSection;
import com.example.hotelbooking.ui.navigation.Navigator;
import com.example.hotelbooking.ui.view.AdminDashboardView;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Loads the administrator overview from rooms, photos and all reservations. */
public final class AdminDashboardController {

    private final BookingService bookingService;
    private final RoomImageRepository roomImages;
    private final SessionManager session;
    private final UiExecutor executor;
    private final Navigator navigator;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final AdminDashboardView view = new AdminDashboardView();

    public AdminDashboardController(BookingService bookingService, RoomImageRepository roomImages,
                                    SessionManager session, UiExecutor executor, Navigator navigator) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.roomImages = Objects.requireNonNull(roomImages, "roomImages");
        this.session = Objects.requireNonNull(session, "session");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        view.refreshButton().setOnAction(event -> reload());
        view.setOpenRoomsHandler(() -> navigator.show(NavSection.ADMIN_ROOMS));
        view.setOpenReservationsHandler(() -> navigator.show(NavSection.ADMIN_RESERVATIONS));
        reload();
    }

    public AdminDashboardView view() {
        return view;
    }

    public void reload() {
        String adminName = session.currentAdmin().map(admin -> admin.displayName()).orElse("Administrator");
        executor.submit(() -> new Snapshot(bookingService.listRooms(),
                        bookingService.listAllReservations(), roomImages.imagesByType()),
                snapshot -> view.setData(snapshot.rooms(), snapshot.reservations(),
                        snapshot.images(), adminName),
                failure -> view.setData(List.of(), List.of(), Map.of(), adminName));
    }

    private record Snapshot(List<Room> rooms, List<Reservation> reservations,
                            Map<RoomType, Path> images) { }
}
