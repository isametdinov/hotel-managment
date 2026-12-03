package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.Room;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Administrator landing page: the numbers that matter for the house today, the next
 * arrivals and which rooms still need a photograph.
 */
public final class AdminDashboardView extends VBox {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM");

    private final Label greeting = new Label("Operations overview");
    private final HBox stats = new HBox(14);
    private final VBox upcoming = new VBox(8);
    private final VBox coverageList = new VBox(6);
    private final ProgressBar coverageBar = new ProgressBar(0);
    private final Label coverageLabel = new Label();
    private final Label occupancyValue = new Label("0%");
    private final Label occupancyCopy = new Label("No stays in house today.");
    private final Button refreshButton = new Button("Refresh");
    private final Button manageRoomsButton = new Button("Manage rooms");
    private final Button allReservationsButton = new Button("All reservations");
    private Runnable openRooms = () -> { };
    private Runnable openReservations = () -> { };

    public AdminDashboardView() {
        getStyleClass().add("content");
        setSpacing(18);

        Label eyebrow = new Label("ADMIN CONSOLE");
        eyebrow.getStyleClass().add("eyebrow");
        greeting.getStyleClass().add("page-title");
        Label subtitle = new Label("Rooms, photographs and every reservation in one place.");
        subtitle.getStyleClass().add("page-subtitle");

        refreshButton.getStyleClass().add("outline-button");
        refreshButton.setMinWidth(Region.USE_PREF_SIZE);
        VBox titles = new VBox(4, eyebrow, greeting, subtitle);
        BorderPane header = new BorderPane();
        header.setLeft(titles);
        header.setRight(refreshButton);
        BorderPane.setAlignment(refreshButton, Pos.TOP_RIGHT);

        stats.setAlignment(Pos.CENTER_LEFT);

        Label upcomingTitle = new Label("Upcoming stays");
        upcomingTitle.getStyleClass().add("card-title");
        allReservationsButton.getStyleClass().add("text-button");
        Region upcomingSpacer = new Region();
        HBox.setHgrow(upcomingSpacer, Priority.ALWAYS);
        HBox upcomingHeader = new HBox(8, upcomingTitle, upcomingSpacer, allReservationsButton);
        upcomingHeader.setAlignment(Pos.CENTER_LEFT);
        VBox upcomingCard = new VBox(12, upcomingHeader, upcoming);
        upcomingCard.getStyleClass().add("card");
        HBox.setHgrow(upcomingCard, Priority.ALWAYS);

        Label photoTitle = new Label("Room photography");
        photoTitle.getStyleClass().add("card-title");
        coverageLabel.getStyleClass().add("page-subtitle");
        coverageLabel.setWrapText(true);
        coverageBar.setMaxWidth(Double.MAX_VALUE);
        coverageBar.getStyleClass().add("photo-progress");
        manageRoomsButton.getStyleClass().add("outline-button");
        manageRoomsButton.setMaxWidth(Double.MAX_VALUE);
        VBox photoCard = new VBox(12, photoTitle, coverageLabel, coverageBar, coverageList, manageRoomsButton);
        photoCard.getStyleClass().add("card");
        photoCard.setPrefWidth(300);
        photoCard.setMinWidth(280);

        Label occupancyTitle = new Label("In house today");
        occupancyTitle.getStyleClass().add("card-title");
        occupancyValue.getStyleClass().add("stat-value");
        occupancyCopy.getStyleClass().add("stat-caption");
        occupancyCopy.setWrapText(true);
        VBox occupancyCard = new VBox(6, occupancyTitle, occupancyValue, occupancyCopy);
        occupancyCard.getStyleClass().add("hero-card");

        VBox side = new VBox(14, photoCard, occupancyCard);
        HBox body = new HBox(16, upcomingCard, side);
        body.setAlignment(Pos.TOP_LEFT);
        body.setFillHeight(false);
        HBox.setHgrow(upcomingCard, Priority.ALWAYS);

        manageRoomsButton.setOnAction(event -> openRooms.run());
        allReservationsButton.setOnAction(event -> openReservations.run());

        getChildren().addAll(header, stats, body);
    }

    public Button refreshButton() {
        return refreshButton;
    }

    public void setOpenRoomsHandler(Runnable handler) {
        this.openRooms = handler == null ? () -> { } : handler;
    }

    public void setOpenReservationsHandler(Runnable handler) {
        this.openReservations = handler == null ? () -> { } : handler;
    }

