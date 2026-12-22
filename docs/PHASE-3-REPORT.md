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

Device verification on the final local-backend APK (SM-J610F, `adb reverse`
to the local backend with the mock provider):

- Camera capture, system crop, page persistence and the Fidel OCR confirmation
  dialog worked with no cloud-settings screen.
- OCR returned `mock ocr text` and displayed it in the editable text field.
- Voice consent, recording, upload and insertion of `mock transcript` worked.
- Camera and microphone permissions were requested on first use.
- The image-URI bug in the OCR bridge was fixed and verified.

This verifies the complete client -> local backend -> mock provider path. A real
provider was not tested because no server-side provider key was supplied.

## Artifacts

The APKs in `artifacts/` are **local-development builds** wired to
`http://127.0.0.1:8787`. They require the local backend and `adb reverse`.

| Artifact | ABI | Bytes | Size |
| --- | --- | ---: | ---: |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 15,056,813 | 14.36 MiB / 15.06 MB |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 14,270,083 | 13.61 MiB / 14.27 MB |

SHA-256:

```text
48e1a2b0eca1bd28f8a5782479264d241ddcdcd3785bed598b30cdb989b79bf3  fidel-arm64-v8a-release.apk
5e99a39efccd3e859ff33744d6d54ff0e3358ebaa76fe4eff5db9b7cc4019826  fidel-armeabi-v7a-release.apk
```

The APK is larger than the Phase 2 build because the scanner adds camera,
image-manipulation, file-system, print and sharing native modules. The 12 MiB
per-ABI target is no longer met.

## Known gaps

- No automatic document-border detection, auto-capture, perspective correction
  or image filters. The user frames the page in the system camera and can crop
  it manually.
- Cloud OCR/voice through a real provider were not tested in this repository;
  the local backend was tested with a mock provider on the device.
- Page images and OCR text are stored unencrypted in app storage until deleted.
- The app sent no client credential to the backend. Production deployment must
  add HTTPS, rate limiting at the edge and, if needed, a non-secret app
  attestation scheme.
