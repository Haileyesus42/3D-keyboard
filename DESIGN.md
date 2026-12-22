---
name: Fidel
description: Amharic and Tigrinya keyboard, Ethiopian calendar and scanner for Android.
colors:
  page: "#FFFFFF"
  fill: "#F2F3F1"
  ink: "#121513"
  ink-muted: "#5A605C"
  hairline: "#E4E6E3"
  outline: "#C6CBC7"
  fidel-green: "#0B6B3A"
  fidel-green-soft: "#E2F0E7"
  rubric: "#BE3226"
  danger: "#B3261E"
  night-page: "#0D0F0E"
  night-fill: "#1A1D1B"
  night-ink: "#F1F2EF"
  night-ink-muted: "#A3A9A5"
  night-hairline: "#242826"
  night-outline: "#3B403D"
  night-green: "#5EC18C"
  night-rubric: "#F2735F"
  keyboard-ground: "#E9EBE8"
  keyboard-function: "#D3D7D4"
  night-keyboard-ground: "#1A1D1B"
  night-key: "#2E322F"
typography:
  numeral:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "40px"
    fontWeight: 700
    lineHeight: 1.15
  title:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "22px"
    fontWeight: 700
    lineHeight: 1.27
  heading:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "18px"
    fontWeight: 700
    lineHeight: 1.33
  body:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.375
  label:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "14px"
    fontWeight: 600
    lineHeight: 1.43
  secondary:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: 1.43
  caption:
    fontFamily: "Roboto, Noto Sans Ethiopic"
    fontSize: "12px"
    fontWeight: 500
    lineHeight: 1.33
rounded:
  sm: "8px"
  md: "12px"
  pill: "999px"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "24px"
  xl: "32px"
  xxl: "48px"
components:
  button-primary:
    backgroundColor: "{colors.fidel-green}"
    textColor: "{colors.page}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    height: "48px"
    padding: "0 24px"
  button-tonal:
    backgroundColor: "{colors.fill}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    height: "48px"
  button-text:
    textColor: "{colors.fidel-green}"
    typography: "{typography.label}"
    height: "48px"
  row:
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    height: "56px"
  text-field:
    backgroundColor: "{colors.fill}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    height: "52px"
  segmented-selected:
    backgroundColor: "{colors.fidel-green-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
  tab-indicator:
    backgroundColor: "{colors.fidel-green-soft}"
    rounded: "{rounded.pill}"
    width: "56px"
    height: "30px"
  key:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
---

# Design System: Fidel

## Overview

**Creative North Star: "Manuscript ink"**

Fidel is set like a page of a Ge'ez manuscript: black letters on a white page, ruled with fine lines, and one red ink kept for what matters today. The app is a tool people pass through on the way to typing, so it shows state and actions and very little prose.

Rubrication is the house device. Scribes wrote feast days and the opening word in red. Fidel uses red the same way and nowhere else: today's numeral, feast days, the next setup step and the active keyboard mode. Fidel green is the action colour, on primary buttons, switches and the selected tab.

Rejected looks: warm cream paper with a serif display face (the earlier, generic look, and the serif cannot render Fidel), cards around every block, uppercase eyebrow labels, emoji used as icons.

**Key Characteristics:**
- White page by day, ink-black page by night.
- One sans family pairing (Roboto with Noto Sans Ethiopic) for every level.
- Hairline-ruled rows instead of cards.
- Red marks only today, feasts, the next step and the active mode.
- Dates in Ge'ez numerals where the date is the subject.

## Colors

A neutral page and ink, one green for actions and one rubric red for marks.

