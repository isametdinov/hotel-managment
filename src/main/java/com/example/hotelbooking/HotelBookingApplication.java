package com.example.hotelbooking;

import com.example.hotelbooking.config.AppConfig;
import com.example.hotelbooking.ui.MainWindow;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * JavaFX entry point for the hotel booking desktop application.
 * <p>
 * The application boots the composition root (database, migrations, repositories
 * and the booking service) before the window appears. The optional
 * {@code --self-check} argument builds and lays out the full scene without
 * showing a window, which allows a build verification on a developer machine.
 * <p>
 * Start the program through {@link Launcher}, not through this class directly:
 * the JavaFX runtime will not start from the class path if the main class
 * extends {@code Application}.
 */
public final class HotelBookingApplication extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(HotelBookingApplication.class);
    private static final String SELF_CHECK_ARGUMENT = "--self-check";

    private AppConfig appConfig;
    private UiExecutor uiExecutor;
    private boolean selfCheck;

    @Override
    public void init() {
        List<String> arguments = getParameters().getRaw();
        selfCheck = arguments.contains(SELF_CHECK_ARGUMENT);
        appConfig = AppConfig.bootstrap();
        uiExecutor = new UiExecutor(2);
    }

    @Override
    public void start(Stage stage) {
        MainWindow mainWindow = new MainWindow(
            appConfig.bookingService(), appConfig.authService(), appConfig.adminAuthService(),
            appConfig.profileService(), appConfig.userReservationService(), appConfig.sessionManager(),
            appConfig.googleOAuthService(), appConfig.roomImageRepository(), uiExecutor,
            appConfig.databaseFile());

        Scene scene = new Scene(mainWindow.root(), 1180, 780);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/ui/style/app.css"),
                "The application stylesheet /ui/style/app.css is missing.").toExternalForm());

        stage.setTitle("LaQue \u2014 Guest Services");
        stage.setScene(scene);
        stage.setMinWidth(980);
        stage.setMinHeight(680);

        if (selfCheck) {
            runSelfCheck(stage, scene, mainWindow);
            return;
        }

        stage.show();
        LOG.info("LaQue Guest Services is running. Database: {}", appConfig.databaseFile());
    }

    /**
     * Builds and lays out the complete scene graph without displaying it, then
     * reports success and exits. Used by the build verification command.
     */
    private void runSelfCheck(Stage stage, Scene scene, MainWindow mainWindow) {
        try {
            mainWindow.root().applyCss();
            mainWindow.root().layout();
        } finally {
            System.out.println("SELF-CHECK OK scene="
                    + (int) scene.getWidth() + "x" + (int) scene.getHeight()
                    + " database=" + appConfig.databaseFile()
                    + " migrationsApplied=" + appConfig.appliedMigrations());
            stage.close();
            Platform.exit();
        }
    }

    @Override
    public void stop() {
        if (uiExecutor != null) {
            uiExecutor.close();
        }
        LOG.info("Hotel Booking stopped.");
    }
}
