package com.example.hotelbooking.ui;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.controller.AvailabilityController;
import com.example.hotelbooking.ui.controller.DashboardController;
import com.example.hotelbooking.ui.controller.NewReservationController;
import com.example.hotelbooking.ui.controller.ReservationDetailsController;
import com.example.hotelbooking.ui.controller.RoomController;
import com.example.hotelbooking.ui.navigation.NavSection;
import com.example.hotelbooking.ui.navigation.Navigator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Application shell: a navigation sidebar, one content area and a status bar that
 * documents where the local database lives.
 */
public final class MainWindow implements Navigator {

    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final Map<NavSection, Node> pages = new EnumMap<>(NavSection.class);
    private final Map<NavSection, ToggleButton> navButtons = new EnumMap<>(NavSection.class);
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Label statusLabel = new Label("Ready");
    private final NewReservationController newReservation;

    public MainWindow(BookingService bookingService, UiExecutor uiExecutor, Path databaseFile) {
        Objects.requireNonNull(bookingService, "bookingService");
        Objects.requireNonNull(uiExecutor, "uiExecutor");
        Objects.requireNonNull(databaseFile, "databaseFile");

        DashboardController dashboard = new DashboardController(this);
        RoomController rooms = new RoomController(bookingService, uiExecutor);
        AvailabilityController availability = new AvailabilityController(bookingService, uiExecutor, this);
        this.newReservation = new NewReservationController(bookingService, uiExecutor);
        ReservationDetailsController details = new ReservationDetailsController(bookingService, uiExecutor);

        pages.put(NavSection.DASHBOARD, dashboard.view());
        pages.put(NavSection.ROOMS, rooms.view());
        pages.put(NavSection.AVAILABILITY, availability.view());
        pages.put(NavSection.NEW_RESERVATION, newReservation.view());
        pages.put(NavSection.FIND_RESERVATION, details.view());

        root.getStyleClass().add("app-root");
        root.setLeft(buildSidebar());
        root.setCenter(content);
        root.setBottom(buildStatusBar(databaseFile));
        show(NavSection.DASHBOARD);
    }

    public BorderPane root() {
        return root;
    }

    @Override
    public void show(NavSection section) {
        Node page = pages.get(section);
        if (page == null) {
            return;
        }
        content.getChildren().setAll(page);
        ToggleButton button = navButtons.get(section);
        if (button != null && !button.isSelected()) {
            button.setSelected(true);
        }
        statusLabel.setText(section.title());
    }

    @Override
    public void startReservation(LocalDate checkIn, LocalDate checkOut, Room room) {
        newReservation.prefill(checkIn, checkOut, room);
        show(NavSection.NEW_RESERVATION);
    }

    private Node buildSidebar() {
        Label brand = new Label("Hotel Booking");
        brand.getStyleClass().add("brand");

        Label brandSubtitle = new Label("Reception desktop");
        brandSubtitle.getStyleClass().add("brand-subtitle");

        VBox navigation = new VBox(4);
        for (NavSection section : NavSection.values()) {
            ToggleButton button = new ToggleButton(section.title());
            button.getStyleClass().add("nav-button");
            button.setToggleGroup(navGroup);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> {
                button.setSelected(true);
                show(section);
            });
            navButtons.put(section, button);
            navigation.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label localOnly = new Label("Local data only\nNo internet required");
        localOnly.getStyleClass().add("brand-subtitle");

        VBox sidebar = new VBox(10, brand, brandSubtitle, navigation, spacer, localOnly);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private Node buildStatusBar(Path databaseFile) {
        Label databaseLabel = new Label("Database: " + databaseFile);
        databaseLabel.getStyleClass().add("status-database");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox statusBar = new HBox(12, statusLabel, spacer, databaseLabel);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.getStyleClass().add("status-bar");
        return statusBar;
    }
}
