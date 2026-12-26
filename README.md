# Fidel Keyboard · ፊደል ኪቦርድ

A free, ad-free Android keyboard that turns Latin letters into Ge’ez script as
you type. Built with React Native + Expo for the app shell and a native Kotlin
`InputMethodService` for the keyboard itself. Everything works on the phone:
published builds have no server, no API key and no internet permission.

Translation is out of scope. A document scanner was built and removed again
(December 2026), so that the app depends on nothing outside the phone.

| Home | Fidel keyboard | Fidel layout |
| --- | --- | --- |
| ![Home](docs/screenshots/home.png) | ![Keyboard](docs/screenshots/keyboard-latin.png) | ![Fidel layout](docs/screenshots/keyboard-fidel.png) |

| Calendar | Emoji panel | Sticker panel |
| --- | --- | --- |
| ![Calendar](docs/screenshots/calendar.png) | ![Emoji](docs/screenshots/emoji-panel.png) | ![Stickers](docs/screenshots/sticker-panel.png) |

| Personal memory | Settings |
| --- | --- |
| ![Personal memory](docs/screenshots/memory.png) | ![Settings](docs/screenshots/settings.png) |

![Onboarding](docs/screenshots/onboarding.png)

Screenshots were taken on a Samsung SM-J610F (Android 10, 2018 low-end phone). The
emoji and sticker panels are drawn by the keyboard's tests.

## What is in Phase 1

- **Latin → Fidel translation** with a beam-search lattice, dictionary and
  frequency reranking. All required test vectors pass, including the loose
  spellings `tenaystlgn` and `tena yistilign`. A 60,000-word Amharic list
  (counted from Amharic Wikipedia) picks the real word among the readings and
  completes words from their first letters: on the 1,000 most common words
  typed loosely, the first suggestion is right 95% of the time (70% from the
  rules alone). Rebuild it with `scripts/build-amharic-words.py`. Insults and
  vulgar words (`not-suggested.txt`) are never offered, only written when typed in full.
- **Native IME** with QWERTY Latin, Fidel keys (tap ሀ, then pick ሀ ሁ ሂ ሃ ሄ ህ ሆ in the top row; tapping
  only the letters, ሰ ለ መ, already offers ሰላም), an as-typed Latin choice in the suggestion bar, English, punctuation,
  Ge’ez numerals, and an insert-today’s-Ethiopian-date key.
- **Candidate bar**, next-word predictions, English completion, and common
  Amharic phrases.
- **Encrypted personal memory**: SQLite rows encrypted with AES-256-GCM and a
  key held by the Android Keystore. Password, email and
  `IME_FLAG_NO_PERSONALIZED_LEARNING` fields are never learned from.
- **Clipboard**: one tap pastes what was just copied; a panel keeps copied text for
  an hour (off until turned on, encrypted, pins stay), with select all, copy and cut.
- **Fast typing**: keys act on press, two thumbs can overlap, and a key press takes
  under a millisecond to read on a 2018 budget phone, however many words were learned.
- **Emoji**: all 1,914 of Unicode 17 (a phone shows the ones its Android can draw)
  in nine groups, with recents, one skin tone for all hands and people, and search in
  Amharic, Tigrinya, Oromo and English. A word being typed offers its emoji in the bar:
  ቡና gives ☕.
- **Stickers**: 244 original drawings in 13 groups, from Buni the jebena and Anbessa the
  lion to holidays, food, places and everyday phrases in four languages. They arrive as
  real stickers in WhatsApp and Telegram, and as pictures elsewhere. The drawings are
  code: see `scripts/stickers/`.
- **Ethiopian calendar** with Gregorian dates side by side, month navigation,
  fixed and movable holidays/fasts, Bahire Hasab, a two-way converter, Ge’ez
  numerals, Amharic number words, and Ethiopian clock time.
- **Personal events and reminders**, encrypted and local only. Repeating events
  are re-armed when the app opens.
- **Home-screen widget** with today’s Ethiopian and Gregorian date.
- **Onboarding, settings and privacy page** in Amharic and English. The app
  follows the system language by default.
- **No ads, analytics, crash reporting, accounts or tracking SDKs.**

## Languages, and voice with a server

- **Tigrinya Latin → Fidel** mode with its own starter dictionary (including
  `Q`/ቐ and the `kh` series). On the Fidel keys, holding ቀ types ቐ.
