# Balb for Android

Balb is a social platform for parties: games and tests that need a single phone.
This repository holds the Android client (Kotlin, Jetpack Compose). The backend,
the web version and the iOS client are developed by the other members of the team.

## Games

- **Truth or Dare** — pick who answers and show the card.
  - **Touch** — everyone holds a finger on the screen, the app counts down
    from 3 and picks one player.
  - **Spin** — spin the bottle, whoever it lands on takes the challenge.
- **Tests** — statements answered with a joystick; the result is scored by scales.
- **CodeNames** — a 24-word board for two teams. One phone shows the board,
  the spymasters scan its QR code and get the key with the words of both teams
  highlighted.

## Features

- Sign-in with an e-mail and a 6-digit code, access and refresh tokens with
  silent renewal
- Safe and Wild modes, Truth / Dare filter, own cards with photos
- Community packs (demo data for now) and a profile with an avatar and
  language choice (English, Russian)
- Light and dark themes

## Tech stack

Kotlin, Jetpack Compose (Material 3), Coroutines and Flow, Retrofit, OkHttp,
kotlinx.serialization, Coil, DataStore, ZXing.

## Building

Requirements: JDK 17 or newer (tested with JDK 21) and an Android SDK with
Platform 35.

```bash
./gradlew assembleDebug
```

The APK appears in `app/build/outputs/apk/debug/app-debug.apk` and needs
Android 8.0 or newer. A ready debug build is stored in the repository root as
`BalbApp-debug.apk`.

## Backend and mock mode

The debug build starts with a built-in imitation of the backend (the `mock: on`
indicator on the sign-in screen), so everything can be tried without a server.
Tapping the indicator switches to the real backend; the release build always
uses the real one.

The backend runs behind a Traefik gateway under `api.localhost`. Connect a phone
over USB and run `adb reverse tcp:80 tcp:80`; the emulator reaches the computer
as `10.0.2.2`. Cleartext traffic is allowed only for these addresses.
