# Cloud architecture refactor

> **December 2026:** Fidel is published without a server. A build that names none
> has no mic button, checks for no stickers, and asks for no internet permission
> (`plugins/with-keyboard.js`). The scanner and its OCR route were removed. What
> follows applies to builds made with `FIDEL_BACKEND_URL`.

## Audit before the refactor

Two features required user-provided cloud configuration:

1. **Keyboard cloud voice** — Settings → Cloud voice exposed base URL, speech
   model, vision model and API key. The key was stored in `EncryptedStore` and
   the IME called a provider directly.
2. **Scanner cloud OCR** — used the same Settings card and directly called the
   configured vision endpoint.

No other feature used external provider credentials. Transliteration, calendar,
holidays, reminders, personal memory, emoji, stickers, PDF capture and local
scanner pages remain on-device.

## Centralized flow

```text
Android app                         Fidel backend                  Provider
-----------                         -------------                  --------
mic recording ──POST /v1/voice/transcribe──▶ server-side key ──▶ speech API
                         ◀── { text } ──────────────
sticker check ──GET /v1/stickers/manifest──▶ stickers/catalog.tsv
              ──GET /v1/stickers/files/…───▶ stickers/*.webp
```

Sticker checks run as JobScheduler jobs that
need a network connection: when the keyboard or app starts (at most hourly)
and every 12 hours. They send no identifier; an unchanged catalog costs one
`304 Not Modified`.

The backend is in [`backend/`](../backend). It holds provider credentials in
environment variables and returns only `{ "text": ... }` to the client. The app
contains no provider API key, base URL, model name or configuration screen.

## Client changes

- Removed `CloudVoiceSettings` and the entire Settings cloud card.
- Removed `CloudSettings`, encrypted provider-key storage and all JS/native
  settings APIs (`getCloudVoiceSettings`, `saveCloudVoiceSettings`,
  `saveCloudVisionModel`, `clearCloudVoiceApiKey`).
- Added a single build-time `FIDEL_BACKEND_URL` configuration in
  `native/keyboard/build.gradle.kts` and `CloudBackend.kt`.
- Voice now posts to `/v1/voice/transcribe`; OCR posts to `/v1/ocr`.
- Every voice/OCR upload still requires the user's explicit per-use
  confirmation, but the dialog says "Fidel voice service" / "Fidel OCR service"
  and never names or configures a third-party provider.
- Added `LegacyCloudCleanup`, called when the app module and IME start, to remove
  keys and endpoint/model preferences left by earlier builds.

## Security properties

- No provider API key, client secret or provider credential is in the app.
- Provider keys exist only in the backend environment.
- The client has no endpoint/model/key configuration UI.
- The backend accepts only the two narrow JSON/multipart routes and rate-limits
  requests by IP.
- The backend is expected to run behind HTTPS/reverse-proxy protection. Because
  the app currently sends no per-install credential, server-side rate limiting
  and edge WAF rules are important. A future server-issued anonymous session can
  be added without exposing provider keys.

## Build

Set the build-time backend URL:

```bash
FIDEL_BACKEND_URL=https://api.your-domain.example \
  ./gradlew :app:assembleRelease -PreactNativeArchitectures=armeabi-v7a
```

The default build value is a placeholder. There is no user-facing setting.
For local development, use `http://127.0.0.1:8787` with `adb reverse tcp:8787
tcp:8787`; cleartext is restricted to loopback/emulator hosts by the network
security config. Remote backends must be HTTPS.
