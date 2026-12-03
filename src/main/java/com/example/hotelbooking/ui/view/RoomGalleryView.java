package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Guest room gallery. Every room is presented as a photograph card with its category,
 * floor, capacity and nightly rate, mirroring the visual language of the console.
 */
public final class RoomGalleryView extends VBox {

    private final FlowPane grid = new FlowPane();
    private final Label summary = new Label();
    private final Label message = new Label();
    private Consumer<Room> bookHandler = room -> { };

    public RoomGalleryView() {
        getStyleClass().add("content");
        setSpacing(18);

        Label eyebrow = new Label("THE HOUSE");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Our rooms");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Every room photographed by the house. Choose the one that fits "
                + "your stay and start a reservation.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        summary.getStyleClass().add("chip");
        HBox heading = new HBox(12, summary);
        heading.setAlignment(Pos.CENTER_LEFT);

        message.getStyleClass().add("form-message");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        grid.setHgap(16);
        grid.setVgap(16);
        grid.setPrefWrapLength(860);
        grid.getStyleClass().add("room-grid");

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("reservation-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(eyebrow, title, subtitle, heading, message, scroll);
    }

    public void setBookHandler(Consumer<Room> bookHandler) {
        this.bookHandler = bookHandler == null ? room -> { } : bookHandler;
    }

    public void setRooms(List<Room> rooms, Map<RoomType, Path> images) {
        grid.getChildren().clear();
        if (rooms.isEmpty()) {
            Label empty = new Label("No rooms are available right now.");
            empty.getStyleClass().add("page-subtitle");
            grid.getChildren().add(empty);
            summary.setText("0 rooms");
            return;
        }
        summary.setText(rooms.size() + (rooms.size() == 1 ? " room" : " rooms") + "  \u00b7  3 floors");
        for (Room room : rooms) {
            grid.getChildren().add(card(room, images.get(room.type())));
        }
    }

    private VBox card(Room room, Path image) {
        Label type = new Label(room.type().label());
        type.getStyleClass().add("chip");

        Label meta = new Label("Floor " + room.floor() + "  \u00b7  "
                + room.capacity() + (room.capacity() == 1 ? " guest" : " guests"));
        meta.getStyleClass().add("room-meta");

        Label price = new Label("$" + String.format(Locale.ROOT, "%.2f", room.nightlyRateCents() / 100.0)
                + " / night");
        price.getStyleClass().add("room-price");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, type, spacer);
        top.setAlignment(Pos.CENTER_LEFT);

        Label number = new Label("Room " + room.number());
        number.getStyleClass().add("room-title");

        Button book = new Button("Book this room");
        book.getStyleClass().add("primary-button");
        book.setMaxWidth(Double.MAX_VALUE);
        book.setOnAction(event -> bookHandler.accept(room));

        VBox body = new VBox(7, top, number, meta, price, book);
        body.getStyleClass().add("room-body");

        VBox card = new VBox(RoomPreview.photo(image, 268, 164), body);
        card.getStyleClass().add("room-card");
        card.setPrefWidth(268);
        return card;
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("form-message", "form-message-error");
        message.getStyleClass().add(error ? "form-message-error" : "form-message");
    }
}
