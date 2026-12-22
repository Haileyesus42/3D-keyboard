# Design audit (December 2026)

Audit of the app as shipped in 1.3.0, from rendered screens at 360×740 in light
and dark themes. Each finding names the screen and what was done about it in
the redesign.

## Across every screen

| Problem | Evidence | Fix |
| --- | --- | --- |
| Generic AI look | Warm cream ground, serif display headline and deep-green pills: the most common generated-app look. | Replaced with the Manuscript ink direction (white or ink-black page, black type, one rubric red). |
| Serif titles can't render Fidel | `serif` has no Ethiopic glyphs, so Amharic titles fall back to a different face and weight than English ones. | One family per script: Roboto with Noto Sans Ethiopic, the Android system fonts. |
| Card for everything | Every block is a bordered, rounded card; cards hold buttons that also have borders. | Hairline-ruled grouped rows; borders only on inputs. |
| Uppercase tracked labels | `LATIN SPELLING`, `SEARCH EXTRACTED TEXT`, `PERSONAL EVENTS` shout and read as decoration. | Sentence-case section labels in a single style. |
| Three button looks per screen | Filled green, outlined grey and green text buttons sit side by side with equal weight. | One primary per screen; secondary actions are text buttons or rows. |
| Odd type sizes | 10, 10.5, 11.5, 12.5, 14.5, 15.5 sp all used. | A fixed scale: 12, 14, 16, 18, 22, 28 sp (and 40 for the date numeral). |
| Status shown as radio buttons | Empty circles next to "Not selected yet" look tappable. | Status rows with one clear next step. |

## Home

- "Type Amharic." title with a full stop, not the product name. → "Fidel".
- The status card stays big after setup is done. → One line when ready, a two-step checklist with one green button when not.
- The primary button was "Keyboard settings" even after the keyboard was enabled. → The button is always the next step.
- The try-it field shows a truncated hint and a separate candidates list with a count. → Taller field; candidates appear inline only while Latin text is typed.
- Half the screen empty, with a lone Privacy link. → Today's Ethiopian date sits under the title and opens the calendar; Privacy moved to Settings.

## Calendar

- Large serif title plus card plus serif month title: three heavy headers before the grid. → One header row with the month and arrows.
- Holidays shown as tiny amber dots that are hard to see. → Feast days printed in red, the way Ethiopian wall calendars do.
- Selected and today both use green borders. → Today gets an ink ring; the selected day is filled.
- Event rows use a side stripe. → Plain rows.
- The date converter is a full-width outlined button. → A row at the end of the screen.

## Scan

- An explanatory sentence, a primary button, and a red "Clear all pages" button with equal weight. → Capture is the one primary action; "Clear all" moved to a text action.
- Each page is a card with a 200 dp image, a full-width button, a text box and two more buttons. → Compact page rows: thumbnail, status, actions in one line, text below.

## Settings

- Appearance controls take a full card for two choices. → Grouped rows.
- "48 dp" shown to users and huge − / + buttons. → Size names (Small to Extra large) with a compact stepper.
- "Your data" is three outlined buttons. → Navigation rows with chevrons.

## Personal memory

- The add-word form takes the first screen; saved words start below the fold. → The list comes first; the form opens when adding or editing.
- Edit is far below the form, so tapping it looks like nothing happened. → Tapping a word opens the form at the top and scrolls to it.
- Every row repeats Edit and Delete buttons. → Tap a row to edit; Delete lives in the edit form.
- Language labels mix scripts ("አማርኛ" next to "Tigrinya"). → Labels follow the app language.
- "Picks" is jargon. → "Times used".

## Onboarding

- Three numbered cards with buttons, status lines and a demo field in one long scroll. → A short checklist that advances itself, with one button.

## Keyboard

- Emoji used as icons (🎤 😊 🌐) render differently on every phone. → Vector icons.
- No sign of the active language. → The space bar shows the mode name.
- "abc" sits right next to the last suggestion. → Separated action area.
- Navigation bar icons forced light even under the light keyboard. → Follows the keyboard theme.
