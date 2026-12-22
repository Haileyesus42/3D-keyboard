disposition: fix

Missing inputs: no QUALITY BAR card (degraded roll, no world card); no device captures (no KVM), so phone captures are Expo-web renders at 360x740 with the CoreEngine mock, and the keyboard capture is an HTML mock of the IME layout. Reviewer ran inline (no subagent capability).

## persistence
pass. PRODUCT.md present; code-led build, no comp round; DESIGN.md is new and is written after this review. FORM carries seed:012f2d14bfc16b31, confirmed by `concept-seed --check-seed` (exit 0).

## fidelity
No approved comp. Judged against OWN-WORLD:
- TYPE: match. Roboto and Noto Sans Ethiopic, black weights; no serif display.
- MATERIAL: match. No imitation material; hairline rules stand in for the manuscript ruling.
- GROUND: match. White page (#FFFFFF) and ink night (#0D0F0E), as named.
- Rubric red: match. Used only on today's numeral, feast days, the current setup step and the space-bar mode.
- Ge'ez numerals for dates: match (Home today mark, Calendar day header).

## ceiling
Reached for code. The rubricated initial could carry more presence on Onboarding (a single glyph at 56sp).

## material_fixes
1. Floor: keyboard bar used emoji glyphs as icons (mic, emoji, globe, shift, backspace, enter). Replace them with vector icons.
2. Contract (FIRST VIEWPORT, the active keyboard mode in rubric): the space bar showed no mode. Show the active mode in rubric on it.
3. Floor (contrast/legibility): Ethiopic labels at 12sp in the tab bar and the calendar weekday header fall below the 14sp floor in PRODUCT.md.
4. Scan: the second page's "Extract text" button sat tonal and offset from the row's left edge; align it with the other text actions.
5. Privacy: body text in muted grey over long passages reads too faint for a legal page; use ink.

## keep
The white page with black ink and the single red rubric. Do not add cards, tints or a second accent while fixing.

---
## verdict (after fixes)
1. resolved: vector icons in `res/drawable/ic_key_*`, shown in keyboard-mock.png.
2. resolved: modeLabel() is drawn in rubric on the space bar.
3. resolved: Ethiopic tab labels and weekday headers are 14sp.
4. resolved: phone-scan.png shows aligned text actions.
5. resolved: phone-privacy.png uses ink body text.
## remaining
clear. The keyboard is verified on the mock and by compiling; it has not been seen on a device.
disposition: ship (covers the scored fixes)
