---
version: 1
slug: "app"
primary_target: "app"
related_targets: ["native/keyboard"]
---

# Surface brief: Fidel app (all screens) and keyboard chrome

Scope: Home, Calendar, Scan, Settings, Personal memory, Onboarding, Privacy, plus the keyboard's colours, icons and suggestion bar.
Mode: operate. Audience and job: see PRODUCT.md. The keyboard is the product; the app is a short-visit utility.
Constraints: keep all functionality, navigation (four tabs), data and native module APIs. No new runtime dependencies. Owner asked for much less text.
Open decisions: none.

## Direction contract

THESIS: Fidel's screens read like a page of Ge'ez written in black ink with one red for what matters now. It refuses the category default of a cream card stack with a serif headline and green pills.

OWN-WORLD: Pure white page (ink-black at night), heavy black Roboto and Noto Sans Ethiopic, hairline-ruled grouped rows instead of cards, deep Fidel green only on primary buttons and switches, cinnabar rubric red only for feast days, the next step and the active keyboard mode. Ge'ez numerals with their bars carry dates.

STORY: People see at once whether the keyboard is ready and what single step remains, try typing, glance at today's Ethiopian date, and leave. In settings they change one thing and go.

FIRST VIEWPORT: Home shows the wordmark, today's date as a red Ge'ez-numeral rubric line, one status row (ready, or the next step with one green button), and a large try-it field directly under it, all above the fold on a 360x640 screen.

FORM: Material 3 grouped lists and top-level tabs, ordered-list position 3 of 7 grounded candidates (Ge'ez manuscript rubrication), seed:012f2d14bfc16b31. Signature move: rubrication, red Ge'ez numerals marking today and feast days, red marker on the next step and the keyboard's active mode.

FINISH: "unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance"
