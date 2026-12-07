# EV Şarj Takip — EV Charging Tracker

An offline Android app for logging electric-vehicle charging sessions and tracking cost and
consumption. The user interface is in Turkish.

## Features

- **Vehicles**: brand, model, battery capacity, optional nickname and a photo (camera or gallery).
- **Charging sessions**: date and time, station (with suggestions from earlier entries), charging
  type (home / AC / DC), payment method, start and end state of charge (%), start and end range (km),
  energy (kWh), cost (₺), charger power (kW) and duration.
- **Derived values**: price per kWh, range gained, average charging power, and — per vehicle —
  distance since the previous session (previous end range − current start range) and consumption
  (kWh/km, kWh/100 km).
- **Dashboard**: totals and averages, filterable by vehicle.
- **Backup**: export all sessions to CSV (save or share) and import them back. Re-importing the same
  backup skips sessions that already exist.

All data stays on the device (Room database); the app needs no internet access.

Note: distance and consumption are estimated from the range readings on the dashboard of the car,
so they are only as accurate as the car's range estimate.

## Tech stack

Kotlin, Jetpack Compose (Material 3), Navigation Compose, Room (KSP), Coil, AndroidX SplashScreen.
minSdk 26, targetSdk 35, AGP 8.6, Kotlin 2.0, Gradle 8.9, JDK 17.

## Build

Open the project in Android Studio and run the `app` configuration.

The Gradle wrapper JAR (`gradle/wrapper/gradle-wrapper.jar`) is not included. To build from the
command line, generate it once with a local Gradle installation and commit it:

```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
```

## Project structure

```
app/src/main/java/com/evcharge/tracker/
├── data/          # Room entities (ChargingSession, Vehicle), DAOs, repositories, database
├── stats/         # per-vehicle distance / consumption and overall statistics
├── export/        # CSV export and import
├── viewmodel/     # ChargingViewModel (+ factory)
└── ui/            # Compose screens: dashboard, sessions, vehicles, splash, theme, common helpers
```

## License

MIT, see `LICENSE`.
