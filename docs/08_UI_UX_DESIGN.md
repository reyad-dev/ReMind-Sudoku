# UI/UX design system — Light first
## Visual concept
Quiet, premium, editorial, minimal Material 3 with original identity. Everything is built from the puzzle cell: petrol actions, a saffron highlighter for the active cell, printed digits in black ink and the player's digits in ballpoint blue (ADR-005). No full-screen gradients, visual clutter, stock illustrations or competitor screenshot copying. Design board for rapid scanning. Dark mode optional; System third option, never initial default. On first install theme=LIGHT independent of system. Persist DataStore; apply system bars and splash consistently. Dynamic color off by default for predictable grid contrasts.

## Design tokens (starting palette; validate WCAG contrast on actual pairings)
Source of truth: `core/designsystem` `Color.kt`; `ContrastTest` checks the pairings.

| Token | Light | Dark |
|---|---|---|
| background | #F1F6F4 | #0C1A19 |
| surface | #FFFFFF | #142726 |
| surfaceVariant | #E2EBE8 | #1D3432 |
| primary | #0B5D56 | #86D3C6 |
| onSurface | #10201F | #EAF3F1 |
| secondaryText | #475B58 | #B0C4C0 |
| outline | #738682 | #7E9591 |
| error | #B3261E | #FFB4A9 |
| panel | #0B5D56 | #134540 |
| highlight | #F5B83D | #F5B83D |
| logic / memory / attention | #0E7A70 / #75398A / #C4452D | #6FCBBD / #DDABEC / #FF9C85 |
| boardGiven | #10201F | #EAF3F1 |
| boardEntered | #1746B0 | #A9CBFF |
| boardPeer | #EBF2F0 | #1D3532 |
| boardSame | #FFEDC2 | #433817 |
| boardSelected | #FFD160 | #614B15 |
| boardMajorLine | #2C4441 | #9DB5B0 |
| boardMinorLine | #BACAC6 | #3B5551 |
| boardErrorFill | #FCE0DC | #5E211B |

Icons: UI icons are 24dp vectors with a 1.8 rounded stroke. Game icons are drawn in `Glyphs.kt` on the same grid; the category ink marks the piece the player acts on. Level icons count like die pips and always sit beside the level name.

Typography: Tajawal Regular/Medium/Bold (OFL, bundled with its license) for Arabic and Latin (ADR-006). 28sp display, 22 title, 19 section, 15 body, 14 secondary, 12 caption. Board digits scale with the cell (56% of its side), not the system font size; responsive 16×16 with zoom. Use tabular digits where available. 4/8/12/16/24/32dp spacing; screen margins 16–20dp; card radius 16–20dp, buttons 14dp, minimal elevation. Icons modern outlined consistent 24dp (Material Symbols/vector resources with licenses), target ≥48dp. No emoji as primary controls. Animation 120–220ms, reduced-motion option and system respect. Haptics and audio off initially.

## Screen inventory / layout
| Screen | Main content / interactions |
|---|---|
| Splash | Neutral local vector mark, no artificial delay |
| Welcome | Optional 3 short cards (solve, learn, track), skip, language picker |
| Home | Continue card if active, prominent Play Sudoku, daily challenge when enabled, later training; bottom nav Play/Progress/Settings (Training added M5) |
| Game Library | Filter by category, original game icons, only shipped games |
| New Game sheet | Mode/size/difficulty, brief explanation, start; active slot warning |
| Game | Back/pause, tier/time/mistakes, square board, toolbar Undo/Redo/Erase/Notes/Hint, number pad; remaining counts optional; bottom sheet help |
| Pause | Hide board if timed, resume, restart confirmation, settings read-only fixed mode |
| Hint sheet | Focus, progressive explanation, next/reveal/apply controls, clear cancel |
| Complete | Result, active time, accuracy, assistance, next/review/home; accessible celebration |
| Failed | Restart/continue unranked/home, explain no paywall |
| Daily | Month calendar, UTC reset, completion markers, previous playable |
| Academy | Strategy list, illustrated step sequence, practice |
| Progress | Real summaries, history, per-level filter, no data state; comparable results and sample size |
| Training | Duration, daily plan, start/resume, skip/break, reassessment |
| Settings | Appearance, language/digits, gameplay, accessibility, privacy/export/reset, about |

## Sudoku gameplay wireframe (portrait)
```text
┌─────────────────────────────┐
│ ‹          Medium       Ⅱ   │
│ Mistakes 0/3       05:42     │
│ ┌─────────────────────────┐ │
│ │     square 9×9 board    │ │
│ │ thick 3×3 separators    │ │
│ └─────────────────────────┘ │
│ Undo   Redo   Notes   Hint   │
│  1  2  3  4  5              │
│  6  7  8  9  Erase          │
│        [optional note]      │
└─────────────────────────────┘
```
On 360dp compact widths 9 cells fit at ~36dp, below ideal 48dp; provide accessible enlarged board/zoom and alternate row/cell selector with ≥48dp targets, focus ring and keyboard. Pad 5+4 or responsive 9 if width allows 48dp. Never shrink main controls to cram. For giant board use zoom/pan + row/column selector and fixed toolbar, min logical cell tap 48dp when zoomed. Use Canvas only if semantic overlay exposes actual cell controls; otherwise custom layout with composables. Landscape/tablet board alongside toolbar/pad; adaptive width classes; handle edge-to-edge and system insets. Font scale 200% must remain navigable; scroll surrounding chrome rather than hide actions.

## State priority
Error border + icon (not color alone), selected outline, same digit fill, peer fill, normal. Givens bold; entered regular/accent; notes in a 3×3 mini-grid with each digit centered in an equal slot (16 symbols 4×4). Classic hints outline the focus area, then mark the evidence and finally outline result cells before enabling Apply. A cross marks each cell closed to the digit, a line leads to the digit that closes it, and removed candidates are struck through; the placed digit appears only in the last view. Selection colours are hidden while a hint is open. Digit keys show how many of that digit are left. Screen reader announces row, col, given/editable, value/empty, candidate list, conflict, selected. Respect no auto announcements on every peer change. Disabled actions visually distinct and labeled. No UI reveals solution inadvertently.

When a Classic move correctly completes a digit, pulse its pad key and trace its positions on the board. A completed row sweeps outward from the move and a completed 3×3 box ripples within its outline. Play these together when a move completes several milestones. Fast, Easy, Medium, Hard and Expert finish with a ring, orbit, tile pattern, sunburst and double halo respectively. The result remains usable while its emblem animates. The victory effect plays once per win.

When Sudoku sound effects are enabled in Settings, play one soft tap when a move completes one or more milestones and one distinct effect when the result opens. The sound setting is independent of the system motion scale.

## QA / visual review
Before gate M1 capture real screens in Light/Dark, Arabic/English, 360dp and tablet/landscape, font scale 1.0 and 2.0, TalkBack and reduced motion. Include loading/empty/error/failure/completion states, no clipping, no hardcoded colors or strings. Check contrast ≥4.5:1 normal text, ≥3:1 large text and meaningful UI boundaries. Use designer skill. Palette is a starting proposal, not a pre-rendered design or verified contrast report.
