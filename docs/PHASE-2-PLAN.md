# Phase 2 plan

## Scope

1. **Afaan Oromo and Tigrinya typing** in the keyboard.
2. **Typing games**: Fidel learning (with kids mode), speed typing, word puzzles,
   a daily challenge, and local high scores.
3. **Voice dictation**: mic button, offline speech packs, Amharic/Tigrinya Fidel
   or Latin output, punctuation, personal-memory boosts and a ≤15% Amharic WER.

## Dependency decision — voice is blocked

The voice requirement needs a downloadable, redistributable **Whisper-class
Amharic model**, plus a labelled Amharic audio test set and a runtime (ONNX
Runtime Mobile, whisper.cpp, etc.). As of this phase:

- No usable model is present in the repository.
- The publicly available ONNX exports checked during planning are 286 MB–1.2 GB
  before any runtime is added; that exceeds the 40–150 MB speech-pack budget.
- Adding a 20 MB+ ONNX runtime to the core APK would also break the ≤12 MB core
  download target.
- The available test phone is 32-bit armv7; a Whisper-class model on that class
  of hardware would not meet the 300 ms word latency target.
- No labelled Amharic audio evaluation set has been supplied, so a ≤15% WER
  claim cannot be honestly verified.

The rest of Phase 2 is useful without dictation, but it is **not** equivalent
to completing the voice feature. This phase does not ship a microphone button
pretending to be an offline Whisper pack. The talk-back into Phase 2 is:
choose a model pack/licence and a WER test set, then add the runtime.

## Library additions

| Dependency | Purpose | Cost |
| --- | --- | --- |
| none for language engine | Tigrinya/Oromo dictionaries are TSV resources | small, generated |
| none for games | React Native components + existing native score prefs | small |
| native score prefs | local high scores | SharedPreferences only |

No new third-party library is added in this phase.

## Files

```text
native/engine/src/main/resources/lexicon-ti.tsv
native/engine/src/main/resources/lexicon-om.tsv
native/engine/src/test/kotlin/.../TigrinyaTransliteratorTest.kt
native/engine/src/test/kotlin/.../OromoTransliterationTest.kt
native/keyboard/.../GameScoreStore.kt
src/data/games.ts
src/components/games/*.tsx
app/(tabs)/games.tsx
docs/PHASE-2-REPORT.md
```

## Acceptance for this phase slice

- Tigrinya Latin input produces the expected Fidel for required test phrases;
  the globe key reaches Tigrinya and Afaan Oromo.
- Afaan Oromo Qubee is a direct QWERTY layout with word suggestions.
- All four game modes are playable, reuse the engine for checking, and persist
  local high scores.
- Release builds still meet size/privacy budgets.

Voice acceptance remains pending and will be reported separately.
