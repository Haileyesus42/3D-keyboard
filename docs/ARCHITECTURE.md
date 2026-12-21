# Architecture

```text
┌──────────────────────────── app process ─────────────────────────────┐
│                                                                      │
│  Expo Router screens (React Native, TypeScript)                      │
│         │                                                            │
│         │ requireNativeModule('CoreEngine')                          │
│         ▼                                                            │
│  modules/core-engine  ── local Expo Module (Kotlin)                  │
│         │                                                            │
│         ├── native/engine   pure Kotlin/JVM: transliteration,        │
│         │                   dictionary, calendar, holidays, crypto   │
│         │                                                            │
│         ├── native/keyboard EncryptedStore, settings, alarm/reminder │
│         │                   helpers, widget provider                 │
│         │                                                            │
│         └── Android Keystore + SQLite (fidel_private.db)             │
│                                                                      │
│  IME process (same app process in practice)                          │
│    FidelInputMethodService ── engine + EncryptedStore + settings     │
│                                                                      │
│  Widget provider ── calendar engine                                  │
└──────────────────────────────────────────────────────────────────────┘
```

## Why the keyboard is native

The IME is a Kotlin `InputMethodService` with Android `View` objects. Rendering
the keyboard with React Native would add a JS runtime and bridge round-trip to
every focus event; the target is a keyboard that appears in under 200 ms on a
low-end phone. The app's try-it box uses the same engine through the Expo
Module, so language behaviour has one source of truth.

## Language engine

`Transliterator` has no Android imports. It builds the candidate lattice from
`FidelAlphabet` rows, adds dictionary readings, and reranks with:

1. exact dictionary/phrase frequency,
2. rule penalties for loose readings,
3. previous-word bigrams,
4. personal-memory count,
5. a modest phrase-splitting bonus.

`Lexicon` loads a generated TSV. Bigrams and common phrases are derived from
multi-word entries. `Lexicon.loadEnglishDefault()` loads a separate small
starter list for English completion/prediction.

Details: [TRANSLITERATION.md](TRANSLITERATION.md).

## Keyboard modes and state

The IME has four modes:

- **Amharic Latin** — QWERTY, an internal Latin buffer, live Fidel composing
  text, and three candidates. Space commits the top candidate.
- **Fidel** — base consonant layout; a long-press or swipe opens the eight
  forms; the bottom row has ፣, ። and the date action.
- **English** — QWERTY with completion and optional autocorrect.
- **Symbols** — Arabic digits, Ge’ez numerals, punctuation, with a date action.

The globe cycles Amharic → Fidel → English. The raw toggle is in the candidate
bar. The candidate bar is a horizontal strip with an emoji button. The emoji
panel is a separate IME-body view; it never creates a focusable text field,
which avoids re-entering the input connection.

The Latin buffer is intentionally kept outside the target app. The composing
span is replaced with each new reading. Password, email and
`IME_FLAG_NO_PERSONALIZED_LEARNING` contexts disable learning; password and
email fields are forced into raw mode and suggestions are hidden.

## Storage and privacy

`EncryptedStore` is a SQLite helper with two tables. Only row ids/timestamps
are plaintext. The JSON payloads for memory and events are encrypted with
AES-256-GCM (`SecretBox`) using a key generated in the Android Keystore. The
encryption code accepts either a caller nonce (JVM tests) or a
Keystore-generated nonce (Android).

`PRAGMA secure_delete` was removed after it produced a runtime SQLite error on
Android 10. Deleted records are still unreadable because their payloads are
encrypted; the trade-off is that an old ciphertext may remain in a database free
page until the page is reused.

Password/email/no-learning detection is implemented in the service from
`EditorInfo.inputType` and `EditorInfo.imeOptions`.

## Settings

`KeyboardSettings` is a SharedPreferences wrapper shared by the app, IME and
module. It stores theme, key height, sound, vibration, learning, suggestions,
autocorrect, comma mapping, app language and onboarding completion.

## Calendar

`EthiopianCalendar` implements the integer JDN conversion and Gregorian
round-trip. `BahireHasab` implements the Alexandrian computus with the weekday
tewsak. Fixed feasts, movable feasts, Labour Day, the Advent fast start and
tabular-Hijri estimates are combined in `HolidayCalendar`. The app receives a
ready-to-render month and holiday metadata; it does not hard-code month lengths.

Reminders are local only. The app converts the next Ethiopian occurrence with
`toGregorian` and gives the timestamp to `ReminderScheduler`, which uses
`AlarmManager.setAndAllowWhileIdle`; `ReminderReceiver` posts a notification on
a channel created by the app. Repeating events are re-armed on app launch. The
device has no boot receiver, so a reboot requires opening the app before the
next reminder is armed.

## Native wiring

`plugins/with-keyboard.js` adds `:fidel-engine` and `:fidel-keyboard` to
`settings.gradle`, adds the keyboard app dependency, injects ABI splits, enables
R8/resource shrinking, enforces SDK 37, and removes legacy storage and debug-only
overlay permissions from release. The IME service, FileProvider, widget and
reminder receiver live in `native/keyboard/AndroidManifest.xml` so the manifest
merger includes them whenever the library is an app dependency.

## Testing layers

- JVM: transliteration rules, corpus, calendar, computus, crypto.
- Static: TypeScript strict, ESLint, Expo Doctor.
- Native build: R8 release, merged-manifest checks, APK size/sha.
- Device: Samsung SM-J610F, Android 10, armeabi-v7a, real keyboard input and
  reminder alarm inspection.
