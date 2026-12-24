# Fidel server (optional)

Fidel is published without a server. This one adds voice typing and sticker
updates to builds that name it with `FIDEL_BACKEND_URL`.

This server is the only place that holds third-party provider credentials. The
Android client never contains an API key, base URL, model name or provider
configuration.

## Endpoints

- `GET /health` → `{ "ok": true }`
- `POST /v1/voice/transcribe` — multipart form with `file` (audio/m4a) and an
  optional `language` code → `{ "text": "..." }`
- `GET /v1/stickers/manifest` → `{ "version": "...", "stickers": [{ "file",
  "nameAm", "nameEn", "group", "keywords", "size", "sha256", "url" }] }`
  with an `ETag`. A request with that tag in `If-None-Match` gets
  `304 Not Modified` while nothing changed.
- `GET /v1/stickers/files/<file>` → the sticker image. Only files listed in the
  catalog are served.

## Stickers

The keyboard keeps its sticker panel in step with `stickers/` (or
`STICKERS_DIR`). Phones check when the keyboard starts (at most once an hour)
and about every 12 hours, only while online, in the background. An unchanged
catalog costs one `304`; otherwise a phone downloads only files it neither has nor
carries in the app, checks each against its SHA-256 and switches to the new set in
one step. The panel shows it the next time it opens.

To publish a sticker, copy a `.webp` or `.png` (at most 1 MiB) into the folder
and add a line to `stickers/catalog.tsv`:

```text
file<TAB>Amharic name<TAB>English name<TAB>group<TAB>search,words,comma,separated
```

The groups are those already in the catalog (`buni`, `people`, `holidays`, ...); a
new name makes a new group at the end. For a picture to arrive in WhatsApp as a
real sticker it must be a 512 x 512 WebP under 100 KB. A file with the name of a
bundled sticker replaces it. Deleting a line removes a sticker that only the
server had; the ones in the app stay. The server notices changes to the catalog
or a listed file on the next request; no restart is needed.

The folder starts as a copy of the stickers in the app, written by
`scripts/stickers/build.py`.

## Server configuration

Copy `.env.example` to `.env` (ignored by git) or configure these in your host:

```text
OPENAI_API_KEY=...              # server only, never ship in the app; without it
                                # voice answers 503, stickers still work
OPENAI_BASE_URL=https://api.openai.com/v1
SPEECH_MODEL=whisper-1
PORT=8787
RATE_LIMIT_PER_MINUTE=30
MAX_AUDIO_BYTES=12582912
STICKERS_DIR=./stickers         # sticker catalog and files
STICKER_RATE_LIMIT_PER_MINUTE=600
MAX_STICKER_BYTES=1048576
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
HTTPS backend URL, it has no mic button, checks for no stickers and asks for no
internet access; everything else works the same.
