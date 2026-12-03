package com.example.hotelbooking.infrastructure.persistence.migration;

import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;

import java.util.List;
import java.util.UUID;

/**
 * Ordered list of schema steps for the hotel database.
 * <p>
 * Version 1 creates the tables, later versions add indexes, the overlap guard
 * triggers, the development room seed and the guest accounts. Version 10 adds the
 * administrator console accounts and the manually uploaded room photos. Room
 * identifiers are stable so the seed can be inserted only when absent.
 */
public final class SqliteSchema {

    public static final UUID STANDARD_ROOM_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final UUID DELUXE_ROOM_ID =
            UUID.fromString("22222222-2222-2222-2222-222222222222");

    private SqliteSchema() {
    }

    public static List<Migration> migrations() {
        return List.of(
                new Migration(1, "rooms table", "V1__create_rooms.sql"),
                new Migration(2, "guests table", "V2__create_guests.sql"),
                new Migration(3, "reservations table", "V3__create_reservations.sql"),
                new Migration(4, "availability index", "V4__index_reservations_availability.sql"),
                new Migration(5, "guest index", "V5__index_reservations_guest.sql"),
                new Migration(6, "overlap guard on insert", "V6__trigger_prevent_overlap_insert.sql"),
                new Migration(7, "overlap guard on update", "V7__trigger_prevent_overlap_update.sql"),
                new Migration(8, "seed rooms R7 and R8", "V8__seed_rooms.sql"),
                new Migration(9, "LaQue accounts, profiles and room inventory",
                    "V9__laque_accounts_and_inventory.sql"),
                new Migration(10, "administrator console and room photos",
                    "V10__admin_console_and_room_photos.sql"),
                new Migration(11, "one photograph per room class",
                    "V11__room_class_photos.sql"));
    }

    /**
     * Convenience for tests and tooling that need a factory wired to a database file.
     */
    public static SqliteConnectionFactory connectionFactory(java.nio.file.Path databaseFile) {
        return new SqliteConnectionFactory(databaseFile, 5_000);
    }
}