    public void setData(List<Room> rooms, List<Reservation> reservations,
                        Map<RoomType, Path> images, String adminName) {
        greeting.setText(adminName == null || adminName.isBlank()
                ? "Operations overview" : "Welcome, " + adminName);

        long activeRooms = rooms.stream().filter(Room::isActive).count();
        List<RoomType> classes = rooms.stream().map(Room::type).distinct().sorted().toList();
        long withPhoto = classes.stream().filter(images::containsKey).count();
        long confirmed = reservations.stream().filter(Reservation::isBlocking).count();
        long guests = reservations.stream().map(reservation -> reservation.guest().id()).distinct().count();
        long upcomingStays = reservations.stream()
                .filter(Reservation::isBlocking)
                .filter(reservation -> !reservation.stay().checkOut().isBefore(LocalDate.now()))
                .count();

        stats.getChildren().setAll(
                stat(String.valueOf(rooms.size()), "rooms", "in the inventory", false),
                stat(String.valueOf(activeRooms), "in service", "bookable today", false),
                stat(String.valueOf(confirmed), "confirmed stays", upcomingStays + " still ahead", true),
                stat(String.valueOf(guests), "guests", "on the books", false));

        coverageBar.setProgress(classes.isEmpty() ? 0 : (double) withPhoto / classes.size());
        coverageLabel.setText(withPhoto + " of " + classes.size()
                + " room classes have a photograph guests can see. Every room in a class shares it.");
        coverageList.getChildren().clear();
        List<String> missing = classes.stream()
                .filter(type -> !images.containsKey(type))
                .map(RoomType::label)
                .toList();
        if (missing.isEmpty()) {
            Label done = new Label("Every room class is photographed.");
            done.getStyleClass().add("chip-ok");
            coverageList.getChildren().add(done);
        } else {
            Label caption = new Label("Waiting for a class photo");
            caption.getStyleClass().add("field-label");
            coverageList.getChildren().add(caption);
            for (String label : missing) {
                Label chip = new Label(label);
                chip.getStyleClass().addAll("chip", "chip-muted");
                coverageList.getChildren().add(chip);
            }
        }

        LocalDate today = LocalDate.now();
        long inHouse = reservations.stream()
                .filter(Reservation::isBlocking)
                .filter(reservation -> !reservation.stay().checkIn().isAfter(today)
                        && reservation.stay().checkOut().isAfter(today))
                .count();
        occupancyValue.setText(activeRooms == 0 ? "0%"
                : Math.round(inHouse * 100.0 / activeRooms) + "%");
        occupancyCopy.setText(inHouse + " of " + activeRooms
                + " serviceable rooms are occupied right now.");

        upcoming.getChildren().clear();
        List<Reservation> nextArrivals = reservations.stream()
                .filter(Reservation::isBlocking)
                .filter(reservation -> !reservation.stay().checkOut().isBefore(today))
                .sorted(Comparator.comparing(reservation -> reservation.stay().checkIn()))
                .limit(5)
                .toList();
        if (nextArrivals.isEmpty()) {
            Label empty = new Label("No stays on the books yet. Reservations made by guests appear here.");
            empty.getStyleClass().add("page-subtitle");
            empty.setWrapText(true);
            upcoming.getChildren().add(empty);
        }
        for (Reservation reservation : nextArrivals) {
            upcoming.getChildren().add(row(
                    "Room " + reservation.room().number() + "  \u00b7  " + reservation.guest().name(),
                    reservation.stay().checkIn().format(DATE) + " \u2014 "
                            + reservation.stay().checkOut().format(DATE) + "  \u00b7  "
                            + reservation.room().type().label(),
                    "$" + String.format(Locale.ROOT, "%.0f", reservation.totalPriceCents() / 100.0)));
        }
    }

    private VBox stat(String value, String caption, String hint, boolean accent) {
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        if (accent) {
            valueLabel.getStyleClass().add("stat-value-accent");
        }
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("stat-caption");
        Label hintLabel = new Label(hint);
        hintLabel.getStyleClass().add("stat-hint");
        VBox tile = new VBox(2, valueLabel, captionLabel, hintLabel);
        tile.getStyleClass().add("stat-card");
        HBox.setHgrow(tile, Priority.ALWAYS);
        tile.setMaxWidth(Double.MAX_VALUE);
        return tile;
    }

    private HBox row(String primary, String secondary, String trailing) {
        Label primaryLabel = new Label(primary);
        primaryLabel.getStyleClass().add("row-title");
        Label secondaryLabel = new Label(secondary);
        secondaryLabel.getStyleClass().add("row-copy");
        VBox text = new VBox(3, primaryLabel, secondaryLabel);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label amount = new Label(trailing);
        amount.getStyleClass().add("row-amount");
        HBox row = new HBox(10, text, spacer, amount);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("list-row");
        return row;
    }
}
