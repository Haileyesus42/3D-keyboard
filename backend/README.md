# Fidel cloud backend

This server is the only place that holds third-party provider credentials. The
Android client never contains an API key, base URL, model name or provider
configuration.

## Endpoints

- `GET /health` → `{ "ok": true }`
- `POST /v1/voice/transcribe` — multipart form with `file` (audio/m4a) and an
  optional `language` code → `{ "text": "..." }`
- `POST /v1/ocr` — JSON `{ "imageBase64": "...", "mimeType": "image/jpeg" }` →
  `{ "text": "..." }`

## Server configuration

Copy `.env.example` to `.env` (ignored by git) or configure these in your host:

```text
OPENAI_API_KEY=...              # server only, never ship in the app
OPENAI_BASE_URL=https://api.openai.com/v1
SPEECH_MODEL=whisper-1
VISION_MODEL=gpt-4o-mini
PORT=8787
RATE_LIMIT_PER_MINUTE=30
MAX_AUDIO_BYTES=12582912
MAX_IMAGE_BYTES=8388608
```

The server uses Node 22's built-in `fetch`, `FormData`, `Request` and HTTP
server, so there are no npm dependencies to install. Run it with:

```bash
node server.mjs
```

For production, terminate TLS at a reverse proxy, keep the environment file
secret, and add server-side rate limiting/WAF rules as appropriate. The client
does not send a credential; this is why the endpoint is rate limited by IP and
the server should stay behind a protected edge.

## Local development

```bash
cd backend
cp .env.example .env     # fill OPENAI_API_KEY on your machine
cd ..
./scripts/run-local-backend.sh
adb reverse tcp:8787 tcp:8787
```

Build the app against that loopback endpoint:

```bash
cd android
FIDEL_BACKEND_URL=http://127.0.0.1:8787 \
  ./gradlew :app:assembleRelease -PreactNativeArchitectures=armeabi-v7a
```

The app allows cleartext **only** for `localhost`, `127.0.0.1` and `10.0.2.2`
through `network_security_config.xml`. Real remote backends must be HTTPS.

## App configuration

The app is built with a compile-time backend base URL:

```bash
cd android
FIDEL_BACKEND_URL=https://api.your-domain.example \
  ./gradlew :app:assembleRelease -PreactNativeArchitectures=armeabi-v7a
```

or add `FIDEL_BACKEND_URL=https://...` to `~/.gradle/gradle.properties` / a
Gradle property. There is no in-app configuration screen. If the build has no
HTTPS backend URL, cloud voice and OCR are unavailable; local typing, calendar,
memory, emoji and PDF capture still work.