- **Afaan Oromo Qubee** mode as a direct QWERTY layout with Oromo word
  suggestions and next-word hints.
- The globe key goes back to the language used before, and on through the others
  when pressed again. Amharic, Fidel keys and English are on from the start.
- Personal memory is language-tagged, so Tigrinya and Amharic picks do not
  boost each other.
- **Cloud voice typing**, only in builds with a Fidel server; otherwise there is no
  mic button. The app sends the
  recording to Fidel's backend service, which holds all provider credentials.
  There is no API-key or provider configuration in the app. Audio is uploaded
  only after the mic is tapped and an upload confirmation is accepted.
  Recordings are deleted from the phone after transcription.
- The games (Fidel learning, speed typing, word puzzles and the daily
  challenge) were **removed from scope**, along with their tab, data and high
  scores.

### Voice status

Voice is online by design and uses Fidel's backend service. The client stores
no provider key and exposes no provider configuration. Accuracy and latency
depend on the server-side model and the network; no offline WER target is
claimed. See the [Phase 2 report](docs/PHASE-2-REPORT.md) and
[cloud architecture](docs/CLOUD-ARCHITECTURE.md).

## Repository layout

```text
app/                         Expo Router screens
  (tabs)/index.tsx           Home: setup guide + try-it box
  (tabs)/calendar.tsx        Month view, converter, events
  (tabs)/settings.tsx        Theme, keyboard, language, data
  onboarding.tsx             Three-step first-launch guide
  privacy.tsx                Bilingual privacy page
  memory.tsx                 View/edit/export/clear personal memory
src/                         Shared TypeScript UI, i18n, bridge wrappers
modules/core-engine/         Local Expo Module that exposes Kotlin to JS
native/engine/               Pure Kotlin/JVM engine, no Android UI dependencies
native/keyboard/             Kotlin InputMethodService, views, widget, reminders
plugins/with-keyboard.js     Expo config plugin that wires the IME and library
assets/dictionaries/         Source phrases, generated corpus
scripts/stickers/            The sticker drawings, as code
backend/                     Optional server for voice typing and sticker updates
docs/                        Architecture, transliteration notes, phase report
artifacts/                   Final release APKs (not needed for a clean checkout)
```

The generated `android/` directory is ignored. The native projects are added by
`plugins/with-keyboard.js`, including manifest entries, R8/resource shrinking,
per-ABI splits, and release-only removal of debug overlay permissions.

## Requirements

- Node.js 22+
- JDK 17
- Android SDK with **platform 37**, **build-tools 37.0.0**, and platform-tools
- A physical Android device or an emulator for the native keyboard
- Expo development build, not Expo Go

Expo SDK 58 compiles against API 37. The app itself has `minSdk 26` (Android
8.0), `targetSdk 36`.

## Build and run

```bash
npm install --legacy-peer-deps
npx expo prebuild --platform android
npx expo run:android                # debug build on a connected device
```

For a release APK, which needs no server and asks for no internet access:

```bash
cd android && ./gradlew :app:assembleRelease    # arm64-v8a and armeabi-v7a APKs
```

The release variant is minified with R8, resource-shrunk, and uses
`useLegacyPackaging` to compress native libraries. It is signed with React
Native's debug key, which everyone has: fine for test phones, not for publishing.

### Google Play

```bash
cd android && ./gradlew :app:bundleRelease -PfidelStore=true
# app/build/outputs/bundle/release/app-release.aab
```

`-PfidelStore=true` signs with the upload key in `~/fidel-signing` (or
`-PfidelSigning=<folder>`), which is never in this repository. The folder holds
the keystore and a `signing.properties` with `storeFile`, `storePassword`,
`keyAlias` and `keyPassword`. Raise `versionCode` in `app.json` and run
`npx expo prebuild --platform android` before every upload. A phone with a test
build must uninstall it before installing Fidel from Play, because the keys differ;
export Personal memory first.

The store page is built from the real keyboard and the texts in `docs/store`:

```bash
cd native && ./gradlew :fidel-keyboard:testDebugUnitTest --tests '*StorePictures*'
pip install Pillow && python3 scripts/store/build.py   # needs Google Chrome
# build/store: pictures in English and Amharic, icon, banner, and a page to copy from
```

