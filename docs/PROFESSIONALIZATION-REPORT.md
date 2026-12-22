# Fidel professionalization report

This pass refined the existing React Native application and the native Android
keyboard palette. It did not add cloud providers, languages, games or
translation. The managed backend architecture, offline typing, encrypted memory,
scanner, calendar, reminders and accessibility behavior were preserved.

## 1. Overall improvements

- Established warm-paper/light and deep-green/dark design tokens with semantic
  surfaces, text, border, accent, inactive tab, warning, danger, focus and
  switch tokens.
- Moved from card-heavy "AI dashboard" screens to editorial pages with serif
  display titles, clear sections, fewer nested surfaces and one primary action
  per task.
- Replaced emoji glyphs and text arrows in app chrome with Ionicons and
  semantic icon buttons.
- Removed roadmap labels, phase-language, developer build instructions, fake
  claims and stale provider-configuration copy.
- Added a documented design system and refreshed the README screenshots.
- Compacted the Home header and copy, and made suggestion chips borderless and
  smaller in both the app preview and the native keyboard.
- Reduced page titles to 24 pt (22 pt compact), section headings to 15 pt, page
  gutters/card padding to 16 pt and card spacing to 12 pt.
- Removed promotional meta labels, page subtitles, helper notes, the Home setup
  guide, and the Settings About card; collapsed the event form and date
  converter on Calendar.
- Removed visible "art placeholder" labels from the sticker pack and documented
  the illustrations as original project artwork.

## 2. Screens redesigned

| Screen | Main changes |
| --- | --- |
| Home | Single compact title, status card, borderless candidate preview and privacy link; no promotional meta row or setup-guide card |
| Onboarding | Single compact setup surface, no tagline or tip, live status and finish/skip actions |
| Ethiopian calendar | Compact grid and 15 pt card headings, Today icon in month bar, conditional holiday section, collapsed event form and date converter; English month/weekday and date labels retained |
| Document scanner | No page subtitle or capture note, one-line upload confirmation, compact empty state |
| Settings | No subtitle, no About card or helper notes, tighter cards, version moved into Data card |
| Privacy | Editorial document with per-page Amharic/English switch and no card wrappers |
| Personal memory | Form and one list surface, language pills, list heading, icon actions |
| Native keyboard | Light/dark palettes aligned with the app tokens; 16 sp borderless candidate chips with press-only tint |

## 3. Generic patterns removed

- Phase eyebrow labels and roadmap/pill strips.
- Decorative emoji as UI icons.
- Repeated per-item cards in memory.
- Card wrappers around the privacy document.
- Redundant status checkmark in the Home status card.
- Developer copy such as `expo run:android`, "Kotlin engine" and "provider you
  configure".
- Duplicate Gregorian-short branches and duplicate selected-month naming.
- Placeholder sticker labels and conflicting placeholder documentation.
- Promotional Home labels such as "Works offline", "No ads" and "No tracking".
- Page subtitles on Settings, Scanner and Memory.
- Settings About/help copy and the Privacy developer note.
- Redundant Home setup-guide card, Calendar "Selected day" label, empty holiday
  message and converter hint.

## 4. Components created or improved

- `theme.ts`: spacing, radii, display typography and extended semantic palette.
- `ui.tsx`: `Screen`, `PageHeader`, `Card`, `SectionTitle`, `BodyText`,
  `Button`, `IconButton`, `Segmented`, `ToggleRow`, `LabeledInput`, `Pill`,
  `Divider`, `CandidateChip` and `EmptyState`.
- `Button` now supports icons, loading, explicit accessibility labels, a
  neutral disabled state and 48 px minimum height.
- `CandidateChip` is borderless, uses a soft pressed tint and 16 sp text.
- `LabeledInput` now has label/focus treatment; `ToggleRow` announces controls;
  `IconButton` is a 44 px action.
- Tab navigation uses one consistent Ionicons family and active/outline pairs.

## 5. Content improved

- Removed all user-facing phase/roadmap language.
- Removed the Home demo explanation and candidate-preview hint; the preview is
  quiet until the user types.
- Corrected the false "no internet needed" onboarding claim.
- Replaced "built for cheap phones" with "fast on everyday phones".
- Replaced the internal "Kotlin engine" demo explanation.
- Fixed the privacy intro that referred to a provider the user configures.
- Updated the policy date and app version copy.
- Added English transliterations for Ethiopian calendar month/weekday and
  selected-date display.
- Removed Home tagline, meta rows, setup-guide card and privacy summary while
  keeping the privacy link.
- Removed onboarding tagline and tip information.
- Removed all calendar helper copy, leaving the date controls and forms.
- Added saved-word list heading and clearer memory empty state.

