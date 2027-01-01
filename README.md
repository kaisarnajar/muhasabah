# Muhasabah for Android

The native Android app for [Muhasabah](https://github.com/kaisarnajar/muhasabah-web): prayers, azkaar, tasks, money,
one fixed goal and day, journal, notes, fitness, recovery and focus, with the same account and the same data as the website.

![Today, Deen and Money in light, Today and Statistics in dark](docs/images/screens.png)

- [What the app does, compared with the website](docs/PARITY.md)
- [The design and why it looks like this](docs/DESIGN.md)
- [The API it uses](https://github.com/kaisarnajar/muhasabah-web/blob/master/docs/API.md)

## How it works

```
Compose screens  ->  ViewModels  ->  repositories  ->  HTTPS JSON API (/api/v1)  ->  the website's server and database
                                          |
                                     Room (what was last read)
```

- The app never talks to the database, and holds no database address, key or server secret.
- Lists are shown at once from the phone and refreshed in the background, so everything that was opened before can be
  read offline. Changes need a connection. A form that couldn't be saved stays open with what was typed.
- Ticks and prayers change at once and go back if the server refuses.
- Days, weeks and months follow India time, as on the website. Amounts are never floating point numbers.
- The sign-in token is encrypted with a key in the Android Keystore. Signing out removes it, the saved data, the
  reminders and the app lock.
- Reminders use one alarm at a time, set again after a restart, an update, or a change of time or time zone. Notifications
  and the widget show prayers and the focus timer, never money, journal or recovery.

| Folder in `app/src/main/java/com/kaisarnajar/muhasabah` | What is in it |
|---|---|
| `data` | API, models, cache, repositories |
| `domain` | Rules without Android: periods, prayer times, statistics, money, Hijri dates |
| `system` | Alarms, notifications, background work, location, the focus timer |
| `ui` | Screens, one folder for each part of the app, and the theme |
| `widget` | The home screen widget |

`app/src/main/assets/content` holds the azkaar, surah names and Islamic events, exported by script from the website's
source. Don't edit these by hand.

## Run it on your computer

You need JDK 21, the Android SDK (platform 37) and a local copy of the website with **a local database**. Never point a
debug build or a test at the real data.

1. In the web project, start the server with `npm run dev`, with `DATABASE_URL` set to a local Postgres.
2. Let the phone or emulator reach it:

   ```bash
   adb reverse tcp:3000 tcp:3000
   ```

3. Build and install:

   ```bash
   ./gradlew :app:assembleDebug
   ```

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

The debug app is installed next to the real one, as "Muhasabah Debug". To use another address, set `DEBUG_BASE_URL` in
`local.properties`. A debug build can be shown at another moment with
`adb shell am start -n com.kaisarnajar.muhasabah.debug/com.kaisarnajar.muhasabah.MainActivity --es now 2026-12-25T10:30:00Z`.

## Tests

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

This includes UI tests that press through the whole app against a stand-in server; they need no phone. To also add,
change and delete one of everything through the real API code, run them against a local server with seeded data:

```bash
LOCAL_SERVER=http://127.0.0.1:3000 ./gradlew :app:testDebugUnitTest
```

To try the release's code shrinking against a local server, build with `./gradlew :app:assembleDebug -Pshrink`.

GitHub Actions builds, lints, tests and shrinks the release on every push to `master` and every pull request.

## Release

A release build always uses `https://muhasabah-xi.vercel.app`. It is signed when these are in `local.properties` (or in
the environment), which is never committed:

```
RELEASE_STORE_FILE=/path/to/key.jks
RELEASE_STORE_PASSWORD=
RELEASE_KEY_ALIAS=
RELEASE_KEY_PASSWORD=
```

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build:

   ```bash
   ./gradlew :app:assembleRelease
   ```

3. Install `app/build/outputs/apk/release/app-release.apk` on the phone.

**Keep a backup of the key file and its passwords.** Android only accepts an update that is signed with the same key.
Without it, the app has to be removed and installed again.

## Fonts

Source Serif 4 and Poppins, under the SIL Open Font License ([docs/licenses](docs/licenses)), and AlQuran IndoPak by
QuranWBW, whose licence isn't stated.
