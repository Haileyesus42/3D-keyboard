# Fidel design system

Fidel is a utility used while writing, not a feed or dashboard. The interface is
deliberately editorial: serif display type, warm paper surfaces, deep green ink
and a restrained set of states. Cards are used to group actions, not as a
default wrapper for every block.

## Principles

1. **One primary action per surface.** Setup, capture, save and finish actions
   should be obvious without hunting.
2. **Show state, not marketing.** The home screen shows whether the keyboard is
   enabled and selected; setup guidance appears only when it is needed.
3. **Local first.** Typing, calendar, memory and PDF work without a network.
   Voice and OCR are explicitly confirmed and use Fidel's managed backend.
4. **Quiet chrome.** No shadows, gradients or decorative icons. Visual weight is
   carried by type, spacing and the green action color.
5. **Consistent language.** No roadmap phase labels, fake statistics or
   placeholder copy in user-facing surfaces.

## Tokens

Defined in `src/lib/theme.ts`.

- Spacing: 4, 8, 12, 16, 20, 24, 32, 40
- Radius: 8 (small controls), 12 (buttons/inputs), 16 (grouping surfaces)
- Display type: platform serif (`Georgia` on iOS, `serif` on Android)
- Body/UI type: platform sans

### Light palette

| Token | Value | Use |
| --- | --- | --- |
| background | `#F5F1E7` | Page |
| card | `#FCFAF5` | Grouping surface |
| cardAlt | `#ECE6D8` | Secondary surfaces |
| text | `#17221C` | Primary text |
| muted | `#5F6C63` | Secondary text |
| border | `#D7CEBC` | Dividers and outlines |
| accent | `#155B3D` | Brand/action |
| accentSoft | `#DDEBE2` | Selected/soft accent |
| accentText | `#FFFDF7` | Text on accent |
| danger | `#A3382B` | Destructive |
| warning | `#A66A00` | Approximate/holiday state |

### Dark palette

| Token | Value | Use |
| --- | --- | --- |
| background | `#0D1410` | Page |
| card | `#151E18` | Grouping surface |
| cardAlt | `#1E2A22` | Secondary surfaces |
| text | `#F1EEE4` | Primary text |
| muted | `#A0ACA3` | Secondary text |
| border | `#304035` | Dividers and outlines |
| accent | `#7BCBA0` | Brand/action |
| accentSoft | `#1C3829` | Selected/soft accent |
| accentText | `#071C11` | Text on accent |
| danger | `#DE8A7D` | Destructive |
| warning | `#D9AF5A` | Approximate/holiday state |

## Components

- `Screen` caps content at 760 px and uses a 20 px page gutter.
- `PageHeader` provides a serif display title, optional eyebrow and a readable
  subtitle. Screens that need a more compact top area can use the `compact`
  variant (used on Home).
- `Card` is a 1 px outlined surface with no shadow. Screens should avoid
  wrapping cards inside cards.
- `Button` has primary, secondary, danger and quiet variants, supports icons and
  loading, and uses an explicit neutral disabled state.
- `IconButton` is the 44 px square action for navigation (back, month change).
- `Segmented`, `ToggleRow`, `LabeledInput`, `Pill`, `Divider` and
  `CandidateChip` cover the remaining controls. Suggestion chips are borderless:
  the text is the affordance, with only a soft pressed tint.
- `EmptyState` is the shared empty/error presentation with an icon, title,
  explanation and optional action.

## Interaction rules

- Press states use opacity only; no decorative motion.
- Inputs show a green focus outline and label.
- Destructive actions confirm before they run.
- Loading buttons replace icon affordance with a spinner and keep their label.
- Disabled buttons use neutral surfaces rather than faded brand color.

## Accessibility

- Touch targets are at least 44 px for icon controls and 48 px for primary
  buttons.
- Buttons announce disabled state; toggles announce their control role.
- Calendar cells announce the weekday and day and selected state.
- Inputs have labels and focus state.
- Primary text and secondary text meet the light/dark contrast targets; inactive
  tab color uses the same muted token as body secondary text.

## Native keyboard

`native/keyboard/src/main/kotlin/et/fidel/keyboard/KeyboardPalette.kt` mirrors
the same light/dark surfaces, text, divider, accent and candidate colors. The
keyboard keeps the 8 px key radius and its existing layout/transliteration
behavior; only the palette was brought into the design system.
