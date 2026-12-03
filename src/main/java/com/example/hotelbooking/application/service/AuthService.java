package com.example.hotelbooking.application.service;

import com.example.hotelbooking.application.port.UserRepository;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.domain.model.UserProfile;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Local email/password authentication and account creation use cases. */
public final class AuthService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCKOUT = Duration.ofSeconds(30);
    private static final String DUMMY_HASH = new PasswordHasher().hash(UUID.randomUUID().toString());

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final SessionManager session;
    private final Clock clock;
    private final ConcurrentHashMap<String, Attempts> failedAttempts = new ConcurrentHashMap<>();

    public AuthService(UserRepository users, PasswordHasher passwordHasher,
                       SessionManager session, Clock clock) {
        this.users = Objects.requireNonNull(users, "users must not be null");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public UserAccount register(String firstName, String lastName, String email,
                                String password, String confirmation) {
        String cleanFirst = requiredName(firstName, "First name");
        String cleanLast = requiredName(lastName, "Last name");
        String normalizedEmail = normalizeEmail(email);
        validatePassword(password);
        if (!Objects.equals(password, confirmation)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (users.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        Instant now = clock.instant();
        UUID id = UUID.randomUUID();
        UserAccount account = new UserAccount(id, cleanFirst, cleanLast, normalizedEmail,
                false, now, now);
        UserProfile profile = new UserProfile(id, "", "", "", "", now);
        return users.createLocal(account, profile, passwordHasher.hash(password));
    }

    public UserAccount signIn(String email, String password) {
        String normalizedEmail = normalizeEmail(email);
        Attempts attempts = failedAttempts.computeIfAbsent(normalizedEmail, ignored -> new Attempts());
        synchronized (attempts) {
            Instant now = clock.instant();
            if (attempts.blockedUntil != null && now.isBefore(attempts.blockedUntil)) {
                throw new IllegalArgumentException("Too many attempts. Wait briefly, then try again.");
            }
            var account = users.findByEmail(normalizedEmail);
            // Keep the password-hash work similar for unknown emails to reduce timing-based account discovery.
            String hash = account.flatMap(value -> users.findPasswordHash(value.id())).orElse(DUMMY_HASH);
            boolean valid = passwordHasher.matches(password, hash) && account.isPresent();
            if (!valid) {
                attempts.failures++;
                if (attempts.failures >= MAX_FAILURES) {
                    attempts.failures = 0;
                    attempts.blockedUntil = now.plus(LOCKOUT);
                }
                throw new IllegalArgumentException("Email or password is incorrect.");
            }
            failedAttempts.remove(normalizedEmail, attempts);
            session.signIn(account.orElseThrow());
            return account.orElseThrow();
        }
    }

    public UserAccount completeGoogleSignIn(String subject, String email,
                                            String firstName, String lastName) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("Google did not provide a valid account identity.");
        }
        UserAccount account = users.findByGoogleSubject(subject).orElse(null);
        if (account == null) {
            String normalizedEmail = normalizeEmail(email);
            if (users.findByEmail(normalizedEmail).isPresent()) {
                throw new IllegalArgumentException("This email already belongs to a LaQue account. "
                        + "Sign in to that account before linking Google.");
            }
            Instant now = clock.instant();
            UUID id = UUID.randomUUID();
            String safeFirstName = firstName == null || firstName.isBlank() ? "LaQue" : firstName.trim();
            String safeLastName = lastName == null || lastName.isBlank() ? "Guest" : lastName.trim();
            account = new UserAccount(id, safeFirstName, safeLastName, normalizedEmail,
                    true, now, now);
            UserProfile profile = new UserProfile(id, "", "", "", "", now);
            account = users.createGoogle(account, profile, subject);
        }
        session.signIn(account);
        return account;
    }

    public void signOut() {
        session.signOut();
    }

    public void changePassword(String currentPassword, String newPassword, String confirmation) {
        UserAccount account = session.requireUser();
        String hash = users.findPasswordHash(account.id())
                .orElseThrow(() -> new IllegalArgumentException("This account does not use a password."));
        if (!passwordHasher.matches(currentPassword, hash)) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        validatePassword(newPassword);
        if (!Objects.equals(newPassword, confirmation)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        users.updatePassword(account.id(), passwordHasher.hash(newPassword), clock.instant());
    }

    public static String normalizeEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static void validatePassword(String password) {
        if (password == null || password.length() < 10
                || password.chars().noneMatch(Character::isUpperCase)
                || password.chars().noneMatch(Character::isLowerCase)
                || password.chars().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException(
                    "Use at least 10 characters with an uppercase letter, a lowercase letter and a number.");
        }
    }

    private static String requiredName(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim().replaceAll("\\s+", " ");
    }

    private static final class Attempts {
        private int failures;
        private Instant blockedUntil;
    }
}
