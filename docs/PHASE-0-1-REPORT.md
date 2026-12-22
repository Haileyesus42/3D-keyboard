# Phase 0 and Phase 1 report

Date: 2026-12-22 · Device: Samsung SM-J610F (Android 10, armv7, 2018 low-end
phone) · Build: Expo SDK 58.1.4, React Native 0.88.2, React 19.3.0, JDK 17,
compileSdk 37, targetSdk 36, minSdk 26.

## Outcome

Phase 0 is complete. Phase 1 is built and installable as a signed release APK.
Most acceptance checks were verified on a real low-end phone. Remaining gaps and
deviations are listed below rather than hidden.

![Final home screen](screenshots/home.png)

## What was built

**Phase 0**
- Pure Kotlin transliteration engine with a token lattice, beam search,
  dictionary/frequency reranking, previous-word bigrams and personal-memory
  support.
- 515-case chat corpus generated from 103 curated utterances × five spellings.
- JUnit tests for the required vectors, rule-only readings, calendar, Bahire
  Hasab, crypto and corpus accuracy.
- Local Expo Module (`CoreEngine`) and a try-it box that calls it through the
  module.

**Phase 1**
- Kotlin `InputMethodService` with native Android views: Latin→Fidel QWERTY,
  Fidel consonant layout, English, symbols, raw mode, candidate bar, shift,
  key sound/vibration, adjustable height, light/dark themes, accessible
  content descriptions.
- Fidel layout long-press/swipe order picker and a direct “insert today’s
  Ethiopian date” key.
- Password/email/no-learning safeguards; raw mode forced in password/email
  fields.
- Encrypted personal memory (SQLite + Android Keystore AES-GCM), with list,
  edit, add, delete, export-to-choose-file and clear. Words are learned from
  real commits and boost future candidates.
- Emoji panel with Amharic/English keyword filters; sticker pack with
  `InputConnectionCompat.commitContent` and share fallback.
- Ethiopian calendar month view with Gregorian dates, fixed/movable feasts,
  tabular-Hijri approximations, two-way converter, Amharic words, Ge’ez
  numerals, Arabic numerals and Ethiopian clock time.
- Encrypted calendar events, repeating/yearly events, and local reminders.
- Home-screen widget with today’s Ethiopian and Gregorian date.
- Amharic + English app UI, onboarding, settings, privacy page.
- Release build: R8, resource shrinking, per-ABI splits, compressed native libs,
  manifest cleanup, R8 keep rules for the IME/widget.
- IME navigation bar now matches the keyboard background (light icons and no
  white strip under the keyboard), verified on the phone.

## Test results

| Check | Result |
| --- | --- |
| `./gradlew :fidel-engine:test` | **11 passed, 0 failed** |
| Required transliteration vectors | All pass; first four top-1 |
| Loose spellings (`tena yistilign`, `tenaystlgn`, `t'ena yisTilign`) | In top three; top-1 for the tested forms |
| Corpus accuracy | **515/515 top-1 (100%)** |
| Calendar vectors | All six required vectors pass both directions |
| Bahire Hasab Fasika | 2024-05-05, 2025-04-20, 2026-04-12 pass |
| SecretBox round-trip / wrong key | Pass |
| TypeScript (`tsc --noEmit`) | Pass |
| ESLint (`expo lint`) | 0 errors, 0 warnings |
| Expo Doctor | 20/20 checks pass |
| Android release build (`lintVital`, R8) | Pass |
| Engine benchmark (warm JVM) | 0.0595 ms/call over 28,000 calls |
| Device install and launch | Pass |
| Real IME typing `selam` | Produced `ሰላም`; space committed it |
| Personal memory after commit | 1 word visible in Settings |
| Fidel layout | Rendered; globe switch verified |
| Emoji and sticker panels | Opened; Amharic filters and illustrations visible |
| Reminder scheduling | `dumpsys alarm` showed the Fidel reminder for 2026-12-22 09:00 |
| Final release manifest | Only allowed user-facing permissions (below) |

### Device measurements

| Measurement | Result |
| --- | --- |
| IME view creation (`createInputView`) | 64–80 ms |
| IME input start (`startInputView`) | 41–66 ms |
| Total measured IME work | 116–146 ms (system window-show overhead not isolated) |
| App launch, first launch after install | 2.1–4.0 s (varies after dexopt/profile install) |
| Later app launches | 0.9–1.3 s typical; one 2.86 s immediately after an update |
| Keyboard memory while typing | Not measured |
| Key-down → screen latency in the IME | Not independently instrumented; engine cost measured separately |

The < 200 ms keyboard target is met on this phone by the measured IME work. The
< 1 s app-open target is met on later launches, not reliably on the very first
launch after installation.

### Final APKs

