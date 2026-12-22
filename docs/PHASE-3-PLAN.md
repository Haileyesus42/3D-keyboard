# Phase 3 plan (revised)

> Superseded: the client-side provider-key configuration described in this
> document was removed. Cloud voice/OCR now use the managed Fidel backend; see
> [CLOUD-ARCHITECTURE.md](CLOUD-ARCHITECTURE.md) and [PHASE-3-REPORT.md](PHASE-3-REPORT.md).


## Final scope

Phase 3 is a **document capture + cloud VLM OCR scanner** using the user's own
OpenAI-compatible provider and API key.

Removed from scope: translation, Tesseract and offline OCR packs, the extra
languages, games and offline speech.

## Implemented approach

- The system camera captures one page at a time. The system crop screen lets
  the user trim the photo before it is added.
- Pages are resized to at most 1600 px wide, compressed to JPEG and stored in
  app storage. The page list, order and OCR text are persistent.
- **Cloud OCR** reuses the cloud base URL and API key created for cloud voice.
  A separate vision model setting is stored.
- OCR sends the page only after an explicit Extract text action and a
  confirmation naming the provider host.
- Returned text is editable, searchable and copyable.
- Multi-page PDF export is built locally and shared through the system share
  sheet.
- Camera permission is requested only when the first page is captured.

## Deliberate gaps versus the original scanner target

- No live edge detection or auto-capture.
- No automatic perspective correction.
- No page filters (grayscale/black-and-white etc.).
- The page guide is the system crop UI, not a real-time document frame.

These are recorded in the Phase 3 report rather than claimed as working.
