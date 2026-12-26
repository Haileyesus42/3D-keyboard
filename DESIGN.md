---
name: Fidel
description: Amharic and Tigrinya keyboard and Ethiopian calendar for Android.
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
- **Keyboard.** Keys are 52, 56 or 60dp tall depending on the screen (about 7% of its height), adjustable from 40 to 72dp in Settings, and their letters grow with them. White keys on a grey ground, vector icons for shift, backspace, globe, enter, mic and emoji, the first suggestion in medium weight, the letters as typed as the last, muted suggestion, and the active mode in rubric on the space bar. The globe goes back to the language used before, and on through the others when pressed again right away; holding it lists all of them in the bar. The keyboard opens in the language used last.

- **Keyboard tools.** The suggestion bar starts with a clipboard and a calendar button and a hairline after them. They hide once typing starts and come back after a pause of 1.5 seconds, so suggestions keep the full width and never shift between words. Text copied in the last two minutes sits beside them as an outlined chip with the clipboard icon; one tap pastes it. Text an app marks as sensitive shows as dots. The calendar opens a month panel in place of the keys: today has a ring, feasts are in rubric and the selected day is filled with ink. Date forms appear as chips below the grid, and tapping one types it. Scan opens the app's Scan screen with the camera.

- **Clipboard panel.** Opens in place of the bar and the keys, at their height. The header has the title, then select all, copy, cut and back to keys as 48dp icons. Below it, hairline-ruled rows of at least 52dp: up to two lines of the copied text, a pin (outlined in muted ink, filled in green once pinned) and a delete icon. Pinned rows come first. While history is off, the panel still offers what is on the phone's clipboard, one sentence on what turning it on does, and the one green button.

- **Emoji offered for a word.** One emoji at the end of the suggestion bar, before the hairline, in a fixed 44dp place, so the words never move. It replaces a word still being typed and follows a finished one.
- **Emoji and sticker panel.** In place of the bar and the keys, at their height. A 44dp strip on top jumps between groups: MDI icons for emoji, a sticker of each group for stickers, the open one marked with a 3dp underline in green. Below it, one continuous list with 14sp muted titles: emoji at 27sp in 48dp cells, stickers four to a row. The bar at the bottom has back to keys, search, the switch between emoji and stickers, and delete, which repeats while held. Holding a hand or a person (a small corner mark says it has more) lays its skin tones across the strip, like the orders of a Fidel letter, with a 2px ink ring on the one in use.
- **Emoji search.** The keys stay. A 44dp search box and a 56dp row of results take the bar's place; the caret is green. Enter types the first emoji.
- **Stickers.** One family: a #3B1A10 ink outline, light from the upper left, a white die-cut border and a soft shadow. Colours come from tibeb and food, not from the app's tokens. Lettering is Noto Sans Ethiopic Black or Nunito Black with an ink outline and a coloured rim. Characters: Buni the jebena and Anbessa the lion cub; people have Ethiopian and Eritrean skin tones, hair and clothes.
- **Fidel keys.** The alphabet in the order children learn it (ሀ ለ ሐ መ), eleven keys to a row, five rows at the height of the symbols page, so the keyboard is no taller than with Latin letters on the reference phone. ኀ and ፐ, the least used, sit beside the space bar; comma and full stop stay where the Latin keys have them. The top row has the digits between words. When a letter is tapped, it is typed at once and the row turns into its forms, eight wide keys always in the same places: the seven vowels, then wa. Their shade deepens 3% toward the ink from the first to the seventh (wa stays plain), and the form now in the text has a 2px ink ring, so a slip is put right with one tap. The row always belongs to the letter before the cursor, also after backspace. A small letter in a key's corner (ቐ on ቀ) is what holding it types. With key sound on, each form plays its own note, rising through C major from C5 (ሰ) to B5 (ሶ).

### Keyboard looks
The keyboard has three looks, chosen under Settings › Keyboard look. They apply to the keyboard only; the app keeps Manuscript ink.
- **Raised** (default): 3D keys in stone grey, dimmer than Plain so long sessions are easier on the eyes. By day: #DCDFDB keys with a #9AA29C side on a #C7CCC7 ground, and #B3BAB4 function keys; the rubric deepens to #A82A1F to keep its contrast. At night it uses the dark colours. A coarse, faint grain (1dp specks, at most 16/255 by day and 13/255 at night) covers the ground and every key face for a matte, tactile finish. Each key has a soft shadow, a 4dp darker side, a face lit from above and a faint light rim. Pressed, the face and its label drop onto the side. The rim is fainter at night.
- **Plain**: the flat keys described above, with no texture.
- **Genna**: a seasonal look for Ethiopian Christmas, the same in day and night: a room lit by candles, dark and warm so that nothing glares. Cocoa keys (#4C382D with a #1A110D side and cream #F3E3CB letters) and wine-red function keys (#782B23 with a #35100C side) sit on a woven brown ground (#2C1E18). A tibeb band in muted green, red and gold runs between the suggestions and the keys, and a gold eight-pointed star sits before the mode name, itself in gold (#EBC06D), on the space bar. All of the art is original and drawn in code. A plush, fabric finish would need painted image assets.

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
