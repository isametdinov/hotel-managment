package com.example.hotelbooking.ui;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.service.AdminAuthService;
import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.application.service.ProfileService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.application.service.UserReservationService;
import com.example.hotelbooking.domain.model.AdminAccount;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.infrastructure.oauth.GoogleOAuthService;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.controller.AdminDashboardController;
import com.example.hotelbooking.ui.controller.AdminReservationsController;
import com.example.hotelbooking.ui.controller.AuthController;
import com.example.hotelbooking.ui.controller.AvailabilityController;
import com.example.hotelbooking.ui.controller.MyReservationsController;
import com.example.hotelbooking.ui.controller.NewReservationController;
import com.example.hotelbooking.ui.controller.PersonalDashboardController;
import com.example.hotelbooking.ui.controller.ProfileController;
import com.example.hotelbooking.ui.controller.RoomController;
import com.example.hotelbooking.ui.controller.RoomGalleryController;
import com.example.hotelbooking.ui.navigation.NavSection;
import com.example.hotelbooking.ui.navigation.Navigator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Application shell. It hosts one sign-in screen and two separate workspaces: the
 * guest experience and the administrator console, each with its own navigation,
 * pages and landing dashboard.
 */
public final class MainWindow implements Navigator {

    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final Map<NavSection, Node> pages = new EnumMap<>(NavSection.class);
    private final Map<NavSection, ToggleButton> navButtons = new EnumMap<>(NavSection.class);
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Label statusLabel = new Label("Ready");

    private final BookingService bookingService;
    private final RoomImageRepository roomImages;
    private final AuthService authService;
    private final AuthController authController;
    private final ProfileService profileService;
    private final SessionManager sessionManager;
    private final UserReservationService userReservationService;
    private final UiExecutor uiExecutor;
    private final Path databaseFile;

    private NewReservationController newReservation;
    private MyReservationsController myReservations;
    private ProfileController profile;
    private RoomController adminRooms;
    private AdminDashboardController adminDashboard;
    private AdminReservationsController adminReservations;

    public MainWindow(BookingService bookingService, AuthService authService,
                      AdminAuthService adminAuthService, ProfileService profileService,
                      UserReservationService userReservationService, SessionManager sessionManager,
                      GoogleOAuthService googleOAuthService, RoomImageRepository roomImages,
                      UiExecutor uiExecutor, Path databaseFile) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.roomImages = Objects.requireNonNull(roomImages, "roomImages");
        this.authService = Objects.requireNonNull(authService, "authService");
        this.profileService = Objects.requireNonNull(profileService, "profileService");
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
        this.userReservationService = Objects.requireNonNull(userReservationService, "userReservationService");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        this.databaseFile = Objects.requireNonNull(databaseFile, "databaseFile");
        this.authController = new AuthController(authService, adminAuthService,
                Objects.requireNonNull(googleOAuthService, "googleOAuthService"), uiExecutor,
                this::onGuestAuthenticated, this::onAdminAuthenticated);

