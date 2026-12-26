# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

People in Ethiopia and Eritrea who speak Amharic or Tigrinya and type every day on budget Android phones (the reference device is a 2018 Samsung SM-J610F running Android 10). They type phonetically with Latin letters and want Ge'ez script to appear, mostly in chat apps such as Telegram, WhatsApp and Facebook. The app itself is opened rarely: to set the keyboard up, to change a setting, to check the Ethiopian calendar, or to scan a paper document. (Confirmed with the owner, Dec 2026.)

## Product Purpose

Fidel is a free, ad-free Android keyboard that turns Latin letters into Ge'ez script as you type, with a companion app for setup, settings, personal memory and an Ethiopian calendar. Success means a person can set the keyboard up in under a minute and then forget the app exists while typing in Ge'ez everywhere.

## Positioning

Phonetic Latin-to-Fidel typing that learns the user's own spellings on device (encrypted), with Amharic, Tigrinya, a direct Fidel layout, Afaan Oromo and English in one keyboard, and no ads, accounts or tracking.

## Operating Context

- The keyboard (a native Kotlin `InputMethodService`) is the product people use all day; the app is a short-visit utility.
- Typical use is one-handed, outdoors or in bright rooms as often as at night, on small 5.5–6 inch screens with modest pixel density.
- Many users switch the phone's system language to Amharic; every screen must read well in Amharic and English.
- Network is unreliable and metered. Everything works on the phone: published builds have no server and no internet permission.

## Capabilities and Constraints

- App tabs: Home (keyboard status, try-it field), Calendar (Ethiopian calendar, holidays and fasts, personal events and reminders, date converter), Settings. Secondary screens: Personal memory, Onboarding, Privacy.
- Keyboard modes: Amharic and Tigrinya transliteration, Fidel keys (every letter on its own key, its forms in the top row, words offered from the letters alone), Afaan Oromo, English, symbols with Ge'ez numerals, emoji and stickers with search. Voice typing only in builds with a server.
- Stack: Expo / React Native (app shell, Android only) and native Kotlin views (keyboard). No new runtime dependencies without need.
- Terminology: "Fidel" is the product name and the script name; "Ge'ez" is used for numerals.

## Brand Commitments

- Name: Fidel (ፊደል). Launcher icon background `#0B6B3A` (deep green) with a Fidel glyph; the green is an existing asset.
- Voice: plain, short, bilingual (Amharic and English). No marketing copy, no phase labels, no fake statistics.

## Evidence on Hand

- Real lexicons and phrase data in `native/engine/src/main/resources/` and `assets/dictionaries/`.
- 244 original stickers, drawn by `scripts/stickers/`.
- No testimonials, user counts or ratings exist; do not invent them.

## Product Principles

1. The keyboard is the product; the app gets people there fast and then gets out of the way.
2. Show state, not instructions: tell people what is ready and what to do next, in one line.
3. Local first and private by default; anything that leaves the phone is asked for every time.
4. Amharic is a first-class interface language, never an afterthought translation.

## Accessibility & Inclusion

- 48 dp minimum touch targets; text must survive Android font scale 1.3.
- Ethiopic glyphs need more size than Latin at the same point size to stay legible; never set Fidel below 14 sp.
- Readable in bright daylight on low-contrast budget screens (WCAG AA contrast as the floor).
