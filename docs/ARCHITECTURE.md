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
3. whether a reading is a real word, and how common (`WordList`),
4. previous-word bigrams,
5. personal-memory count,
6. a modest phrase-splitting bonus.

`Lexicon` loads a generated TSV. Bigrams and common phrases are derived from
multi-word entries. `Lexicon.loadEnglishDefault()` loads a separate small
starter list for English completion/prediction.

`WordList` holds the 60,000 most common Amharic words with their counts
(`amharic-words.tsv`, counted from Amharic Wikipedia by
`scripts/build-amharic-words.py`). Words are sorted, so a prefix is one range,
and a segment tree over the counts returns the most common words in a range
without scanning it. The transliterator uses it three ways: readings on their
way to a real word stay in the beam, a reading that is a word gets a bonus
that grows with its frequency, and completions offer common longer words
(with a final consonant, every vowel order of it is searched: `sel` reaches
ሰላም). The first candidate is always a reading of the letters typed, so space
never commits a word the user has not finished. The keyboard loads the list on
a background thread (`AmharicWords`); until it is ready the engine runs on its
rules alone.

Details: [TRANSLITERATION.md](TRANSLITERATION.md).

## Typing speed

A key press must stay far below one screen frame on the reference phone, a 2018
Galaxy J6+, whatever the user has typed before.

- **Touch.** `KeyPad` takes every touch in the key area and gives it to the
  nearest key. Keys act on press, each finger is followed on its own, and enter
  acts on release or when the next key is pressed. The order of events lives in
  `KeyTracker` (engine module), which has no Android imports and is unit tested.
- **Reading.** `Transliterator.readingsOf` keeps the partial readings of the last
  word, so a new letter redoes only the end of it. `TypingTest` checks that typing
  key by key suggests exactly what reading the word from scratch does.
- **Learned words.** `PersonalWords` indexes them by spelling and by Fidel, so a
  key press costs the same with 0 or 3,000 of them. New ones are saved together a
  few seconds later, in one write. `EncryptedStore` decrypts its rows once per
  process: every decryption is a round trip to the secure hardware.
- **Suggestion bar.** Chips are reused and drawn at most once per frame.
- **Cold start.** Android compiles code after it has run a few hundred times, so
  `AmharicWords` types common words in the background when the keyboard starts.
- **Context.** The previous word is remembered while typing. Asking the app for
  it is a blocking call and happens only after the cursor moves.

When the keyboard hides, `KeyTiming` logs how long key presses took, from the
touch to the letter being sent (`adb logcat -s FidelIME`). Numbers only.

| Reading one key on the J6+ | Before | After |
| --- | ---: | ---: |
| No learned words, just installed | 7.3 ms | 2.9 ms |
| 300 learned words | 108 ms | 0.5 ms |
| 1,500 learned words | not finished in time | 0.5 ms |

## Clipboard

`ClipboardHistory` listens to the phone's clipboard while the keyboard runs. It
keeps nothing until the user turns it on; then text is kept for an hour, pinned
items until removed, in one file sealed with the `EncryptedStore` key. Clips
flagged `EXTRA_IS_SENSITIVE` are never kept. The rules (order, limits, expiry)
are in `ClipList`, in the engine module, with tests.

## Emoji and stickers

`EmojiData` loads the emoji once per process on a background thread, leaves out
the ones the phone cannot draw (`Paint.hasGlyph`, asked once per Android version;
the reference phone draws 1,738 of 1,914), and holds the words that find them. Two
files in `assets/emoji`, built by `scripts/build-emoji.py`: `catalog.tsv` has every
emoji by group with the place of its skin tone and its search words, and
`suggestions.tsv` maps 1,650 words, chosen by hand in `scripts/emoji-words.txt`, to
the emoji offered while typing. A lookup is one hash, so typing stays as fast as
before.

`EmojiStickerPanel` is a `ListView` whose rows are recycled; an `EmojiCell` draws
its emoji directly on the canvas, and `StickerImages` decodes pictures at the size
shown, off the main thread, into a 12 MB cache that is emptied when the keyboard
closes.

`EmojiSearch` has a text field of its own without a focusable view, which would
steal the app's input connection. While it is open,
`FidelInputMethodService.getCurrentInputConnection()` returns the search box's
connection, so every key, every language and backspace work in it unchanged, and
nothing typed there reaches the app or Personal memory. `WordIndex` finds whole
words first, then beginnings, and treats letters that sound the same as one (ፀሐይ =
ጸሀይ).

Stickers are 512 × 512 WebP files under 100 KB in `assets/stickers`.
`StickerCommitter` offers them as `image/webp.wasticker` where the app takes that
(WhatsApp then shows a real sticker), else as WebP, else as PNG, else through the
share sheet. The drawings are SVG written by Python in `scripts/stickers/`.

## Keyboard modes and state

The IME has four modes:

- **Amharic Latin** — QWERTY, an internal Latin buffer, live Fidel composing
  text, and four candidates. Space commits the top candidate.
- **Fidel** — every letter on its own key. A tap types the letter and turns the
  top row (`FormsRow`, digits between words) into its forms. `FidelCompleter`
  finds words from the letters: a form that was picked is certain, a letter only
  tapped may still be any form, so ሰ ለ መ is offered ሰላም. That halves the taps
  on common words (`FidelCompleterTest`). Space keeps exactly what was typed.
- **English** — QWERTY with completion. Space commits the letters typed;
  "English autocorrect" (off by default) finishes the word instead.
- **Symbols** — Arabic digits, Ge’ez numerals, punctuation, with a date action.

The globe goes to the language used before this one, among those turned on in
Settings (Amharic, Fidel keys and English by default; Tigrinya and Afaan Oromoo
are optional); pressed again within 1.5 seconds it goes on through the others.
Holding it lists every language in the candidate bar. The order of use is saved,
so the keyboard opens in the language used last. While a Latin word is pending, the letters
as typed are the last, muted candidate, to keep an English word in Amharic text.
The candidate bar is a horizontal strip with an emoji button.

Backspace acts on press and repeats while held: a letter at a time for about a
second, then whole words. In a word being typed, one press removes the Latin
letters of the last Fidel letter together (`Transliterator.lastSyllableLength`),
so ላ goes in one press rather than vowel first. Selected text is deleted at
once, and an emoji made of several code points counts as one character.

The Latin buffer is intentionally kept outside the target app. The composing
span is replaced with each new reading. If the cursor moves away while a word is
being typed, `onUpdateSelection` keeps that word as shown and starts afresh, so
the next letter cannot replace it. Password, email and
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
