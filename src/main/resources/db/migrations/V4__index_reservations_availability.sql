CREATE INDEX idx_reservations_room_status_dates
    ON reservations (room_id, status, check_in, check_out);
