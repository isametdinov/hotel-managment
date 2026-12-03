package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.domain.enums.ReservationStatus;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Maps SQL rows into domain objects at the infrastructure boundary.
 * Room rows use the plain column names; reservation rows use the aliases of the
 * reservation join query.
 */
final class SqliteRows {

    private SqliteRows() {
    }

    static Room mapRoom(ResultSet resultSet) throws SQLException {
        return new Room(
                UUID.fromString(resultSet.getString("id")),
                resultSet.getString("number"),
                RoomType.fromStorage(resultSet.getString("category")),
                resultSet.getInt("is_active") == 1,
                resultSet.getInt("floor"),
                resultSet.getInt("capacity"),
                resultSet.getLong("nightly_rate_cents"));
    }

    static Reservation mapReservation(ResultSet resultSet) throws SQLException {
        Guest guest = new Guest(
                UUID.fromString(resultSet.getString("guest_id")),
                resultSet.getString("guest_name"),
                resultSet.getString("guest_email"),
                resultSet.getString("guest_phone"));

        Room room = new Room(
                UUID.fromString(resultSet.getString("room_id")),
                resultSet.getString("room_number"),
                RoomType.fromStorage(resultSet.getString("room_category")),
                resultSet.getInt("room_active") == 1,
                resultSet.getInt("room_floor"),
                resultSet.getInt("room_capacity"),
                resultSet.getLong("room_nightly_rate_cents"));

        DateRange stay = new DateRange(
                LocalDate.parse(resultSet.getString("check_in")),
                LocalDate.parse(resultSet.getString("check_out")));

        ReservationStatus status = ReservationStatus.fromStorage(resultSet.getString("status"));
        Instant createdAt = Instant.parse(resultSet.getString("created_at"));
        String cancelledAtValue = resultSet.getString("cancelled_at");

        return Reservation.reconstitute(
                new ReservationId(resultSet.getString("reservation_id")),
                guest,
                room,
                stay,
                status,
                createdAt,
                cancelledAtValue == null ? null : Instant.parse(cancelledAtValue),
                resultSet.getString("user_id") == null
                        ? null : UUID.fromString(resultSet.getString("user_id")),
                resultSet.getLong("total_price_cents"));
    }
}
