# Phase 2 report (revised)

> Superseded: the client-side provider-key configuration described in this
> document was removed. Cloud voice/OCR now use the managed Fidel backend; see
> [CLOUD-ARCHITECTURE.md](CLOUD-ARCHITECTURE.md) and [PHASE-3-REPORT.md](PHASE-3-REPORT.md).


Date: 2026-12-22 · Device: Samsung SM-J610F (Android 10, armv7) · App version:
**1.2.0 (versionCode 3)** · Build: Expo SDK 58.1.4, React Native 0.88.2,
compileSdk 37, minSdk 26.

## Final status

| Item | Status |
| --- | --- |
| Tigrinya Latin → Fidel typing | Implemented |
| Afaan Oromo Qubee typing | Implemented |
| Cloud voice typing (user-provided OpenAI-compatible endpoint) | Implemented |
| Games (Fidel, speed, word, daily) | **Removed from scope** |
| Offline speech / WER target | **Removed from scope** |
| Translation | Removed from scope |
| Scanner / cloud VLM OCR | Implemented in Phase 3 (see Phase 3 report) |

The earlier voice-blocker decision was superseded by a product decision to move
voice to the cloud. It uses the user's own provider key and has no on-device
speech model.

## Languages

- Tigrinya transliteration with the fourth-order glottal (`a` → ኣ), its `Q`/ቐ
  consonant and `kh` series, and a starter dictionary.
- The Tigrinya `ቀ` key exposes the ቐ row in the Fidel order picker.
- Afaan Oromo Qubee is a direct QWERTY mode with Oromo completion and next-word
  hints.
- The globe cycle is **Amharic → Tigrinya → Fidel → Afaan Oromo → English**.
- Personal memory records are language-tagged (`am` or `ti`).

## Cloud voice

- Settings → Cloud voice stores a base URL, speech model and API key. The base
  URL and model are preferences; the API key is encrypted through
  `EncryptedStore` using the Android Keystore.
- `RECORD_AUDIO` is requested the first time the microphone is tapped.
- After permission is available, every recording shows an in-keyboard
  confirmation naming the provider host. Audio is uploaded only after **Record**.
- The keyboard records AAC/M4A (16 kHz, 64 kbps), sends a
  `multipart/form-data` request to `<base>/audio/transcriptions`, and inserts
  the returned text. Recordings are deleted after the request.
- The mic is hidden in password, email and no-personalised-learning fields.
- No API key is embedded in the APK. No app server, analytics or speech pack is
  included.

### IME dialog note

`InputMethodService` is not an Activity, so an ordinary `AlertDialog` failed with
`BadTokenException` on the test phone. The IME consent and Fidel-order dialogs
now use the IME window token with `TYPE_INPUT_METHOD`; this was fixed on the
device.

## What was removed

The games tab, game components, game data, local high-score store, game bridge
methods and game strings were removed. The Fidel keyboard no longer has a games
tab. `GameScoreStore.kt` is gone.

## Test results

| Check | Result |
| --- | --- |
| Engine tests | 15 passed |
| Required Amharic vectors | Pass |
| Tigrinya vectors | `kemey aleka` → ከመይ ኣለኻ; `tsebuq iye` → ጽቡቕ እየ; `yekenyeley` → የቐንየለይ; `Qal` → ቃል |
| Oromo lexicon | `gal` → `galatoomi`; `akkam` bigrams → `bulte`/`oolte` |
| Amharic corpus | 515/515 top-3 |
| Engine benchmark | 0.0557 ms/call over 28,000 warm calls |
| TypeScript | Pass |
| ESLint | 0 errors, 0 warnings |
| Expo Doctor | 20/20 |
| Release build, R8 and lintVital | Pass |

### Device verification

- Installed the armeabi-v7a release on the SM-J610F.
- Tested the Cloud voice settings card: saved a (temporary) API key, confirmed
  it displayed as stored, and removed it afterwards.
- First mic tap with no permission presented the Android microphone permission
  dialog. The permission-activity callback path was re-tested after the
  `BadTokenException` fix; granting permission did not crash the IME.
- With permission granted, the mic presented the per-recording upload dialog
  naming `api.openai.com`.
- Confirming **Record** started capture; the mic button changed to stop and the
  “Listening…” toast appeared. Hiding the keyboard cancelled and deleted the
  recording before any upload.
- The temporary API key was removed and `RECORD_AUDIO` was revoked again before
  leaving the device. The final v1.2.0 build was installed and launched; the
  Games tab is gone and the tab bar has Home, Calendar and Settings.
- **Live transcription was not tested** because no real provider key was
  supplied. A fake key was removed without uploading. The HTTP request code is
  compile-tested, not end-to-end tested.

## APK sizes

| Artifact | ABI | Bytes | Size |
| --- | --- | ---: | ---: |
| `artifacts/fidel-arm64-v8a-release.apk` | arm64-v8a | 12,298,803 | 11.73 MiB / 12.30 MB |
| `artifacts/fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,512,073 | 10.98 MiB / 11.51 MB |

SHA-256:

```text
b80e9f38b674bbbb87c9575f52d4bc59c3c0d640c1ca51d75defb9dc496a2901  fidel-arm64-v8a-release.apk
463a3fb8a5ea686170aa0f039b204d1492c41418d0af333d93c7292e309f3498  fidel-armeabi-v7a-release.apk
```

## Known gaps

- No live cloud transcription test or accuracy measurement; that needs a real
  provider API key and a labelled Amharic audio set if quality is to be claimed.
- Provider latency, retention and billing are outside the app's control.
- The scanner is implemented in Phase 3; see the Phase 3 report for its own gaps.
- The scanner's camera/OpenCV work and the shared cloud credential flow for OCR
  remain open.
- Games, translation, Tesseract, offline speech packs and Somali/Sidama/Wolaytta
  are out of scope.

## Phase 3 note

The revised Phase 3 is scanner + cloud VLM OCR only. Translation, Tesseract and
the extra languages were removed. See [the Phase 3 plan](PHASE-3-PLAN.md) and
[the Phase 3 report](PHASE-3-REPORT.md).
