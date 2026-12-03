package com.example.hotelbooking.config;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.application.port.AdminRepository;
import com.example.hotelbooking.application.port.ReservationRepository;
import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.application.port.RoomRepository;
import com.example.hotelbooking.application.port.UserReservationRepository;
import com.example.hotelbooking.application.service.AdminAuthService;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.application.service.PasswordHasher;
import com.example.hotelbooking.application.service.ProfileService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.application.service.UserReservationService;
import com.example.hotelbooking.infrastructure.notification.LocalNotificationSender;
import com.example.hotelbooking.infrastructure.persistence.migration.MigrationRunner;
import com.example.hotelbooking.infrastructure.persistence.sqlite.LocalRoomTypeImageRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteAdminRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteReservationRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteRoomRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteUserRepository;
import com.example.hotelbooking.infrastructure.oauth.GoogleOAuthService;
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
    private final AuthService authService;
    private final AdminAuthService adminAuthService;
    private final ProfileService profileService;
    private final UserReservationService userReservationService;
    private final SessionManager sessionManager;
    private final GoogleOAuthService googleOAuthService;
    private final RoomImageRepository roomImageRepository;
    private final int appliedMigrations;

    private AppConfig(DatabaseConfig databaseConfig,
                      BookingService bookingService,
                      AuthService authService,
                      AdminAuthService adminAuthService,
                      ProfileService profileService,
                      UserReservationService userReservationService,
                      SessionManager sessionManager,
                      GoogleOAuthService googleOAuthService,
                      RoomImageRepository roomImageRepository,
                      int appliedMigrations) {
        this.databaseConfig = databaseConfig;
        this.bookingService = bookingService;
        this.authService = authService;
        this.adminAuthService = adminAuthService;
        this.profileService = profileService;
        this.userReservationService = userReservationService;
        this.sessionManager = sessionManager;
        this.googleOAuthService = googleOAuthService;
        this.roomImageRepository = roomImageRepository;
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
        SqliteReservationRepository sqliteReservationRepository =
            new SqliteReservationRepository(connectionFactory);
        ReservationRepository reservationRepository = sqliteReservationRepository;
        UserReservationRepository userReservationRepository = sqliteReservationRepository;
        NotificationSender notificationSender = new LocalNotificationSender();

        BookingService bookingService = new BookingService(
                reservationRepository,
                roomRepository,
                notificationSender,
                Clock.systemDefaultZone());

        SqliteUserRepository userRepository = new SqliteUserRepository(connectionFactory);
        SessionManager sessionManager = new SessionManager();
        PasswordHasher passwordHasher = new PasswordHasher();
        AuthService authService = new AuthService(userRepository, passwordHasher, sessionManager,
                Clock.systemDefaultZone());
        ProfileService profileService = new ProfileService(userRepository, sessionManager,
                Clock.systemDefaultZone());
        UserReservationService userReservationService = new UserReservationService(
                userReservationRepository, notificationSender, sessionManager, Clock.systemDefaultZone());
        GoogleOAuthService googleOAuthService = new GoogleOAuthService();

        AdminRepository adminRepository = new SqliteAdminRepository(connectionFactory);
        AdminAuthService adminAuthService = new AdminAuthService(adminRepository, passwordHasher,
                sessionManager, Clock.systemDefaultZone());
        adminAuthService.ensureDefaultAdmin();

        // Room photos live next to the database so upgrades and reinstalls keep them.
        Path imageDirectory = databaseConfig.databaseFile().toAbsolutePath().getParent()
                .resolve("room-images");
        RoomImageRepository roomImageRepository =
                new LocalRoomTypeImageRepository(connectionFactory, imageDirectory);

        LOG.info("Hotel database ready at {} ({} migration(s) applied).",
                databaseConfig.databaseFile(), appliedMigrations);

        return new AppConfig(databaseConfig, bookingService, authService, adminAuthService,
            profileService, userReservationService, sessionManager, googleOAuthService,
            roomImageRepository, appliedMigrations);
    }

    public BookingService bookingService() {
        return bookingService;
    }

    public AuthService authService() {
        return authService;
    }

    public AdminAuthService adminAuthService() {
        return adminAuthService;
    }

    public ProfileService profileService() {
        return profileService;
    }

    public UserReservationService userReservationService() {
        return userReservationService;
    }

    public SessionManager sessionManager() {
        return sessionManager;
    }

    public GoogleOAuthService googleOAuthService() {
        return googleOAuthService;
    }

    public RoomImageRepository roomImageRepository() {
        return roomImageRepository;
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
