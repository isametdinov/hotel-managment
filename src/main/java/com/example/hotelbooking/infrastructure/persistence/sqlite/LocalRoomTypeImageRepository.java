package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.application.port.RoomImageRepository;
import com.example.hotelbooking.domain.enums.RoomType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Copies administrator-chosen class photographs into an application-owned folder next
 * to the database and remembers the file name in SQLite.
 * <p>
 * Copying instead of referencing the original path keeps the photos working when the
 * administrator moves or deletes the source picture. There is exactly one photograph
 * per room class, so every room of that class presents the same picture.
 */
public final class LocalRoomTypeImageRepository implements RoomImageRepository {

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final long MAX_BYTES = 12L * 1024 * 1024;

    private final SqliteConnectionFactory connectionFactory;
    private final Path imageDirectory;

    public LocalRoomTypeImageRepository(SqliteConnectionFactory connectionFactory, Path imageDirectory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
        this.imageDirectory = Objects.requireNonNull(imageDirectory, "imageDirectory")
                .toAbsolutePath();
    }

    @Override
    public Map<RoomType, Path> imagesByType() {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT category, file_name FROM room_type_images")) {
            try (ResultSet resultSet = statement.executeQuery()) {
                Map<RoomType, Path> images = new EnumMap<>(RoomType.class);
                while (resultSet.next()) {
                    Path file = imageDirectory.resolve(resultSet.getString("file_name"));
                    if (Files.isRegularFile(file)) {
                        images.put(RoomType.fromStorage(resultSet.getString("category")), file);
                    }
                }
                return Map.copyOf(images);
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The room photos could not be loaded.", failure);
        }
    }

    @Override
    public Optional<Path> imageFor(RoomType type) {
        Objects.requireNonNull(type, "type must not be null");
        return Optional.ofNullable(imagesByType().get(type));
    }

    @Override
    public Path store(RoomType type, Path source) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(source, "source must not be null");
        String extension = extensionOf(source);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Choose a PNG, JPG, GIF or BMP image.");
        }
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("That image file could not be opened.");
        }
        try {
            if (Files.size(source) > MAX_BYTES) {
                throw new IllegalArgumentException("Choose an image smaller than 12 MB.");
            }
            Files.createDirectories(imageDirectory);
            String fileName = type.name().toLowerCase(Locale.ROOT) + "-"
                    + System.currentTimeMillis() + "." + extension;
            Path target = imageDirectory.resolve(fileName);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            String previous = previousFileName(type);
            record(type, fileName);
            if (previous != null && !previous.equals(fileName)) {
                Files.deleteIfExists(imageDirectory.resolve(previous));
            }
            return target;
        } catch (IOException failure) {
            throw new IllegalStateException("The room photo could not be saved.", failure);
        } catch (SQLException failure) {
            throw new IllegalStateException("The room photo could not be recorded.", failure);
        }
    }

    private String previousFileName(RoomType type) throws SQLException {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT file_name FROM room_type_images WHERE category = ?")) {
            statement.setString(1, type.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private void record(RoomType type, String fileName) throws SQLException {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO room_type_images (category, file_name, updated_at) VALUES (?, ?, ?)"
                             + " ON CONFLICT(category) DO UPDATE SET file_name = excluded.file_name,"
                             + " updated_at = excluded.updated_at")) {
            statement.setString(1, type.name());
            statement.setString(2, fileName);
            statement.setString(3, Instant.now().toString());
            statement.executeUpdate();
        }
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName() == null ? "" : file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
