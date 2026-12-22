# Fidel Keyboard · ፊደል ኪቦርድ

A free, ad-free Android keyboard that turns Latin letters into Ge’ez script as
you type. Built with React Native + Expo for the app shell and a native Kotlin
`InputMethodService` for the keyboard itself. Typing, calendar and personal
memory work offline. Cloud voice and scanner OCR are provided by Fidel's
central backend service; users never configure providers or supply API keys.

**Phases 0–3 are implemented at this snapshot.** Phase 2 has Tigrinya/Afaan
Oromo typing and cloud voice; games were removed. Phase 3 is the cloud-VLM
scanner with multi-page capture, searchable/editable OCR text and PDF export.
Translation, Tesseract, automatic edge detection/perspective correction and the
extra languages are out of scope. See the phase reports for results and gaps.

| Home | Fidel keyboard | Fidel layout |
| --- | --- | --- |
| ![Home](docs/screenshots/home.png) | ![Keyboard](docs/screenshots/keyboard-latin.png) | ![Fidel layout](docs/screenshots/keyboard-fidel.png) |

| Calendar | Emoji panel | Sticker panel |
| --- | --- | --- |
| ![Calendar](docs/screenshots/calendar.png) | ![Emoji](docs/screenshots/emoji-panel.png) | ![Stickers](docs/screenshots/sticker-panel.png) |

| Voice confirmation | OCR confirmation |
| --- | --- |
| ![Voice upload](docs/screenshots/voice-consent.png) | ![OCR upload](docs/screenshots/scanner-ocr-consent.png) |

Screenshots were taken on a Samsung SM-J610F (Android 10, 2018 low-end phone).

## What is in Phase 1

- **Latin → Fidel translation** with a beam-search lattice, dictionary and
  frequency reranking. All required test vectors pass, including the loose
  spellings `tenaystlgn` and `tena yistilign`.
- **Native IME** with QWERTY Latin, a Fidel consonant layout (long-press or
  swipe opens the seven orders plus wa), raw Latin mode, English, punctuation,
  Ge’ez numerals, and an insert-today’s-Ethiopian-date key.
- **Candidate bar**, next-word predictions, English completion, and common
  Amharic phrases.
- **Encrypted personal memory**: SQLite rows encrypted with AES-256-GCM and a
  key held by the Android Keystore. Password, email and
  `IME_FLAG_NO_PERSONALIZED_LEARNING` fields are never learned from.
- **Emoji and sticker panel** with Amharic keyword filters, a built-in sticker
  pack (placeholder artwork), `InputConnectionCompat.commitContent`, and a
  share-sheet fallback.
- **Ethiopian calendar** with Gregorian dates side by side, month navigation,
  fixed and movable holidays/fasts, Bahire Hasab, a two-way converter, Ge’ez
  numerals, Amharic number words, and Ethiopian clock time.
- **Personal events and reminders**, encrypted and local only. Repeating events
  are re-armed when the app opens.
- **Home-screen widget** with today’s Ethiopian and Gregorian date.
- **Onboarding, settings and privacy page** in Amharic and English. The app
  follows the system language by default.
- **No ads, analytics, crash reporting, accounts or tracking SDKs.**

## Phase 2 (languages and cloud voice)

- **Tigrinya Latin → Fidel** mode with its own starter dictionary (including
  `Q`/ቐ and the `kh` series). The Tigrinya `ቀ` key exposes the ቐ row in the
  Fidel order picker.
- **Afaan Oromo Qubee** mode as a direct QWERTY layout with Oromo word
  suggestions and next-word hints.
- The globe key cycles **Amharic → Tigrinya → Fidel → Afaan Oromo → English**.
- Personal memory is language-tagged, so Tigrinya and Amharic picks do not
  boost each other.
- **Cloud voice typing** on the keyboard mic button. The app sends the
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

## Phase 3 (cloud-VLM scanner)

- **Document capture** from the system camera with a manual crop step.
- **Multi-page list** stored in app storage. Pages can be deleted or cleared.
- **Cloud VLM OCR** through Fidel's backend service. Provider credentials,
  base URLs and model choice live only on the server; there is no cloud
  configuration UI in the app.
- Each page is uploaded only after an explicit **Extract text** confirmation.
- Extracted text is editable, searchable and copyable. No translation action.
- **PDF export** through the share sheet, built locally from the page images.
- Camera permission is requested when the first page is captured.

Not implemented from the original scanner target: live edge detection, automatic
perspective correction, filters and auto-capture. Capture currently uses the
system camera and its manual crop screen.

## Repository layout