### Primary
- **Fidel green** (#0B6B3A; night #5EC18C): primary buttons, switches on, text actions, the selected tab and segment tint (#E2F0E7).

### Secondary
- **Rubric red** (#BE3226; night #F2735F): today's numeral, feast days in the calendar, the current setup step ring, and the mode label on the space bar.

### Neutral
- **Page** (#FFFFFF; night #0D0F0E): every screen ground.
- **Fill** (#F2F3F1; night #1A1D1B): text fields, tonal buttons, the inline edit panel.
- **Ink** (#121513; night #F1F2EF) and **muted ink** (#5A605C; night #A3A9A5): text and secondary text.
- **Hairline** (#E4E6E3) and **outline** (#C6CBC7): row rules and control borders.
- **Keyboard ground** (#E9EBE8) with white keys and #D3D7D4 function keys; at night #1A1D1B with #2E322F keys.

### Named Rules
**The One Red Rule.** Red marks a single kind of thing: what is special about now. If a red element is not today, a feast, the next step or the active mode, it is wrong.

**The Green Acts Rule.** Green appears only on things that act. Never use it for decoration or for headings.

## Typography

**Body and display font:** Roboto, falling back to Noto Sans Ethiopic for Fidel. Weight carries hierarchy; there is no second family.

### Hierarchy
- **Numeral** (700, 40/46): the red Ge'ez day mark on Home.
- **Title** (700, 22/28): the one heading per screen.
- **Heading** (700, 18/24): a day or a section of the privacy page.
- **Body** (400, 16/22): rows, fields, prose (prose uses 16/25).
- **Label** (600, 14/20): section labels in sentence case, buttons.
- **Secondary** (400, 14/20): row subtitles and hints.
- **Caption** (500, 12/16): Latin-only small print. Ethiopic text never goes below 14sp.

## Layout

Single column, 16px side margins, at most 640px wide. Sections are separated by 24px and a hairline. Rows are at least 56px tall and touch targets at least 48dp. The calendar grid uses seven 44px day marks.

## Elevation & Depth

Flat. No shadows anywhere. Depth comes only from the fill tone behind fields and the inline edit panel.

## Shapes

Controls use 12px corners, keys 8px, the tab indicator and the key-height stepper a full pill. Day marks in the calendar are 12px rounded squares: today has an ink ring and the selected day is filled with ink.

## Components

- **Buttons.** Primary is filled green and used once per screen. Tonal is fill-coloured for secondary actions. Text buttons are green label text. Danger buttons are red text. All are 48px tall.
- **Rows.** Optional 24px icon, title, subtitle, then a trailing value, chevron or control, separated by hairlines.
- **Text fields.** Filled, no outline at rest, with a 2px green border on focus and the label above.
- **Segmented control.** Outlined; the selected segment has the green tint and a check icon.
- **Navigation.** Material 3 bottom bar: the selected tab is shown by a 56×30 tinted pill behind the filled icon.
- **Setup steps.** A numbered circle per step: rubric ring on the current step, green check when done, and one primary button for the next step.
- **Keyboard.** White keys on a grey ground, vector icons for shift, backspace, globe, enter, mic and emoji, the first suggestion in medium weight, a hairline before the abc/ፊደል pill, and the active mode in rubric on the space bar.

- **Keyboard tools.** While no word is being typed, the suggestion bar starts with a calendar and a scan button and a hairline after them. They hide once typing starts so suggestions keep the full width. The calendar opens a month panel in place of the keys: today has a ring, feasts are in rubric and the selected day is filled with ink. Date forms appear as chips below the grid, and tapping one types it. Scan opens the app's Scan screen with the camera.

- **Fidel order bar.** Tapping a consonant types the first order and lays all of its orders across the suggestion bar, always in the same spots: ä u i a e ə o, then wa. Each cell shows the vowel in small Latin type under the letter. Its shade deepens 3% toward the ink from ä to o (wa stays plain), with a hairline border, and the order already typed has a 2px ink ring. With key sound on, each order plays its own note, rising through C major from C5 (ä) to B5 (o).

### Keyboard looks
The keyboard has three looks, chosen under Settings › Keyboard look. They apply to the keyboard only; the app keeps Manuscript ink.
- **Raised** (default): 3D keys in stone grey, dimmer than Plain so long sessions are easier on the eyes. By day: #DCDFDB keys with a #9AA29C side on a #C7CCC7 ground, and #B3BAB4 function keys; the rubric deepens to #A82A1F to keep its contrast. At night it uses the dark colours. A coarse, faint grain (1dp specks, at most 16/255 by day and 13/255 at night) covers the ground and every key face for a matte, tactile finish. Each key has a soft shadow, a 4dp darker side, a face lit from above and a faint light rim. Pressed, the face and its label drop onto the side. The rim is fainter at night.
- **Plain**: the flat keys described above, with no texture.
- **Genna**: a seasonal look for Ethiopian Christmas, the same in day and night. Cream keys (#FBF1E2 with a #D4B48C side) and red function keys (#B4231C with a #6E0F0B side and cream labels) sit on a woven linen ground (#F3E6D3). A tibeb band runs between the suggestions and the keys, and a gold eight-pointed star sits before the mode name on the space bar. All of the art is original and drawn in code. A plush, fabric finish would need painted image assets.

**The Seasonal Exception Rule.** Genna is the one place red appears on keys that are not the active mode. It stays inside the Genna look and never reaches the app screens.

## Do's and Don'ts

### Do:
- **Do** group settings and lists as hairline-ruled rows on the page.
- **Do** write dates in Ge'ez numerals where the date is the subject.
- **Do** keep one primary green button per screen.

### Don't:
- **Don't** wrap sections in cards or put a card inside a card.
- **Don't** use uppercase eyebrow labels or decorative side stripes.
- **Don't** use emoji as icons; use Material Design Icons.
- **Don't** set Ethiopic text below 14sp or use a serif face for it.
