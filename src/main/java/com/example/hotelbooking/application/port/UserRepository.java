package com.example.hotelbooking.application.port;

import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.domain.model.UserProfile;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Account and profile persistence boundary. Credential hashes stay inside this port. */
public interface UserRepository {

    UserAccount createLocal(UserAccount account, UserProfile profile, String passwordHash);

    UserAccount createGoogle(UserAccount account, UserProfile profile, String providerSubject);

    Optional<UserAccount> findByEmail(String normalizedEmail);

    Optional<UserAccount> findByGoogleSubject(String providerSubject);

    Optional<UserAccount> findById(UUID userId);

    Optional<String> findPasswordHash(UUID userId);

    Optional<UserProfile> findProfile(UUID userId);

    void updateProfile(UserProfile profile);

    void updateName(UUID userId, String firstName, String lastName, Instant updatedAt);

    void updateAccountProfile(UserAccount account, UserProfile profile);

    void updatePassword(UUID userId, String passwordHash, Instant updatedAt);
}
