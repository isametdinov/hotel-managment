package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.application.service.ProfileService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.application.service.UserReservationService;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.validation.ReservationInput;
import com.example.hotelbooking.ui.validation.ReservationInputValidator;
import com.example.hotelbooking.ui.validation.ValidationOutcome;
import com.example.hotelbooking.ui.view.NewReservationView;
import javafx.scene.Node;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Validates the reservation form and performs the booking through the application
 * service. The availability answer produced here is never trusted: the service
 * re-checks inside the database transaction.
 */
public final class NewReservationController {

    private final BookingService bookingService;
    private final UserReservationService userReservationService;
    private final ProfileService profileService;
    private final SessionManager sessionManager;
    private final UiExecutor uiExecutor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final ReservationInputValidator validator = new ReservationInputValidator();
    private final NewReservationView view = new NewReservationView();

    public NewReservationController(BookingService bookingService,
                                    UserReservationService userReservationService,
                                    ProfileService profileService,
                                    SessionManager sessionManager,
                                    UiExecutor uiExecutor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.userReservationService = Objects.requireNonNull(userReservationService, "userReservationService");
        this.profileService = Objects.requireNonNull(profileService, "profileService");
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        view.confirmButton().setOnAction(event -> submit());
        loadRooms();
    }

    public Node view() {
        return view;
    }

    public void prefill(LocalDate checkIn, LocalDate checkOut, Room room) {
        view.clearResult();
        view.showMessage("", false);
        view.setStay(checkIn, checkOut);
        view.selectRoom(room);
    }

    public void refreshProfile() {
        if (!sessionManager.isAuthenticated()) {
            return;
        }
        view.setBusy(true);
        uiExecutor.submit(() -> new ProfileBookingDetails(
                        sessionManager.requireUser().fullName(),
                        sessionManager.requireUser().email(),
                        profileService.currentProfile().phone()),
                details -> {
                    view.prefillGuestDetails(details.name(), details.email(), details.phone());
                    view.setSaveDetailsAvailable(true);
                    view.setBusy(false);
                }, failure -> {
                    view.setBusy(false);
                    view.setSaveDetailsAvailable(true);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void loadRooms() {
        view.setBusy(true);
        uiExecutor.submit(bookingService::listRooms,
                rooms -> {
                    view.setRooms(rooms.stream().filter(Room::isActive).toList());
                    view.setBusy(false);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void submit() {
        ReservationInput input = new ReservationInput(
                view.guestName(),
                view.guestEmail(),
                view.guestPhone(),
                view.checkIn(),
                view.checkOut(),
                view.selectedRoom());

        ValidationOutcome outcome = validator.validate(input);
        view.showIssues(outcome.issues());
        if (!outcome.isValid()) {
            view.clearResult();
            return;
        }

        view.setBusy(true);
        view.clearResult();
        view.showMessage("", false);
        boolean saveDetails = view.shouldSaveDetails();

        uiExecutor.submit(() -> {
                    var result = userReservationService.reserve(
                            outcome.guest(), outcome.room().id(), outcome.stay());
                    String feedback = "Reservation saved. Use Copy ID to keep the booking reference.";
                    if (saveDetails) {
                        try {
                            String[] name = outcome.guest().name().split("\\s+", 2);
                            String firstName = name[0];
                            String lastName = name.length > 1 ? name[1]
                                    : sessionManager.requireUser().lastName();
                            var currentProfile = profileService.currentProfile();
                            profileService.update(firstName, lastName, outcome.guest().phone(),
                                    currentProfile.country(), currentProfile.city(), currentProfile.address());
                            feedback = "Reservation saved and reusable profile details updated.";
                        } catch (RuntimeException profileFailure) {
                            feedback = "Reservation saved, but profile details could not be updated: "
                                    + errors.messageFor(profileFailure);
                        }
                    }
                    return new BookingOutcome(result, feedback);
                },
                outcomeResult -> {
                    view.setBusy(false);
                    view.showResult(outcomeResult.booking().reservation());
                    view.showMessage(outcomeResult.feedback(), false);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private record ProfileBookingDetails(String name, String email, String phone) { }

    private record BookingOutcome(com.example.hotelbooking.application.result.BookingResult booking,
                                  String feedback) { }
}
