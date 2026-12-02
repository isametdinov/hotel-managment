# FOLDER STRUCTURE — Required Maven Project Layout

Use this as the target structure for a new project. If the repository already has a sound structure, adapt it without destructive renaming.

```text
hotel-booking-app/
├── pom.xml
├── README.md
├── .gitignore
├── LICENSE                         # only if the owner chooses a license
├── docs/
│   ├── requirements/
│   │   └── REQUIREMENTS.md
│   ├── architecture/
│   │   ├── ARCHITECTURE.md
│   │   └── architecture-decisions.md
│   └── diagrams/
│       ├── class-diagram.mmd
│       ├── booking-sequence.mmd
│       ├── booking-conflict-sequence.mmd
│       ├── concurrent-booking-sequence.mmd
│       ├── cancellation-sequence.mmd
│       └── reservation-state.mmd
├── packaging/
│   ├── package-windows.ps1
│   └── README.md
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── example/
│   │   │           └── hotelbooking/
│   │   │               ├── HotelBookingApplication.java
│   │   │               ├── config/
│   │   │               │   ├── AppConfig.java
│   │   │               │   └── DatabaseConfig.java
│   │   │               ├── domain/
│   │   │               │   ├── model/
│   │   │               │   │   ├── Guest.java
│   │   │               │   │   ├── Room.java
│   │   │               │   │   ├── Reservation.java
│   │   │               │   │   └── DateRange.java
│   │   │               │   ├── enums/
│   │   │               │   │   ├── ReservationStatus.java
│   │   │               │   │   └── RoomType.java
│   │   │               │   └── exception/
│   │   │               │       ├── InvalidDateRangeException.java
│   │   │               │       ├── RoomUnavailableException.java
│   │   │               │       └── ReservationNotFoundException.java
│   │   │               ├── application/
│   │   │               │   ├── service/
│   │   │               │   │   └── BookingService.java
│   │   │               │   ├── port/
│   │   │               │   │   ├── ReservationRepository.java
│   │   │               │   │   └── NotificationSender.java
│   │   │               │   └── result/
│   │   │               │       ├── BookingResult.java
│   │   │               │       └── CancellationResult.java
│   │   │               ├── infrastructure/
│   │   │               │   ├── persistence/
│   │   │               │   │   ├── sqlite/
│   │   │               │   │   │   ├── SqliteConnectionFactory.java
│   │   │               │   │   │   ├── SqliteReservationRepository.java
│   │   │               │   │   │   └── SqliteRoomRepository.java
│   │   │               │   │   └── migration/
│   │   │               │   │       ├── MigrationRunner.java
│   │   │               │   │       └── migrations/
│   │   │               │   ├── notification/
│   │   │               │   │   └── LocalNotificationSender.java
│   │   │               │   └── logging/
│   │   │               └── ui/
│   │   │                   ├── controller/
│   │   │                   │   ├── DashboardController.java
│   │   │                   │   ├── AvailabilityController.java
│   │   │                   │   ├── NewReservationController.java
│   │   │                   │   ├── ReservationDetailsController.java
│   │   │                   │   └── RoomController.java
│   │   │                   ├── view/
│   │   │                   │   ├── dashboard.fxml
│   │   │                   │   ├── availability.fxml
│   │   │                   │   ├── new-reservation.fxml
│   │   │                   │   ├── reservation-details.fxml
│   │   │                   │   └── rooms.fxml
│   │   │                   ├── navigation/
│   │   │                   └── style/
│   │   │                       └── app.css
│   │   └── resources/
│   │       ├── fxml/                    # if FXML is kept in resources
│   │       └── icons/
│   └── test/
│       ├── java/
│       │   └── com/example/hotelbooking/
│       │       ├── domain/
│       │       ├── application/
│       │       ├── infrastructure/
│       │       └── ui/
│       └── resources/
├── scripts/
│   ├── run-dev.ps1
│   └── test.ps1
└── prompts/
    ├── README.md
    ├── MASTER_PROMPT.md
    ├── REQUIREMENTS.md
    ├── ARCHITECTURE.md
    ├── BACKEND.md
    ├── API.md
    ├── DATABASE.md
    ├── OOP_SOLID.md
    ├── UML.md
    ├── CONCURRENCY.md
    ├── UI_DESKTOP.md
    ├── TESTING.md
    ├── DEVTOOLS.md
    ├── BUILD_AND_PACKAGE.md
    ├── FOLDER_STRUCTURE.md
    └── IMPLEMENTATION_STEPS.md
```

## Package name

`com.example.hotelbooking` is a placeholder. The agent should replace it with a stable package namespace selected by the project owner, then use it consistently in source and Maven configuration.

## Structure rules

- Keep domain classes independent from JavaFX and JDBC.
- Keep SQL only in infrastructure persistence.
- Keep FXML and JavaFX CSS in UI resources.
- Keep tests aligned with production packages.
- Do not create a separate web frontend or `controller` package for HTTP endpoints.
- Avoid one giant `Hotel.java` or `MainController.java` containing the whole application.
- The exact folder tree may be simplified if the application is small, but the dependency boundaries must remain.
