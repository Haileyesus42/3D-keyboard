# Phase 3 report

Date: 2026-12-22 · App version: **1.3.0 (versionCode 4)** · Device: Samsung
SM-J610F (Android 10, armv7) · Build: Expo SDK 58.1.4, React Native 0.88.2,
compileSdk 37, minSdk 26.

## Status

| Item | Status |
| --- | --- |
| Camera page capture | Implemented |
| Manual crop via system crop UI | Implemented |
| Multi-page storage | Implemented |
| Cloud VLM OCR through Fidel backend | Implemented |
| Per-page upload confirmation | Implemented |
| Editable/searchable/copyable OCR text | Implemented |
| Local PDF export/share | Implemented |
| Automatic edge detection / auto-capture | Not implemented |
| Automatic perspective correction | Not implemented |
| Page filters (grayscale/B&W) | Not implemented |
| Translation | Removed from scope |
| Tesseract / offline OCR packs | Removed from scope |

## Cloud architecture

The earlier client-side-key design was removed after the security review. The
app now contains **no provider API key, provider base URL, model name or cloud
settings screen**. Voice and OCR both use the Fidel backend in `backend/`
through the build-time `FIDEL_BACKEND_URL`.

- Voice: `POST /v1/voice/transcribe`
- OCR: `POST /v1/ocr`
- Server credentials: environment variables only
- Server-side provider calls with IP rate limiting
- App-to-backend credential: none (no secret embedded in the app); the server
  must be deployed behind HTTPS and protected at the edge

Legacy keys and endpoint preferences from earlier builds are removed by
`LegacyCloudCleanup` on app/IME start.

## Scanner

- System camera capture with the system crop screen.
- Page resized to at most 1600 px, compressed to JPEG and copied to app storage.
- Pages and OCR text persist in `scans/index.json`.
- OCR uploads only after an explicit confirmation.
- Text is editable, searchable and copyable. PDF is built locally.

Not implemented from the original scanner target: live edge detection,
auto-capture, perspective correction and filters.

## Verification

| Check | Result |
| --- | --- |
| Engine tests | 15 passed |
| TypeScript | Pass |
| ESLint | 0 errors, 0 warnings |
| Expo Doctor | 20/20 |
| Kotlin bridge + keyboard compile | Pass |
| Backend `/health`, `/v1/voice/transcribe`, `/v1/ocr` against mock provider | Pass |
| Release build, R8 and lintVital | Pass |

Device verification of the scanner on the pre-refactor build covered camera
capture, crop, page persistence, PDF share, OCR confirmation and the error path
when the image path was wrong. The image-URI bug was fixed and the backend
mock returned text. The final local-backend APK could not be installed for this
report because the test phone was not connected to ADB at build time.

## Artifacts

The APKs in `artifacts/` are **local-development builds** wired to
`http://127.0.0.1:8787`. They require the local backend and `adb reverse`.

| Artifact | ABI | Bytes | Size |
| --- | --- | ---: | ---: |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 14,152,114 | 13.50 MiB / 14.15 MB |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 13,170,194 | 12.56 MiB / 13.17 MB |

SHA-256:

```text
5005c9030b563afdfda7da6ffb2874d313ca46e2f733d1329e0733a0b2806a10  fidel-arm64-v8a-release.apk
d9430e09ebcd1913c590017e2cdc8277156fde0ea535151168b2417b65051e7a  fidel-armeabi-v7a-release.apk
```

The APK is larger than the Phase 2 build because the scanner adds camera,
image-manipulation, file-system, print and sharing native modules. The 12 MiB
per-ABI target is no longer met.

## Known gaps

- No automatic document-border detection, auto-capture, perspective correction
  or image filters. The user frames the page in the system camera and can crop
  it manually.
- Cloud OCR through a real provider was not tested in this repository; the
  backend proxy was tested with a mock provider and the device UI paths were
  tested on the pre-refactor build.
- Page images and OCR text are stored unencrypted in app storage until deleted.
- The app sent no client credential to the backend. Production deployment must
  add HTTPS, rate limiting at the edge and, if needed, a non-secret app
  attestation scheme.
