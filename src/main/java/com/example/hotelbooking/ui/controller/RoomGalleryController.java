package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.navigation.Navigator;
import com.example.hotelbooking.ui.view.RoomGalleryView;
import javafx.scene.Node;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Loads active rooms together with the photographs the administrator uploaded. */
public final class RoomGalleryController {

    private final BookingService bookingService;
    private final RoomImageRepository roomImages;
    private final UiExecutor uiExecutor;
    private final Navigator navigator;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final RoomGalleryView view = new RoomGalleryView();

    public RoomGalleryController(BookingService bookingService, RoomImageRepository roomImages,
                                 UiExecutor uiExecutor, Navigator navigator) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.roomImages = Objects.requireNonNull(roomImages, "roomImages");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        view.setBookHandler(room -> navigator.startReservation(
                LocalDate.now(), LocalDate.now().plusDays(1), room));
        reload();
    }

    public Node view() {
        return view;
    }

    public void reload() {
        uiExecutor.submit(() -> new GalleryData(
                        bookingService.listRooms().stream().filter(Room::isActive).toList(),
                        roomImages.imagesByType()),
                data -> {
                    view.setRooms(data.rooms(), data.images());
                    view.showMessage("", false);
                },
                failure -> view.showMessage(errors.messageFor(failure), true));
    }

    private record GalleryData(List<Room> rooms, Map<RoomType, Path> images) { }
}
