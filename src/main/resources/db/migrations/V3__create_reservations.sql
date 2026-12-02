CREATE TABLE reservations (
    id TEXT PRIMARY KEY,
    guest_id TEXT NOT NULL REFERENCES guests(id),
    room_id TEXT NOT NULL REFERENCES rooms(id),
    check_in TEXT NOT NULL,
    check_out TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    created_at TEXT NOT NULL,
    cancelled_at TEXT,
    CHECK (check_out > check_in),
    CHECK (
        (status = 'CONFIRMED' AND cancelled_at IS NULL)
        OR (status = 'CANCELLED' AND cancelled_at IS NOT NULL)
    )
);