The generated data can be rebuilt with `npm run generate`: the lexicon, the emoji
catalog (`scripts/build-emoji.py`) and the stickers (`scripts/stickers/build.py`,
with `pip install -r scripts/stickers/requirements.txt`).

### With a server

Voice typing and sticker updates need the server in [`backend/`](backend/README.md).
Name it when building, and the APK gets the mic button, the sticker checks, and
the internet and microphone permissions:

```bash
cd android
FIDEL_BACKEND_URL=https://api.your-domain.example ./gradlew :app:assembleRelease
```

[PRIVACY.md](PRIVACY.md) describes builds without a server. Update it before
publishing one with a server; the app's own privacy page changes by itself.

The APKs listed in [`artifacts/`](artifacts) are older local-development builds.

## Tests and checks

```bash
# Pure Kotlin engine: transliteration, 515-case corpus, 1,000 common words, calendar, Bahire Hasab, crypto
cd native && ./gradlew :fidel-engine:test
./gradlew :fidel-engine:benchmark

# The real keyboard on the computer: typing, deleting, clipboard, emoji, stickers
./gradlew :fidel-keyboard:testDebugUnitTest     # pictures land in keyboard/build/keyboard-pictures

# TypeScript / Expo
npm run typecheck
npm run lint
npx expo-doctor
```

All of them pass, with **515/515 corpus cases in the top three**.

## Privacy and network behaviour

The app has no Firebase, analytics, install-referrer or tracking SDK. A release
built without a server declares only `POST_NOTIFICATIONS` (asked for when a
reminder is set), `VIBRATE` and the system-bound `BIND_INPUT_METHOD` (plus
AndroidX's auto-generated receiver permission). `INTERNET` and `RECORD_AUDIO` are
removed by `plugins/with-keyboard.js` and only return in builds with a server.

Personal memory and calendar events are encrypted with an Android Keystore key.
A reminder is scheduled with the native `AlarmManager`; no notification or
event leaves the phone. `expo-notifications` was intentionally **not** used:
SDK 58’s version pulls Firebase Messaging, install referrer and shortcut-badge
permissions into the merged manifest, which conflicts with the “no other
permissions / no tracking” rules. This deviation and its verification are
documented in the phase report.

See [PRIVACY.md](PRIVACY.md) for the bilingual privacy policy.

## Known gaps

- The corpus is 103 curated conversational utterances × 5 spellings = 515
  cases. All variants are in the dictionary, so the 100% score verifies
  coverage and ranking rather than generalisation to unseen chat text.
- The first launch after install took 2.1–4.0 s on the test phone; later cold
  launches were around 0.9–1.3 s. The < 1 s target is not guaranteed on 2018
  hardware.
- Per-key latency in the IME views was not independently instrumented; the
  engine benchmark and keyboard-open timings are what was measured.
- The home-screen widget, memory export flow and notification delivery were not
  individually device-tested. Reminder scheduling itself was verified with
  `dumpsys alarm`.
- Kotlin style linting (ktlint/detekt) is not wired up yet. ESLint, TypeScript,
  Android lintVital and Expo Doctor are configured and used; Prettier is
  available through `npm run format`.

The [phase report](docs/PHASE-0-1-REPORT.md) has the full list and next steps.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Transliteration design](docs/TRANSLITERATION.md)
- [Phase 0/1 plan](docs/PLAN.md)
- [Phase 0/1 report](docs/PHASE-0-1-REPORT.md)
- [Phase 2 plan](docs/PHASE-2-PLAN.md)
- [Phase 2 report](docs/PHASE-2-REPORT.md)
- [Phase 3 plan](docs/PHASE-3-PLAN.md)
- [Design system](docs/DESIGN-SYSTEM.md)
- [Professionalization report](docs/PROFESSIONALIZATION-REPORT.md)
- [Cloud architecture](docs/CLOUD-ARCHITECTURE.md)
- [Backend service](backend/README.md)
- [Contributing](CONTRIBUTING.md)
- [Privacy](PRIVACY.md)

## License

MIT. See [LICENSE](LICENSE).

The Amharic word list,
[`native/engine/src/main/resources/amharic-words.tsv`](native/engine/src/main/resources/amharic-words.tsv),
holds word counts from the text of the [Amharic Wikipedia](https://am.wikipedia.org)
by Wikipedia contributors, and is shared under
[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Its header
names the dump it was counted from.
# 3D-keyboard
