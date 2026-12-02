package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.RoomListView;
import javafx.scene.Node;

import java.util.Objects;

/**
 * Loads the room list and performs the room management actions off the JavaFX thread,
 * reporting failures in the view.
 */
public final class RoomController {

    private final BookingService bookingService;
    private final UiExecutor uiExecutor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final RoomListView view = new RoomListView();

    public RoomController(BookingService bookingService, UiExecutor uiExecutor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        view.addButton().setOnAction(event -> addRoom());
        view.saveTypeButton().setOnAction(event -> saveCategory());
        view.toggleActiveButton().setOnAction(event -> toggleActive());
        view.refreshButton().setOnAction(event -> reload());
        reload();
    }

    public Node view() {
        return view;
    }

    public void reload() {
        view.setBusy(true);
        uiExecutor.submit(bookingService::listRooms,
                rooms -> {
                    view.setBusy(false);
                    view.setRooms(rooms);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void addRoom() {
        String number = view.roomNumber();
        RoomType type = view.selectedNewType();
        view.setBusy(true);
        view.showMessage("", false);
        uiExecutor.submit(
                () -> bookingService.addRoom(number, type),
                room -> {
                    view.setBusy(false);
                    view.clearNumberField();
                    view.showMessage("Room " + room.number() + " added as " + room.type().label() + ".", false);
                    reload();
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void saveCategory() {
        Room room = view.selectedRoom();
        RoomType type = view.selectedType();
        if (room == null || type == null) {
            return;
        }
        view.setBusy(true);
        view.showMessage("", false);
        uiExecutor.submit(
                () -> bookingService.changeRoomType(room.id(), type),
                updated -> {
                    view.setBusy(false);
                    view.showMessage("Room " + updated.number() + " is now " + updated.type().label() + ".", false);
                    reload();
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void toggleActive() {
        Room room = view.selectedRoom();
        if (room == null) {
            return;
        }
        boolean activate = !room.isActive();
        view.setBusy(true);
        view.showMessage("", false);
        uiExecutor.submit(
                () -> bookingService.setRoomActive(room.id(), activate),
                updated -> {
                    view.setBusy(false);
                    view.showMessage("Room " + updated.number() + " is now "
                            + (updated.isActive() ? "active" : "inactive") + ".", false);
                    reload();
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }
}
