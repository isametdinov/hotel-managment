package com.example.hotelbooking.config;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.application.port.ReservationRepository;
import com.example.hotelbooking.application.port.RoomRepository;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.infrastructure.notification.LocalNotificationSender;
import com.example.hotelbooking.infrastructure.persistence.migration.MigrationRunner;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteReservationRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteRoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

/**
 * Composition root: the single place where concrete infrastructure is created and
 * injected behind the application interfaces. UI controllers never build
 * repositories or open connections themselves.
 */
public final class AppConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);

    private final DatabaseConfig databaseConfig;
    private final BookingService bookingService;
    private final int appliedMigrations;

    private AppConfig(DatabaseConfig databaseConfig,
                      BookingService bookingService,
                      int appliedMigrations) {
        this.databaseConfig = databaseConfig;
        this.bookingService = bookingService;
        this.appliedMigrations = appliedMigrations;
    }

    public static AppConfig bootstrap() {
        return bootstrap(DatabaseConfig.fromEnvironment());
    }

    public static AppConfig bootstrap(DatabaseConfig databaseConfig) {
        Objects.requireNonNull(databaseConfig, "databaseConfig must not be null");

        SqliteConnectionFactory connectionFactory = new SqliteConnectionFactory(
                databaseConfig.databaseFile(), databaseConfig.busyTimeoutMillis());

        int appliedMigrations = 0;
        if (databaseConfig.migrateOnStartup()) {
            appliedMigrations = new MigrationRunner(connectionFactory).migrate();
        }

        RoomRepository roomRepository = new SqliteRoomRepository(connectionFactory);
        ReservationRepository reservationRepository = new SqliteReservationRepository(connectionFactory);
        NotificationSender notificationSender = new LocalNotificationSender();

        BookingService bookingService = new BookingService(
                reservationRepository,
                roomRepository,
                notificationSender,
                Clock.systemDefaultZone());

        LOG.info("Hotel database ready at {} ({} migration(s) applied).",
                databaseConfig.databaseFile(), appliedMigrations);

        return new AppConfig(databaseConfig, bookingService, appliedMigrations);
    }

    public BookingService bookingService() {
        return bookingService;
    }

    public Path databaseFile() {
        return databaseConfig.databaseFile();
    }

    public DatabaseConfig databaseConfig() {
        return databaseConfig;
    }

    public int appliedMigrations() {
        return appliedMigrations;
    }
}
