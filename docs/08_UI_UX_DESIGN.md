# UI/UX design system — Light first
## Visual concept
Quiet, premium, editorial, minimal Material 3 with original identity. Bright near-white surfaces, indigo actions, teal positive accents, no full-screen gradients, visual clutter, stock illustrations or competitor screenshot copying. Design board for rapid scanning. Dark mode optional; System third option, never initial default. On first install theme=LIGHT independent of system. Persist DataStore; apply system bars and splash consistently. Dynamic color off by default for predictable grid contrasts.

## Design tokens (starting palette; validate WCAG contrast on actual pairings)
| Token | Light | Dark |
|---|---|---|
| background | #F7F8FC | #10141E |
| surface | #FFFFFF | #191F2D |
| surfaceVariant | #EEF1F8 | #232B3B |
| primary | #4F46E5 | #A5B4FC |
| onPrimary | #FFFFFF | #1E1B4B |
| onSurface | #172033 | #F1F5F9 |
| secondaryText | #536078 | #B6C1D5 |
| outline | #8792A6 | #78869E |
| positive | #087F72 | #5EEAD4 |
| error | #B91C1C | #FCA5A5 |
| boardGiven | #172033 | #F1F5F9 |
| boardEntered | #3730A3 | #C7D2FE |
| boardPeer | #EEF2FF | #26324A |
| boardSame | #DCE5FF | #36456A |
| boardSelected | #C7D2FE | #414D80 |
| boardMajorLine | #526078 | #AAB5CB |
| boardMinorLine | #B6BED0 | #58657B |
| boardErrorFill | #FEE2E2 | #512A34 |

Typography: system Roboto/available Latin; Tajawal Arabic if OFL license bundled and reviewed, else system Arabic. 32sp display, 24 title, 20 section, 16 body, 14 secondary, 12 caption. Board digits 24–28sp at 9×9 if space; responsive 16×16 with zoom. Use tabular digits where available. 4/8/12/16/24/32dp spacing; screen margins 16–20dp; card radius 16–20dp, buttons 14dp, minimal elevation. Icons modern outlined consistent 24dp (Material Symbols/vector resources with licenses), target ≥48dp. No emoji as primary controls. Animation 120–220ms, reduced-motion option and system respect. Haptics and audio off initially.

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
│ Undo Redo Erase Notes Hint   │
│  1  2  3  4  5              │
│  6  7  8  9                 │
│        [optional note]      │
└─────────────────────────────┘
```
On 360dp compact widths 9 cells fit at ~36dp, below ideal 48dp; provide accessible enlarged board/zoom and alternate row/cell selector with ≥48dp targets, focus ring and keyboard. Pad 5+4 or responsive 9 if width allows 48dp. Never shrink main controls to cram. For giant board use zoom/pan + row/column selector and fixed toolbar, min logical cell tap 48dp when zoomed. Use Canvas only if semantic overlay exposes actual cell controls; otherwise custom layout with composables. Landscape/tablet board alongside toolbar/pad; adaptive width classes; handle edge-to-edge and system insets. Font scale 200% must remain navigable; scroll surrounding chrome rather than hide actions.

## State priority
Error border + icon (not color alone), selected outline, same digit fill, peer fill, normal. Givens bold; entered regular/accent; notes 3×3 mini-grid (16 symbols 4×4). Screen reader announces row, col, given/editable, value/empty, candidate list, conflict, selected. Respect no auto announcements on every peer change. Disabled actions visually distinct and labeled. No UI reveals solution inadvertently.

## QA / visual review
Before gate M1 capture real screens in Light/Dark, Arabic/English, 360dp and tablet/landscape, font scale 1.0 and 2.0, TalkBack and reduced motion. Include loading/empty/error/failure/completion states, no clipping, no hardcoded colors or strings. Check contrast ≥4.5:1 normal text, ≥3:1 large text and meaningful UI boundaries. Use designer skill. Palette is a starting proposal, not a pre-rendered design or verified contrast report.
