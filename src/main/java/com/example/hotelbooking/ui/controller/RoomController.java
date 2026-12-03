package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.RoomListView;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Loads the room inventory with its photographs, performs room management off the
 * JavaFX thread and copies administrator-chosen images into application storage.
 */
public final class RoomController {

    private final BookingService bookingService;
    private final RoomImageRepository roomImages;
    private final UiExecutor uiExecutor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final RoomListView view = new RoomListView();

    public RoomController(BookingService bookingService, RoomImageRepository roomImages,
                          UiExecutor uiExecutor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.roomImages = Objects.requireNonNull(roomImages, "roomImages");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        view.setChoosePhotoHandler(this::choosePhoto);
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
        uiExecutor.submit(() -> new RoomData(bookingService.listRooms(), roomImages.imagesByType()),
                data -> {
                    view.setBusy(false);
                    view.setRooms(data.rooms(), data.images());
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void choosePhoto(RoomType type) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a photo for the " + type.label() + " rooms");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        Window window = view.getScene() == null ? null : view.getScene().getWindow();
        File chosen = chooser.showOpenDialog(window);
        if (chosen == null) {
            return;
        }
        Path source = chosen.toPath();
        view.setBusy(true);
        view.showMessage("", false);
        uiExecutor.submit(() -> roomImages.store(type, source),
                stored -> {
                    view.setBusy(false);
                    view.showMessage("Photo saved for every " + type.label() + " room.", false);
                    reload();
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(messageFor(failure), true);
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
                    view.showMessage("Room " + room.number() + " added as " + room.type().label()
                            + ". Upload its photo from the room card.", false);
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
                            + (updated.isActive() ? "active" : "out of service") + ".", false);
                    reload();
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    /** Photo problems are actionable, so their own message is shown instead of a generic one. */
    private String messageFor(Throwable failure) {
        if (failure instanceof IllegalArgumentException && failure.getMessage() != null) {
            return failure.getMessage();
        }
        return errors.messageFor(failure);
    }

    private record RoomData(List<Room> rooms, Map<RoomType, Path> images) { }
}
