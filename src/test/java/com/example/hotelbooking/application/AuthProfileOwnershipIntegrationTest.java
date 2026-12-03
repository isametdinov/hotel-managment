package com.example.hotelbooking.application;

import com.example.hotelbooking.application.port.UserReservationRepository;
import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.application.service.PasswordHasher;
import com.example.hotelbooking.application.service.ProfileService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.infrastructure.persistence.migration.MigrationRunner;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteReservationRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteRoomRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthProfileOwnershipIntegrationTest {

    private static final String PASSWORD = "SecureStay1234";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDirectory;

    private SqliteUserRepository users;
    private SqliteReservationRepository reservations;
    private SqliteRoomRepository rooms;
    private SessionManager session;
    private AuthService auth;
    private ProfileService profiles;

    @BeforeEach
    void setUp() {
        var factory = new SqliteConnectionFactory(tempDirectory.resolve("laque-test.db"), 5_000);
        new MigrationRunner(factory).migrate();
        users = new SqliteUserRepository(factory);
        reservations = new SqliteReservationRepository(factory);
        rooms = new SqliteRoomRepository(factory);
        session = new SessionManager();
        auth = new AuthService(users, new PasswordHasher(), session, CLOCK);
        profiles = new ProfileService(users, session, CLOCK);
    }

    @Test
    void registrationNormalizesEmailHashesPasswordAndLeavesEmailUnverified() {
        UserAccount account = auth.register("Maya", "Karimova", "MAYA@Example.com", PASSWORD, PASSWORD);

        assertEquals("maya@example.com", account.email());
        assertFalse(account.emailVerified());
        String storedHash = users.findPasswordHash(account.id()).orElseThrow();
        assertNotEquals(PASSWORD, storedHash);
        assertTrue(new PasswordHasher().matches(PASSWORD, storedHash));
        assertEquals(account.id(), users.findProfile(account.id()).orElseThrow().userId());
    }

    @Test
    void registrationRejectsDuplicateEmailAndMismatchedPasswords() {
        auth.register("Maya", "Karimova", "maya@example.com", PASSWORD, PASSWORD);

        assertThrows(IllegalArgumentException.class,
                () -> auth.register("Maya", "K", "MAYA@example.com", PASSWORD, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> auth.register("Omar", "Saidov", "omar@example.com", PASSWORD, "Different123"));
    }

    @Test
    void localLoginAndSignOutMaintainOnlyTheAccountSession() {
        UserAccount account = auth.register("Omar", "Saidov", "omar@example.com", PASSWORD, PASSWORD);

        assertThrows(IllegalArgumentException.class, () -> auth.signIn(account.email(), "WrongPass123"));
        assertFalse(session.isAuthenticated());
        assertEquals(account.id(), auth.signIn(account.email(), PASSWORD).id());
        assertTrue(session.isAuthenticated());
        auth.signOut();
        assertFalse(session.isAuthenticated());
    }

    @Test
    void profileUpdatePersistsContactDetailsWithoutChangingEmail() {
        UserAccount account = auth.register("Nora", "Ali", "nora@example.com", PASSWORD, PASSWORD);
        auth.signIn(account.email(), PASSWORD);

        var updated = profiles.update("Nora", "Ali", "+1 555 010 0100", "US", "Seattle", "1 Lake St");

        assertEquals("Seattle", users.findProfile(account.id()).orElseThrow().city());
        assertEquals("1 Lake St", updated.address());
        assertEquals(account.email(), session.requireUser().email());
        assertEquals("Nora Ali", session.requireUser().fullName());
    }

    @Test
    void guestReservationsAreOwnerScopedAndPriceIsSavedAtBookingTime() {
        UserAccount guestA = auth.register("Maya", "Karimova", "maya@example.com", PASSWORD, PASSWORD);
        UserAccount guestB = auth.register("Omar", "Saidov", "omar@example.com", PASSWORD, PASSWORD);
        UUID roomId = rooms.findAll().get(0).id();
        var booking = reservations.createForUser(Guest.register("Maya Karimova", guestA.email()), roomId,
                new DateRange(LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 12)),
                CLOCK.instant(), guestA.id());
        UserReservationRepository scoped = reservations;

        assertEquals(1, scoped.findAllForUser(guestA.id()).size());
        assertTrue(scoped.findAllForUser(guestB.id()).isEmpty());
        assertTrue(scoped.findByIdForUser(booking.reservationId(), guestB.id()).isEmpty());
        assertThrows(ReservationNotFoundException.class,
                () -> scoped.cancelForUser(booking.reservationId(), CLOCK.instant(), guestB.id()));
        Reservation owned = scoped.findByIdForUser(booking.reservationId(), guestA.id()).orElseThrow();
        assertEquals(29_000, owned.totalPriceCents());
        assertEquals(guestA.id(), owned.userId());
    }

    @Test
    void googleIdentityIsVerifiedAndEmailCollisionIsNotSilentlyLinked() {
        UserAccount googleAccount = auth.completeGoogleSignIn(
                "google-sub-1", "new@example.com", "New", "Guest");
        assertTrue(googleAccount.emailVerified());
        assertEquals(googleAccount.id(), auth.completeGoogleSignIn(
                "google-sub-1", "new@example.com", "Ignored", "Name").id());

        auth.signOut();
        auth.register("Local", "Account", "local@example.com", PASSWORD, PASSWORD);
        assertThrows(IllegalArgumentException.class,
                () -> auth.completeGoogleSignIn("google-sub-2", "local@example.com", "Local", "Account"));
    }
}