## 6. Code quality

- Removed unused imports, styles and Phase/eyebrow strings.
- Removed duplicated calendar short-date logic and selected-month state.
- Replaced runtime emoji icons with a consistent vector icon dependency.
- Kept the managed backend contract unchanged: no provider keys in the client.
- Added `@expo/vector-icons` and `expo-font` to match Expo SDK 58.
- Reworked the sticker generator to emit original illustrations without
  placeholder labels and synchronised its credits.

## 7. Performance

- Cards and nested wrappers were reduced, especially on Home, Privacy and
  Memory.
- Calendar month data and week rows remain memoized.
- The calendar only renders the selected month's days and events.
- Disabled buttons no longer paint saturated brand/danger surfaces.
- No JS or native animation loops were added.
- The release APK is larger because of the vector icon font (see artifact
  table). No separate startup benchmark was run in this pass.

## 8. Security

- No provider API keys or credentials were added to the client.
- Legacy client secrets are still purged by `LegacyCloudCleanup`.
- Provider keys remain server-side only in the managed backend.
- Cleartext remains limited to local development addresses.
- `npm audit --omit=dev` reports 37 transitive advisories (25 moderate, 12 high,
  no critical) in the Expo/Expo CLI dependency tree. They were not auto-fixed
  because the available upgrades would move packages outside the pinned Expo SDK
  58 set; this remains a dependency-maintenance item.

## 9. Accessibility

- 44 px icon actions, 48 px primary buttons, 44 px switch/row actions and day
  cells that are at least 44 px high.
- Buttons expose disabled state and optional explicit labels for symbols such as
  `−`/`+`.
- Inputs have labels and focus outlines; toggles expose control role and state.
- Calendar cells announce weekday/day and selected state.
- Text and secondary text use semantic light/dark colors; inactive tab color now
  matches the muted token.
- No text is hardcoded outside the theme for contrast.

## 10. Tests executed

| Check | Result |
| --- | --- |
| `npx tsc --noEmit` | Pass |
| `npx expo lint` | Pass, no warnings |
| `npx expo-doctor` | 20/20 checks pass |
| `./gradlew :fidel-engine:test` | Pass, 15 test methods |
| Release build, `armeabi-v7a` | Success, 14,260,539 bytes |
| Release build, `arm64-v8a` | Success, 15,047,269 bytes |
| Install and launch on SM-J610F (Android 10) | Pass |
| Light/dark visual review | Home, Calendar, Settings, keyboard, emoji and sticker panels reviewed; other screens reviewed in light |
| Home status/setup conditional | Verified selected and unselected states |
| Voice through local mock backend | Inserted `mock transcript` |
| OCR through local mock backend | Returned `mock ocr text` |
| Crash log review | No `et.fidel.app` fatal exception |

## 11. Remaining problems

- The scanner still does not do automatic edge detection, perspective
  correction or filters; that was already outside scope.
- Real third-party provider credentials were not used; verification used the
  local mock provider.
- No tablet, landscape or Android 11+ device regression run was performed.
- There are no automated React Native UI tests; visual verification is manual.
- Settings still needs a short scroll for the remaining six toggles and data
  actions; further reduction would require a different settings navigation
  pattern.
- The release APK size is above the original 12 MiB target because the scanner,
  vector icon font and Expo modules are bundled.
- The Expo dependency tree has the audit advisories noted above.
- The sticker illustrations are original but minimal; they are no longer
  placeholders, but they are not commissioned/AI artwork.

## 12. Functionality cannot be verified here

- Correctness of a real speech-to-text or VLM provider's transcript/OCR output.
- Behavior on devices other than the SM-J610F and Android 10.
- Full automated accessibility-reader traversal.
- Full production HTTPS backend deployment and certificate setup.
- Scanner edge detection/perspective, which is not implemented.

## Files significantly modified

- `src/lib/theme.ts`
- `src/components/ui.tsx`
- `src/components/KeyboardDemo.tsx`
- `app/(tabs)/_layout.tsx`
- `app/(tabs)/index.tsx`
- `app/(tabs)/calendar.tsx`
- `app/(tabs)/scan.tsx`
- `app/(tabs)/settings.tsx`
- `app/onboarding.tsx`
- `app/privacy.tsx`
- `app/memory.tsx`
- `src/i18n/strings.ts`
- `native/keyboard/src/main/kotlin/et/fidel/keyboard/KeyboardPalette.kt`
- `scripts/generate-stickers.py`
- `native/keyboard/src/main/assets/stickers/*` and `assets/stickers/*`
- `README.md`, `docs/DESIGN-SYSTEM.md`, screenshot set and artifact metadata
