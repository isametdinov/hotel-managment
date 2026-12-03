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

/** Signed-in guest overview: the next stay, direct actions and the house in pictures. */
public final class PersonalDashboardView extends VBox {

    private final Label welcome = new Label();
    private final Label upcoming = new Label("No upcoming reservation");
    private final Label upcomingDetail = new Label("Browse the house and pick your first room.");
    private final Button bookButton = new Button("Book a room");
    private final Button reservationsButton = new Button("My reservations");
    private final Button profileButton = new Button("Edit profile");
    private final FlowPane roomStrip = new FlowPane();
    private Consumer<Room> roomHandler = room -> { };

    public PersonalDashboardView() {
        getStyleClass().add("content");
        setSpacing(18);

        Label eyebrow = new Label("LAQUE GUEST SERVICES");
        eyebrow.getStyleClass().add("eyebrow");
        welcome.getStyleClass().add("page-title");

        Label subtitle = new Label("Your reservations, your next stay and the rooms of the house, together.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        upcoming.getStyleClass().add("hero-title");
        upcomingDetail.getStyleClass().add("hero-copy");
        upcomingDetail.setWrapText(true);

        Label stayLabel = new Label("YOUR NEXT STAY");
        stayLabel.getStyleClass().add("eyebrow");

        bookButton.getStyleClass().add("primary-button");
        reserves(reservationsButton);
        reserves(profileButton);

        VBox stayPanel = new VBox(8, stayLabel, upcoming, upcomingDetail);
        stayPanel.getStyleClass().add("hero-card");
        stayPanel.setMaxWidth(Double.MAX_VALUE);

        HBox actions = new HBox(10, bookButton, reservationsButton, profileButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        Label roomsTitle = new Label("Rooms to book");
        roomsTitle.getStyleClass().add("section-title");
        Button allRooms = new Button("See all rooms");
        allRooms.getStyleClass().add("text-button");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox roomsHeader = new HBox(8, roomsTitle, spacer, allRooms);
        roomsHeader.setAlignment(Pos.CENTER_LEFT);
        allRooms.setOnAction(event -> roomHandler.accept(null));

        roomStrip.setHgap(14);
        roomStrip.setPrefWrapLength(860);
        ScrollPane strip = new ScrollPane(roomStrip);
        strip.setFitToWidth(true);
        strip.setMaxHeight(268);
        strip.getStyleClass().add("reservation-scroll");

        getChildren().addAll(eyebrow, welcome, subtitle, stayPanel, actions, roomsHeader, strip);
    }

    private static void reserves(Button button) {
        button.getStyleClass().add("outline-button");
    }

    public void welcome(String firstName) {
        welcome.setText("Welcome back, " + firstName);
    }

    public void upcoming(String summary, String detail) {
        upcoming.setText(summary == null || summary.isBlank() ? "No upcoming reservation" : summary);
        upcomingDetail.setText(detail == null || detail.isBlank()
                ? "Browse the house and pick your first room." : detail);
    }

    public void setRoomHandler(Consumer<Room> handler) {
        this.roomHandler = handler == null ? room -> { } : handler;
    }

    public void setFeaturedRooms(List<Room> rooms, Map<RoomType, Path> images) {
        roomStrip.getChildren().clear();
        for (Room room : rooms) {
            Path image = images.get(room.type());
            Label name = new Label("Room " + room.number());
            name.getStyleClass().add("room-title");
            Label meta = new Label(room.type().label() + "  \u00b7  $"
                    + String.format(Locale.ROOT, "%.0f", room.nightlyRateCents() / 100.0) + " / night");
            meta.getStyleClass().add("room-meta");
            VBox body = new VBox(4, name, meta);
            body.getStyleClass().add("room-body");
            VBox card = new VBox(RoomPreview.photo(image, 220, 126), body);
            card.getStyleClass().add("room-card");
            card.setPrefWidth(220);
            card.setOnMouseClicked(event -> roomHandler.accept(room));
            roomStrip.getChildren().add(card);
        }
    }

    public Button bookButton() { return bookButton; }
    public Button reservationsButton() { return reservationsButton; }
    public Button profileButton() { return profileButton; }
}
