# Phase 2 report (partial)

Date: 2026-12-22 · Device: Samsung SM-J610F (Android 10, armv7) · App version:
**1.1.0 (versionCode 2)** · Build: Expo SDK 58.1.4, React Native 0.88.2,
compileSdk 37, minSdk 26.

## Status

| Phase 2 item | Status |
| --- | --- |
| Tigrinya typing | **Implemented** — Latin→Fidel mode, starter dictionary, `Q`/ቐ support |
| Afaan Oromo typing | **Implemented** — direct Qubee QWERTY, Oromo suggestions |
| Fidel learning game + kids mode | **Implemented** |
| Speed typing game | **Implemented** |
| Word games (unscramble, missing letter, proverb) | **Implemented** |
| Daily challenge + local high scores | **Implemented** |
| Offline voice dictation | **Not implemented — blocked** |
| Amharic dictation WER ≤ 15% | **Not met / not measured** |

Phase 2 is therefore **not complete**. Language typing and games are usable; the
voice acceptance criterion is still open.

## What was built

### Languages

- New Tigrinya transliteration engine using the same beam lattice as Amharic,
  with the Tigrinya fourth-order glottal (`a` → ኣ) and a starter Tigrinya
  dictionary (`lexicon-ti.tsv`).
- The Tigrinya `Q` consonant (ቐ) and `kh` series are supported through the
  rule table. In the shared Fidel layout, the `ቀ` key exposes the entire `ቐ`
  row as extra forms in the long-press/swipe picker.
- Afaan Oromo Qubee is a direct QWERTY mode with Oromo word completion and
  next-word hints (`lexicon-om.tsv`). No transliteration is applied.
- Globe cycle: **Amharic → Tigrinya → Fidel layout → Afaan Oromo → English**.
- Personal memory records carry a language tag (`am` or `ti`) so the two
  Fidel languages do not boost each other's candidates. Existing records
  default to Amharic.
- Raw mode is available in both transliterated modes.

### Games

- **Fidel learning:** shows a Latin syllable and four Fidel choices, scores a
  streak, and persists the best streak. Kids mode restricts the pool to common
  consonants and the 1st/4th/6th orders.
- **Speed typing:** 60-second round, Fidel or Latin input accepted, live timer,
  score, WPM and accuracy. High score is the best WPM.
- **Word games:** unscramble, fill the missing Fidel letter, and finish a
  proverb. Typed answers are checked through the same Kotlin engine as the
  keyboard.
- **Daily challenge:** five deterministic Fidel questions seeded from the local
  date. The daily best resets when the date changes.
- High scores and daily dates are stored in a small local SharedPreferences
  file (`fidel_game_scores`). No score leaves the phone.

## Test results

| Check | Result |
| --- | --- |
| Engine tests | **15 passed** (4 new: two Tigrinya, two Oromo) |
| Required Amharic vectors | Still pass |
| Tigrinya test vectors | `kemey aleka` → ከመይ ኣለኻ; `tsebuq iye` → ጽቡቕ እየ; `yekenyeley` → የቐንየለይ; `Qal` → ቃል; `abey aleka` → ኣበይ ኣለኻ; `ade` → ኣደ |
| Oromo lexicon | `gal` → `galatoomi`; `akkam` bigrams → `bulte`/`oolte` |
| Amharic corpus | 515/515 top-3 (100%) |
| Engine benchmark | 0.0734 ms/call over 28,000 warm calls |
| TypeScript | Pass |
| ESLint | 0 errors, 0 warnings |
| Expo Doctor | 20/20 |
| Release build, R8 and lintVital | Pass |

### Device verification

- Installed the Phase 2 armeabi-v7a release on the SM-J610F.
- **Tigrinya:** switched with the globe key and typed `kemey aleka` on the
  keyboard; the test box produced **ከመይ ኣለኻ**.
