# M-Tickets by Hewas

A native Android app for finding events, buying tickets and checking tickets at the door. Customers browse events, pay with PayHere and keep their QR-coded tickets on the phone, even offline. Event staff sign in to the same app to scan tickets at entry.

The app talks to the [M-Tickets by Hewas admin](https://github.com/jayanidukaushalya/my-tickets-by-hewas-admin) backend, which also hosts the dashboard for scheduling events and tracking sales.

## Features

**Customers**
- Browse, search and filter events by date range, with venue maps
- Pick a date, time slot and ticket quantities, then pay with PayHere
- Sign in with email and password or Google, or buy as a guest
- Keep tickets offline in a local Room database, with QR codes saved to internal storage
- Get a notification when a purchase is confirmed and a reminder one hour before the event
- Shake the events screen to refresh it
- Screen brightness goes up automatically while a ticket's QR code is shown, based on the light sensor
- Call support or share a ticket by SMS from the ticket screen

**Event staff**
- Sign in with an admin account
- See events with tickets sold and tickets used
- Scan ticket QR codes with the camera; tickets for a different event, or tickets already used, are rejected with a beep

**Feature demo**
- A demo screen, opened from the Profile menu, shows the networking, notifications, sensors, telephony and storage features working on their own

## Tech stack

- Java 11, Android SDK 36 (minimum SDK 24)
- MVVM with ViewModel and LiveData, Navigation component, ViewBinding
- Retrofit, Gson and OkHttp for the REST API
- Room, SharedPreferences, EncryptedSharedPreferences and internal storage
- Firebase Authentication and Google Sign-In
- PayHere Android SDK
- CameraX, ML Kit barcode scanning and ZXing
- Google Maps SDK
- AlarmManager, broadcast receivers and notification channels

## Project structure

```
app/src/main/java/com/jayanidukaushalya/myticketsbyhewas/
├── data/
│   ├── local/         Room database, ticket DAO, QR image storage
│   ├── model/         API request and response models
│   ├── remote/        Retrofit services and API clients
│   ├── repository/    Event and ticket repositories
│   └── service/       Firebase auth and token storage
├── notification/      Notification channels, event reminders, boot receiver
├── sensor/            Shake detection and light-based brightness
├── ui/
│   ├── admin/         Admin sign-in, event list, ticket scanner
│   ├── auth/          Customer login and registration
│   ├── demo/          Feature demo screen
│   ├── events/        Event list, details, ticket selection, checkout
│   └── profile/       Profile and ticket details
├── util/              QR code generation, telephony helpers
├── viewmodel/         ViewModels for events, profile and admin
└── MainActivity.java
```

## Getting started

### Requirements

- Android Studio (a recent stable version)
- JDK 11 or newer
- A device or emulator running Android 7.0 (API 24) or higher with Google Play services
- The admin backend running locally or deployed

### Configuration

Add these two values to `local.properties` in the project root. Android Studio creates the file when the project is first opened, and git ignores it, so your keys stay on your machine.

```properties
MAPS_API_KEY=your-google-maps-api-key
API_BASE_URL=https://your-backend-host/api/
```

- `MAPS_API_KEY`: a Google Maps SDK for Android key.
- `API_BASE_URL`: the backend's API URL, ending in `/api/`. If it isn't set, the app uses `http://10.0.2.2:3000/api/`, which reaches a backend running on port 3000 of your computer from the Android emulator.

Firebase is configured through `app/google-services.json`. To use your own Firebase project, replace that file and enable Email/Password and Google sign-in in the Firebase console. Google Sign-In also needs your debug keystore's SHA-1 fingerprint added to the Firebase project.

### Build and run

Open the project in Android Studio and run the `app` configuration, or build from the command line:

```bash
./gradlew assembleDebug
./gradlew installDebug
```

### Tests

```bash
./gradlew test
./gradlew connectedAndroidTest
```

## Permissions

| Permission | Used for |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Calling the API and detecting when the device is offline |
| `CAMERA` | Scanning ticket QR codes |
| `POST_NOTIFICATIONS` | Purchase notifications and event reminders (Android 13+) |
| `SCHEDULE_EXACT_ALARM` | Showing event reminders on time |
| `RECEIVE_BOOT_COMPLETED` | Rescheduling reminders after the device restarts |

## About

Built as a university project for the Handheld Device Programming II (Android) module.