```text
app/                         Expo Router screens
  (tabs)/index.tsx           Home: setup guide + try-it box
  (tabs)/calendar.tsx        Month view, converter, events
  (tabs)/scan.tsx            Cloud-VLM scanner, pages, OCR text, PDF
  (tabs)/settings.tsx        Theme, keyboard, language, cloud, data
  onboarding.tsx             Three-step first-launch guide
  privacy.tsx                Bilingual privacy page
  memory.tsx                 View/edit/export/clear personal memory
src/                         Shared TypeScript UI, i18n, bridge wrappers
modules/core-engine/         Local Expo Module that exposes Kotlin to JS
native/engine/               Pure Kotlin/JVM engine, no Android UI dependencies
native/keyboard/             Kotlin InputMethodService, views, widget, reminders
plugins/with-keyboard.js     Expo config plugin that wires the IME and library
assets/dictionaries/         Source phrases, generated corpus
assets/stickers/             Sticker artwork and CREDITS.md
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

The cloud features require a build-time backend URL. No user-facing cloud
configuration exists.

For local development, run the reference backend and reverse its port:

```bash
cd backend && cp .env.example .env   # fill server-only provider key
cd .. && ./scripts/run-local-backend.sh
adb reverse tcp:8787 tcp:8787
# then build with FIDEL_BACKEND_URL=http://127.0.0.1:8787
```

```bash
FIDEL_BACKEND_URL=https://api.your-domain.example npm run prebuild
npm install --legacy-peer-deps
npm run generate                    # regenerates lexicon + chat corpus + placeholder stickers
npx expo prebuild --platform android
npx expo run:android                # debug build on a connected device
```

For a release APK:

```bash
cd android
FIDEL_BACKEND_URL=https://api.your-domain.example \
  ./gradlew :app:assembleRelease    # builds arm64-v8a + armeabi-v7a split APKs
```

The release variant is minified with R8, resource-shrunk, and uses
`useLegacyPackaging` to compress native libraries into the split APK. It is
signed with the generated debug keystore for local installation; create a real
upload key before publishing.

The current APKs in [`artifacts/`](artifacts) are **local-development builds**
wired to `http://127.0.0.1:8787`; they require the local backend plus
`adb reverse`. A production APK must be rebuilt with the public HTTPS
`FIDEL_BACKEND_URL`. Sizes:

| APK | Bytes | Download size |
| --- | ---: | ---: |
| `fidel-arm64-v8a-release.apk` | 14,152,114 | 13.50 MiB / 14.15 MB |
| `fidel-armeabi-v7a-release.apk` | 13,170,194 | 12.56 MiB / 13.17 MB |

SHA-256 checksums are in [artifacts/README.md](artifacts/README.md).

## Tests and checks

```bash
# Pure Kotlin engine: transliteration, 515-case corpus, calendar, Bahire Hasab, crypto
cd native && ./gradlew :fidel-engine:test
./gradlew :fidel-engine:benchmark

# TypeScript / Expo
npm run typecheck
npm run lint
npx expo-doctor
```

Expected engine result: **15 tests pass**, **515/515 corpus cases in the top
three**, and a warm JVM benchmark around **0.06 ms per transliteration call**.
These numbers are reproduced in the phase report.

## Privacy and network behaviour

The app has no Firebase, analytics, install-referrer or tracking SDK. The
manifest keeps `INTERNET`, `CAMERA`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`,
`VIBRATE` and the system-bound `BIND_INPUT_METHOD` service permission (plus
AndroidX’s auto-generated receiver permission). `RECORD_AUDIO` is requested only
when the mic button is first tapped, and `CAMERA` only when the scanner captures
a page. The legacy `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE`
permissions pulled by the image picker are explicitly blocked.

Personal memory and calendar events are encrypted with an Android Keystore key.
A reminder is scheduled with the native `AlarmManager`; no notification or
event leaves the phone. `expo-notifications` was intentionally **not** used:
SDK 58’s version pulls Firebase Messaging, install referrer and shortcut-badge
permissions into the merged manifest, which conflicts with the “no other
permissions / no tracking” rules. This deviation and its verification are
documented in the phase report.

See [PRIVACY.md](PRIVACY.md) for the bilingual privacy policy.

## Known gaps

- Cloud voice and OCR require internet and a configured Fidel backend. The
  local-backend APK was device-tested end-to-end with a mock provider: voice
  inserted `mock transcript` and OCR returned `mock ocr text`. The real provider
  was not tested because no server-side provider key was supplied. The backend
  must still be deployed with HTTPS and protected at the edge.
- The client contains no provider API key or provider setting. Provider
  credentials exist only in the server environment; the server must be deployed
  and protected with HTTPS/rate limits.
- The scanner uses the system camera and manual crop. Live edge detection,
  perspective correction, filters and auto-capture are not implemented.
- Scanned pages and OCR text are stored unencrypted in app storage. They stay
  until the user deletes them. This differs from the encrypted personal-memory
  store.
- The scanner adds native dependencies and was expected to raise APK size; see
  the artifact table.
- The corpus is 103 curated conversational utterances × 5 spellings = 515
  cases. All variants are in the dictionary, so the 100% score verifies
  coverage and ranking rather than generalisation to unseen chat text.
- The sticker artwork is placeholder art, not the planned AI-generated final
  set. Each placeholder is a few KB and is listed in
  [assets/stickers/CREDITS.md](assets/stickers/CREDITS.md).
- Emoji search is implemented as Amharic/English keyword chips, not a
  free-text search field inside the IME.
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
- [Cloud architecture](docs/CLOUD-ARCHITECTURE.md)
- [Backend service](backend/README.md)
- [Contributing](CONTRIBUTING.md)
- [Privacy](PRIVACY.md)

## License

MIT. See [LICENSE](LICENSE).
# 3D-keyboard
