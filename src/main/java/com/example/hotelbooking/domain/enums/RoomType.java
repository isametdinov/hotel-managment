package com.example.hotelbooking.domain.enums;

/**
 * Room category shown to reception staff. Stored as the enum constant name.
 */
public enum RoomType {

    STANDARD("Standard"),
    DELUXE("Deluxe");

    private final String label;

    RoomType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RoomType fromStorage(String stored) {
        return RoomType.valueOf(stored);
    }
}
