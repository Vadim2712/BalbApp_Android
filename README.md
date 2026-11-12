# BulbApp

BulbApp is a multiplayer party game for gatherings with friends. Break the ice,
answer honest questions, take on challenges — and find out who is the winner.

## Games

- **Truth or Dare** — classic party game with two challenge types.
  - **Spin** — spin the bottle, whoever it lands on takes the challenge.
  - **Touch** — everyone holds a finger on the screen, the app counts down
    from 3 and picks a random loser to take the challenge.
- **Tests** — controversial statements and a joystick to show how much you agree.

## Features

- Email sign-in with 6-digit code verification
- Safe / Wild game modes and Truth / Dare filtering
- Community card decks with moderation (pending review cards never leak into games)
- Create your own Truth or Dare cards with photos
- Personal profile with avatar customization

## Tech stack

- Kotlin
- Jetpack Compose (Material 3)
- Coroutines & Flow
- Retrofit + OkHttp + kotlinx.serialization
- Coil
- DataStore

## Building

Requirements: JDK 17+, Android SDK 36.

```bash
./gradlew assembleDebug
```

The debug build talks to the local development backend at `http://api.localhost/api/v1`
(cleartext traffic is allowed for localhost only).
