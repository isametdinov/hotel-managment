package com.example.hotelbooking.application.port;

import com.example.hotelbooking.domain.model.AdminAccount;

import java.time.Instant;
import java.util.Optional;

/** Persistence boundary for front-desk administrator credentials. */
public interface AdminRepository {

    boolean hasAnyAdmin();

    void create(String username, String displayName, String passwordHash, Instant createdAt);

    Optional<AdminAccount> findByUsername(String username);

    Optional<String> findPasswordHash(String username);

    void recordSignIn(String username, Instant signedInAt);

    void updatePassword(String username, String passwordHash, Instant updatedAt);
}
