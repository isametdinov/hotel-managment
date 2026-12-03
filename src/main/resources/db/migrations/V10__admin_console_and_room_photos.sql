CREATE TABLE admin_accounts (
    username TEXT PRIMARY KEY,
    password_hash TEXT NOT NULL,
    display_name TEXT NOT NULL,
    created_at TEXT NOT NULL,
    last_login_at TEXT
);

CREATE TABLE room_images (
    room_id TEXT PRIMARY KEY REFERENCES rooms(id) ON DELETE CASCADE,
    file_name TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE INDEX idx_reservations_created ON reservations(created_at DESC);
