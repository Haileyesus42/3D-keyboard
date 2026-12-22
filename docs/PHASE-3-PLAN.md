# Phase 3 plan

## Scope

Phase 3 is a **document scanner with cloud VLM OCR only**.

Removed from scope: translation, Tesseract and offline OCR packs, voice packs,
games, and Somali/Sidama/Wolaytta typing.

## Scanner

- Camera page capture with edge detection, manual corners, perspective
  correction, crop, filters and multi-page documents.
- Local PDF/image export through the Android share sheet.
- No upload while capturing, cropping or exporting.
- `CAMERA` permission requested only when the scanner is first opened.

## Cloud VLM OCR

- Settings: OpenAI-compatible base URL, vision model and user API key.
- Reuse the user-key/Keystore model established for cloud voice.
- Only the cropped page image is uploaded, and only after an explicit
  **Extract text** action with a confirmation showing the provider host.
- Returned text is editable, copyable and searchable. There is no translate
  action.
- No Tesseract, no OCR model pack, no background uploads, no app server.
- OCR requires internet and the provider's billing/privacy terms apply.

## Open implementation work

- Camera/OpenCV native integration and scanner UI.
- Vision model setting and shared cloud credentials.
- OCR prompt/response parsing, error handling and text actions.
- Privacy copy for image upload and provider terms.