- **Afaan Oromo:** switched to Qubee, typed `akkam`, and confirmed the candidate
  bar offered the Oromo word.
- **Fidel game:** answered a question correctly; the score and persisted
  “Best 1” updated.
- **Speed game:** opened and rendered timer/score/WPM/accuracy and the target
  word. Its timer was not played to completion on this run.
- The Fidel keyboard was left enabled and selected; Amharic mode was restored
  after the language checks.
- Final v1.1.0 armeabi-v7a APK was installed and launched on the phone; the
  keyboard is enabled and selected.

## APK sizes

| Artifact | ABI | Bytes | Size |
| --- | --- | ---: | ---: |
| `artifacts/fidel-arm64-v8a-release.apk` | arm64-v8a | 12,324,647 | 11.75 MiB / 12.32 MB |
| `artifacts/fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,537,917 | 11.00 MiB / 11.54 MB |

SHA-256:

```text
324ebab55c004c688064e893a131dbf81c47baab9a95098db8229ad937046ec4  fidel-arm64-v8a-release.apk
d694f136f0f62564b1c308a090b20e4478aa3e151c9ecea6f691a61a576bb717  fidel-armeabi-v7a-release.apk
```

Still below 12 MiB per ABI. The extra language dictionaries, games JS and game
score store added well under 100 KB.

## Speech blocker — why there is no microphone button

The voice requirement is specific: offline, downloadable Whisper-class model
fine-tuned for Ethiopian languages, ≤15% Amharic word error rate, with a
runtime and an evaluation set. Building a button around a model that does not
exist would be dishonest and could break the offline/privacy promise. The
blockers are concrete:

1. **No model pack in the repository or ready for redistribution.** Public
   Amharic Whisper/ONNX exports checked during planning were 286 MB–1.2 GB
   before adding a runtime:
   - [OpenVoiceOS whisper-amharic-small-v2 ONNX](https://huggingface.co/OpenVoiceOS-Model-Exports/whisper-amharic-small-v2-onnx)
     (int8 encoder + decoder around 286 MB)
   - [hohe ASR Amharic ONNX](https://huggingface.co/clixahealth/hohe-asr-amharic-onnx)
     (~877 MB int8)
   - [Vosk Amharic-English community model](https://huggingface.co/shuaibam/Amharic-English_Transcriber_Vosk_Model)
     (~800 MB without rescore)
   These exceed the 40–150 MB per-language pack target.
2. **Runtime cost.** ONNX Runtime Mobile or whisper.cpp would add native code
   and size to the core APK unless it is itself delivered as a dynamic pack.
   The core APK is already close to the 12 MiB target.
3. **Hardware.** The available test phone is 32-bit armv7. Whisper-class
   inference on that class of device cannot credibly hit 300 ms word latency.
4. **No labelled audio test set.** A tested ≤15% WER cannot be claimed without
   an Amharic audio set and a scoring run. None is supplied.
5. **No microphone permission was added.** `RECORD_AUDIO` must be requested on
   first mic tap, but there is no mic feature to attach it to yet.

The next Phase 2 step is a product decision: choose a model pack (licence,
language coverage, size, runtime) and supply an Amharic audio evaluation set.
Then the mic button, permission-on-first-tap, pack download/management,
Whisper-class inference, punctuation and personal-memory boosts can be built
against a real target.

## Known gaps

- Voice dictation, speech packs, live transcription, spoken punctuation and
  dictation WER are not implemented.
- Speed, word and daily games were not all played to completion on the phone;
  their UI and checks compiled and the Fidel game/high-score path was verified.
- The game UI has no automated test suite; the transliteration engine does.
- Tigrinya/Oromo vocabularies are starter lexicons, not full frequency models.
- The Tigrinya Fidel layout reuses the shared base layout; ቐ is reachable via
  the `ቀ` picker, not as its own primary key.
- `RECORD_AUDIO` is absent from the manifest by design until voice exists.
