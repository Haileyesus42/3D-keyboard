# Phase 0 and Phase 1 plan

> Historical note: this plan describes the Phase 0/1 build before later scope
> changes. Phase 2 now includes cloud voice, and games, translation and offline
> speech were removed. See the current phase reports for the active scope.

This is the plan used for the Phase 0/1 build. It records the files, libraries
and size trade-offs before implementation and is updated with the measured
result.

## Scope

**Phase 0:** the pure Kotlin transliteration engine, its tests and a React
Native bridge screen.

**Phase 1:** native IME, candidates/suggestions, encrypted memory, emoji and
stickers, calendar/converter/holidays, events/reminders, widget, settings,
onboarding and privacy.

Explicitly out of scope: voice, games, OCR, translation, Afaan Oromo/Tigrinya
typing, and additional languages.

## Files to create

```text
native/engine/
  src/main/kotlin/et/fidel/engine/
    FidelAlphabet.kt        Ethiopic syllable grid
    Transliterator.kt       beam lattice + reranking
    Lexicon.kt              dictionary, bigrams, completions
    EthiopianCalendar.kt    JDN conversion + Ethiopian time
    BahireHasab.kt          computus
    Holidays.kt             fixed/movable/Muslim holidays
    EthiopianDateFormatter.kt words, Ge'ez numerals, Arabic numerals
    HijriCalendar.kt        tabular Hijri approximation
    SecretBox.kt            AES-256-GCM
    TransliterationBenchmark.kt
  src/test/kotlin/...       JUnit tests
  src/test/resources/chat-corpus.tsv (generated, 515 cases)

native/keyboard/
  AndroidManifest.xml       IME service, widget, FileProvider, reminder receiver
  res/xml/method.xml        IME declaration
  kotlin/.../
    FidelInputMethodService.kt
    KeyboardSettings.kt
    KeyboardPalette.kt
    EncryptedStore.kt
    EmojiStickerPanel.kt
    StickerCommitter.kt
    ReminderScheduler.kt
    ReminderReceiver.kt
    FidelWidgetProvider.kt

modules/core-engine/        Expo Module (Kotlin) bridge

app/                        Expo Router screens
src/                        TypeScript UI/i18n/bridge
plugins/with-keyboard.js    native wiring config plugin
scripts/                    data, sticker, icon and size-check scripts
```

## Dependencies and why

| Dependency | Version | Purpose | Cost |
| --- | --- | --- | --- |
| Expo | 58.1.4 | managed native build, modules | largest fixed cost |
| React Native / React | 0.88.2 / 19.3.0 | app UI | Hermes + native runtime |
| Expo Router | 58.1.1 | file-based tabs/screens | small JS |
| React Native Screens | 4.31.0 | native stack/tabs | small native |
| safe-area-context | 5.11.1 | notch/tab insets | small native |
| expo-build-properties | 58.0.12 | SDK 37, R8, packaging | build-time only |
| expo-system-ui | 58.0.7 | system theme background | small native |
| expo-linking / constants / status-bar | SDK 58 | Router/runtime support | small |
| AndroidX core-ktx | 1.16.0 | FileProvider, NotificationCompat, InputConnectionCompat | bundled with keyboard |
| Kotlin stdlib | (from Expo/SDK) | engine + keyboard | already in runtime |
| JUnit | 4.13.2 | engine tests | test only |
| TypeScript / ESLint / Prettier | SDK-matching | JS quality | dev only |

No database encryption library (SQLCipher), ML runtime, OCR, camera or speech
dependency is included in Phase 1. `expo-notifications` was in the first
implementation and then removed; see the trade-off section.

## Size budget plan

- R8/ProGuard, resource shrinking, PNG crunching and per-ABI splits.
- Hermes for the JS bundle.
- `useLegacyPackaging=true` to compress native libraries in the split APKs.
- Two production ABIs: `arm64-v8a` and `armeabi-v7a`.
- 32-bit build is useful for older phones such as the SM-J610F used for
  verification.
- No artwork larger than 30 KB; current sticker illustrations are 2–4 KB.

Final result: see the size table in `docs/PHASE-0-1-REPORT.md`.

## Test plan

1. All required transliteration vectors, top-1 for the first four and top-3
   where allowed.
2. At least 500 chat-style cases.
3. Required Gregorian conversion vectors and Pagume leap-year lengths.
4. Required Fasika vectors from Bahire Hasab.
5. SecretBox round-trip and wrong-key rejection.
6. Device smoke test: install release APK, select IME, type `selam`, commit,
   verify remembered word, switch to Fidel layout, open emoji/sticker panel,
   schedule a personal reminder.
7. Build size and manifest permission check.

## Build order

1. Engine and tests.
2. Keyboard library.
3. Expo Module.
4. Expo config plugin, prebuild and native release build.
5. App screens.
6. Device verification, docs and CI.

## Measured result

- Engine tests: 11 passed.
- Corpus: 515 cases, 100% top-3 (all in the lexicon).
- Release APKs: 11.75 MiB (arm64) and 11.00 MiB (armeabi-v7a).
- On the SM-J610F: IME view work 64–80 ms + 41–66 ms; first launch after
  install 2.1–4.0 s, later starts about 0.9–1.3 s.
- Reminder alarm verified in `dumpsys alarm`; spelling memory verified after a
  real keyboard commit.

Details and gaps: [PHASE-0-1-REPORT.md](PHASE-0-1-REPORT.md).