        root.getStyleClass().add("app-root");
        root.setCenter(content);
        showAuthentication();
    }

    public BorderPane root() {
        return root;
    }

    @Override
    public void show(NavSection section) {
        if (!sessionManager.isAuthenticated() && !sessionManager.isAdmin()) {
            return;
        }
        if (section == NavSection.SIGN_OUT) {
            signOut();
            return;
        }
        NavSection.Audience audience = sessionManager.isAdmin()
                ? NavSection.Audience.ADMIN : NavSection.Audience.GUEST;
        if (!section.belongsTo(audience)) {
            return;
        }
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
        refresh(section);
    }

    @Override
    public void startReservation(LocalDate checkIn, LocalDate checkOut, Room room) {
        if (!sessionManager.isAuthenticated() || newReservation == null) {
            return;
        }
        newReservation.prefill(checkIn, checkOut, room);
        show(NavSection.NEW_RESERVATION);
    }

    private void refresh(NavSection section) {
        if (section == NavSection.MY_RESERVATIONS && myReservations != null) {
            myReservations.refresh();
        } else if (section == NavSection.PROFILE && profile != null) {
            profile.refresh();
        } else if (section == NavSection.ADMIN_DASHBOARD && adminDashboard != null) {
            adminDashboard.reload();
        } else if (section == NavSection.ADMIN_ROOMS && adminRooms != null) {
            adminRooms.reload();
        } else if (section == NavSection.ADMIN_RESERVATIONS && adminReservations != null) {
            adminReservations.reload();
        }
    }

    private void onGuestAuthenticated(UserAccount account) {
        resetWorkspace();
        RoomGalleryController gallery = new RoomGalleryController(
                bookingService, roomImages, uiExecutor, this);
        AvailabilityController availability = new AvailabilityController(bookingService, uiExecutor, this);
        this.newReservation = new NewReservationController(bookingService, userReservationService,
                profileService, sessionManager, uiExecutor);
        this.myReservations = new MyReservationsController(userReservationService, uiExecutor);
        this.profile = new ProfileController(profileService, authService, sessionManager, uiExecutor);
        PersonalDashboardController dashboard = new PersonalDashboardController(
                userReservationService, bookingService, roomImages, sessionManager, uiExecutor, this);

        pages.put(NavSection.DASHBOARD, dashboard.view());
        pages.put(NavSection.ROOMS, gallery.view());
        pages.put(NavSection.AVAILABILITY, availability.view());
        pages.put(NavSection.NEW_RESERVATION, newReservation.view());
        pages.put(NavSection.MY_RESERVATIONS, myReservations.view());
        pages.put(NavSection.PROFILE, profile.view());

        newReservation.refreshProfile();
        mountWorkspace(NavSection.Audience.GUEST, account.fullName(), account.email());
        show(NavSection.DASHBOARD);
        statusLabel.setText(account.emailVerified()
                ? "Signed in as " + account.fullName()
                : "Signed in \u00b7 local account");
    }

    private void onAdminAuthenticated(AdminAccount admin) {
        resetWorkspace();
        this.adminDashboard = new AdminDashboardController(
                bookingService, roomImages, sessionManager, uiExecutor, this);
        this.adminRooms = new RoomController(bookingService, roomImages, uiExecutor);
        this.adminReservations = new AdminReservationsController(bookingService, uiExecutor);

        pages.put(NavSection.ADMIN_DASHBOARD, adminDashboard.view());
        pages.put(NavSection.ADMIN_ROOMS, adminRooms.view());
        pages.put(NavSection.ADMIN_RESERVATIONS, adminReservations.view());

        mountWorkspace(NavSection.Audience.ADMIN, admin.displayName(),
                "Admin console  \u00b7  " + admin.username());
        show(NavSection.ADMIN_DASHBOARD);
        statusLabel.setText("Signed in as " + admin.displayName());
    }

    private void mountWorkspace(NavSection.Audience audience, String displayName, String detail) {
        root.setLeft(buildSidebar(audience, displayName, detail));
        root.setBottom(buildStatusBar());
    }

    private void showAuthentication() {
        root.setLeft(null);
        root.setBottom(null);
        content.getChildren().setAll(authController.view());
    }

    private void signOut() {
        authService.signOut();
        resetWorkspace();
        authController.reset();
        showAuthentication();
        statusLabel.setText("Signed out");
    }

    private void resetWorkspace() {
        pages.clear();
        navButtons.clear();
        navGroup.getToggles().clear();
        newReservation = null;
        myReservations = null;
        profile = null;
        adminRooms = null;
        adminDashboard = null;
        adminReservations = null;
    }

    private Node buildSidebar(NavSection.Audience audience, String displayName, String detail) {
        boolean admin = audience == NavSection.Audience.ADMIN;

        Label mark = new Label("LQ");
        mark.getStyleClass().add("brand-mark");
        Label brandName = new Label("LaQue");
        brandName.getStyleClass().add("brand-name");
        Label brandSubtitle = new Label(admin ? "Administrator console" : "Guest services");
        brandSubtitle.getStyleClass().add("brand-subtitle");
        VBox brandText = new VBox(1, brandName, brandSubtitle);
        HBox brand = new HBox(11, mark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        Label navCaption = new Label(admin ? "MANAGE" : "YOUR STAY");
        navCaption.getStyleClass().add("nav-caption");

        VBox navigation = new VBox(3);
        for (NavSection section : NavSection.values()) {
            if (!section.belongsTo(audience) || section == NavSection.SIGN_OUT
                    || section == NavSection.FIND_RESERVATION) {
                continue;
            }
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

        Label avatar = new Label(initials(displayName));
        avatar.getStyleClass().add("avatar");
        Label name = new Label(displayName);
        name.getStyleClass().add("identity-name");
        Label role = new Label(detail);
        role.getStyleClass().add("identity-detail");
        HBox identity = new HBox(10, avatar, new VBox(1, name, role));
        identity.setAlignment(Pos.CENTER_LEFT);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("signout-button");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(event -> signOut());

        Region divider = new Region();
        divider.getStyleClass().add("sidebar-divider");

        VBox sidebar = new VBox(16, brand, navCaption, navigation, spacer, divider, identity, signOut);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private Node buildStatusBar() {
        Label databaseLabel = new Label("Local database  \u00b7  " + databaseFile);
        databaseLabel.getStyleClass().add("status-database");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox statusBar = new HBox(12, statusLabel, spacer, databaseLabel);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.getStyleClass().add("status-bar");
        return statusBar;
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(Locale.ROOT);
    }
}
