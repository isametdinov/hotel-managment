package com.example.hotelbooking.application.service;

import com.example.hotelbooking.application.port.AdminRepository;
import com.example.hotelbooking.domain.model.AdminAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Administrator sign-in for the hotel console.
 * <p>
 * Administrators are kept in their own table, separate from guest accounts, so the
 * guest password policy and guest navigation never apply to the console. The first
 * start seeds the local {@code admin} account with a bcrypt hash of the documented
 * default password; the plain password is never stored.
 */
public final class AdminAuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AdminAuthService.class);

    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "admin123";

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCKOUT = Duration.ofSeconds(30);

    private final AdminRepository admins;
    private final PasswordHasher passwordHasher;
    private final SessionManager session;
    private final Clock clock;
    private final ConcurrentHashMap<String, Attempts> failedAttempts = new ConcurrentHashMap<>();

    public AdminAuthService(AdminRepository admins, PasswordHasher passwordHasher,
                            SessionManager session, Clock clock) {
        this.admins = Objects.requireNonNull(admins, "admins must not be null");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /** Creates the default local administrator once; later starts leave it untouched. */
    public void ensureDefaultAdmin() {
        if (admins.hasAnyAdmin()) {
            return;
        }
        admins.create(DEFAULT_USERNAME, "Administrator",
                passwordHasher.hash(DEFAULT_PASSWORD), clock.instant());
        LOG.warn("Created the local administrator '{}'. Change the default password after signing in.",
                DEFAULT_USERNAME);
    }

    public AdminAccount signIn(String username, String password) {
        String normalized = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Enter the administrator username and password.");
        }
        Attempts attempts = failedAttempts.computeIfAbsent(normalized, ignored -> new Attempts());
        synchronized (attempts) {
            Instant now = clock.instant();
            if (attempts.blockedUntil != null && now.isBefore(attempts.blockedUntil)) {
                throw new IllegalArgumentException("Too many attempts. Wait briefly, then try again.");
            }
            Optional<AdminAccount> account = admins.findByUsername(normalized);
            String hash = admins.findPasswordHash(normalized).orElse(null);
            boolean valid = hash != null && passwordHasher.matches(password, hash);
            if (!valid) {
                attempts.failures++;
                if (attempts.failures >= MAX_FAILURES) {
                    attempts.failures = 0;
                    attempts.blockedUntil = now.plus(LOCKOUT);
                }
                throw new IllegalArgumentException("Administrator username or password is incorrect.");
            }
            failedAttempts.remove(normalized, attempts);
            AdminAccount signedIn = account.orElseThrow();
            admins.recordSignIn(normalized, now);
            session.signInAdmin(signedIn);
            return signedIn;
        }
    }

    /** Replaces the password of the signed-in administrator. */
    public void changePassword(String currentPassword, String newPassword, String confirmation) {
        AdminAccount account = session.requireAdmin();
        String hash = admins.findPasswordHash(account.username())
                .orElseThrow(() -> new IllegalArgumentException("The administrator password is missing."));
        if (!passwordHasher.matches(currentPassword, hash)) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Use at least 8 characters for the administrator password.");
        }
        if (!Objects.equals(newPassword, confirmation)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        admins.updatePassword(account.username(), passwordHasher.hash(newPassword), clock.instant());
        LOG.info("Administrator '{}' changed the console password.", account.username());
    }

    public void signOut() {
        session.signOut();
    }

    private static final class Attempts {
        private int failures;
        private Instant blockedUntil;
    }
}