| Artifact | ABI | Bytes | Size |
| --- | --- | ---: | ---: |
| `artifacts/fidel-arm64-v8a-release.apk` | arm64-v8a | 12,298,803 | 11.73 MiB / 12.30 MB |
| `artifacts/fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,512,073 | 10.98 MiB / 11.51 MB |

SHA-256:

```text
b80e9f38b674bbbb87c9575f52d4bc59c3c0d640c1ca51d75defb9dc496a2901  fidel-arm64-v8a-release.apk
463a3fb8a5ea686170aa0f039b204d1492c41418d0af333d93c7292e309f3498  fidel-armeabi-v7a-release.apk
```

The per-ABI download is below 12 MiB. The core 12 MB target is therefore met in
MiB terms (and the 20 MB core budget is met in decimal MB as well). The APKs are
signed with the local debug key; replace it with an upload key for Play.

### Final manifest

Release APK permissions observed with `aapt2 dump badging`:

```text
android.permission.INTERNET
android.permission.POST_NOTIFICATIONS
android.permission.VIBRATE
et.fidel.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION  (AndroidX auto-generated)
```

`BIND_INPUT_METHOD` is attached to the IME service, not requested at runtime.
`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, Firebase/GMS permissions,
`RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `C2DM`, install
referrer and shortcut-badge permissions are absent from release. The debug
variant keeps React Native’s debug overlay permission; the release manifest
removes it.

## Deviations and trade-offs

### 1. expo-notifications was replaced by native local notifications

`expo-notifications` 58.1.12 was implemented first. Its transitive dependency
on Firebase Messaging, install referrer and ShortcutBadger brought extra
permissions (`C2DM`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, install-referrer,
shortcut-badge reads/writes, etc.) into the merged manifest. That conflicts with
the “no other permissions” and “no tracking” rules, and it adds cloud-messaging
code the app does not use.

The replacement is a small native `AlarmManager` + `NotificationManager` path:

- channel `fidel-reminders`
- `setAndAllowWhileIdle` (no exact-alarm permission)
- notification posted by `ReminderReceiver`
- next occurrence computed from the engine
- repeating events re-armed on app launch

Reminder scheduling was verified with `dumpsys alarm`. Notification delivery
itself was not waited for, and reboot re-arming is deliberately omitted because
`RECEIVE_BOOT_COMPLETED` is not on the allowed permission list. Opening the app
re-arms reminders.

### 2. Corpus size

The requirement asked for at least 500 real chat phrases. The suite contains
**515 cases** but they come from **103 curated common utterances × five
spellings**. All spellings are learned as aliases. The 100% score therefore
shows coverage and ranking stability, not generalisation to unseen chat text;
the rule-only tests are the cold-start check. More independent utterances are
needed before claiming a real-world accuracy number.

### 3. Sticker artwork (resolved)

The pack is 16 stickers covering jebena, mesob, injera, habesha kemis, netela,
Demera, Meskel, Timket, Lalibela, eskista, the flag, Enkutatash, Genna, Eid,
coffee and mehaber. During this phase the images were procedural placeholders
visibly marked “art placeholder”. The 2026 professionalization pass regenerated
them as original illustrations without placeholder labels. Details:
`assets/stickers/CREDITS.md`.

### 4. Emoji search is keyword chips

The IME has no focusable text field inside its emoji panel, because an EditText
inside an IME can steal focus and re-enter the input connection. Search is
implemented as Amharic/English keyword chips (`ፍቅር`, `ሳቅ`, `ምግብ`, …). The example
`ፍቅር` → ❤️ works. Arbitrary free-text search is not implemented.

### 5. Calendar wording

- “Tsome Nebiyat” is included as the Advent fast beginning 15 November
  (Gregorian), not as a Bahire Hasab computation. The Alexandrian computus
  provides Nineveh, Abiy Tsom, Siklet, Fasika, Erget, Paraclete and Tsome
  Hawaryat.
- Muslim holidays are tabular-Hijri estimates and are labelled approximate.
- Genna is 28 Tahsas when the preceding Pagume had six days, keeping it on
  7 January.

### 6. Other limitations

- The app UI controls meet 48 dp; 10-key IME rows are 48 dp tall but cannot also
  be 48 dp wide on a 360 dp phone. This is an unavoidable width trade-off.
- Long-press or swipe opens the eight-form picker; swipe direction does not
  directly choose an order.
- The widget, the memory export-to-file flow, the converter UI and notification
  delivery were not individually device-tested. Their code and the underlying
  engine/store tests exist.
- The Android 13+ runtime notification permission path was not exercised on
  this Android 10 device.
- `useLegacyPackaging` compresses native libraries to meet the size target. It
  extracts the libraries at install time and may slightly increase storage use.
- The engine benchmark is JVM, not an on-device benchmark.
- Key-down → screen latency and keyboard memory were not instrumented.
- No packet capture was taken. The conclusion “no network calls” is based on
  source/dependency inspection: no app network code, no Firebase/analytics SDK,
  and no network permission use. The INTERNET permission is reserved for later
  optional pack downloads.

## Not started at Phase 1

Per the instruction to work in phases, Phase 2 (voice typing, Afaan Oromo,
Tigrinya, games) and Phase 3 (OCR scanner, translation, additional languages)
were not started at that time. Later scope decisions removed games, translation
and offline speech, and moved voice and OCR to user-configured cloud providers.
See the [Phase 2 report](PHASE-2-REPORT.md) and [Phase 3 plan](PHASE-3-PLAN.md)
for the current state.

## Next steps

1. Expand the phrase corpus to independent, representative chat utterances and
   report a held-out accuracy number.
2. Add ktlint/detekt and wire the provided GitHub Actions workflow in a real
   repository.
3. Replace the original sticker illustrations with credited AI artwork if desired, and add final
   asset licensing.
4. Decide whether to add a free-text emoji search interaction without focus
   theft, or expose search from the app side.
5. Device-test the widget, export flow, system-language switching and
   notification delivery; run the AVD 2 GB RAM profile for key latency.
6. Re-arm reminders after reboot only if the permission policy is relaxed to
   allow `RECEIVE_BOOT_COMPLETED`.
7. Start Phase 2 only after these Phase 1 gaps are accepted.
