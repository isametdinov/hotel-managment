CREATE TABLE room_type_images (
    category TEXT PRIMARY KEY,
    file_name TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

DROP TABLE IF EXISTS room_images;
