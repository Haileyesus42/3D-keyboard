# Phase 2 plan (revised)

> Superseded: the client-side provider-key configuration described in this
> document was removed. Cloud voice/OCR now use the managed Fidel backend; see
> [CLOUD-ARCHITECTURE.md](CLOUD-ARCHITECTURE.md) and [PHASE-3-REPORT.md](PHASE-3-REPORT.md).


## Final scope

1. **Tigrinya and Afaan Oromo typing** in the keyboard.
2. **Cloud voice typing** using the user's own OpenAI-compatible transcription
   endpoint and API key.

Removed from scope by product decision:

- The Fidel/speed/word/daily games, their tab, data and high scores.
- Offline, on-device voice models. No WER target is claimed.

## Cloud voice design

- The user configures a base URL, speech model and API key in Settings.
- The key is encrypted through `EncryptedStore` (AES-256-GCM, Android Keystore).
- `RECORD_AUDIO` is requested the first time the microphone is tapped.
- Every recording is prefaced by an in-keyboard confirmation showing the
  provider host; audio is uploaded only after the user chooses **Record**.
- The keyboard records a short AAC/M4A clip, posts it as
  `multipart/form-data` to `<base>/audio/transcriptions`, and inserts the
  returned text.
- Recordings are deleted after transcription. There is no app server, no
  bundled model, no speech pack and no background upload.
- No app-owned API key is embedded. Provider billing and retention terms apply.

## Keyboard changes

- Microphone action in the candidate bar.
- Recording, transcribing and stop/start states.
- No voice in password, email or no-personalised-learning fields.
- Language hint (`am`, `ti`, `om`, `en`) sent with the request when known.

## Acceptance for this phase

- Globe key reaches Amharic, Tigrinya, Fidel, Afaan Oromo and English.
- Cloud voice settings save an endpoint/model/key; the key is not returned to
  JavaScript.
- With a provider configured, the mic asks for permission once and shows the
  per-recording upload confirmation.
- With no key, the mic shows a setup message and does not record.
- Release builds remain within the existing size/privacy constraints, except
  for the intentionally added cloud network and microphone permission.

Live transcription quality cannot be evaluated in the repository because no
provider API key is supplied.
