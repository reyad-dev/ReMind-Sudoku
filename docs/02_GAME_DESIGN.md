# Game design document (GDD)
## Classic loop
Home → choose game/level → generate/load validated puzzle → solve → pause/resume → complete → summary → next puzzle or review → home. Givens locked; entered values and candidates independent. Grid N×N with 1..N and equal row/column/region constraints; 9×9 regions 3×3. No repeated values in unit. Empty represented by 0, never a playable symbol.

## Level system
Fast, Easy, Medium, Hard, Expert, Extreme, Master, Grandmaster. Each selected manually; app may recommend next. Fast is short logically easy puzzles (verified estimated step count), not a time limit. Giant is 16×16 format, independent ladder; support 1–9/A–G display (internal 1..16), optional zoom/pan with accessible alternative. 4×4 tutorial and 6×6 (2×3), 12×12 (3×4) future. Difficulty is versioned logical trace, never solely clue count. See engine doc.

## Modes and rules
| Mode | Rules | Milestone |
|---|---|---|
| Classic | Standard settings, 3 mistakes default | M1 |
| Zen | No visible clock, no failure limit, hints allowed | M1 |
| Daily | Same date/version yields same puzzle; fixed policy; one credited result | M2 |
| Academy | Guided strategy lessons, no ranked scoring | M3 |
| No Hint | No hints or solution reveal, separate records | M6 |
| Blind | Hide peer/same-number help, not clues; opt-in | M6 |
| Ghost | Compare prior personal elapsed time without live pressure by default | M6 |
| Survival | Consecutive validated puzzles, fixed rules and increasing tiers; fail ends run, resume safely | M6 |
| Adventure | Handcrafted level graph and varied tasks, no paid gates | M6 |
| Boss | Curated multi-step puzzles with explanations and independent records | M6 |
| Custom | Board/rules/toggles chosen by user, results separated | M6 |

## Input details
Cell-first default; selecting another cell does not create move. Tapping same value again no-op (erase explicit). Notes toggle only on empty editable cells; tap symbol to toggle bit; placing value clears own notes, optionally removes symbol from peers atomically. Erasing value does not recreate discarded peer notes; undo restores exact old state. New action after undo clears redo. Long press optional, never required. Number-first toggle selects active symbol; hardware input digits/delete/arrow keys supported.

Solution-check compares to solution; rule-only flags duplicate conflicts including all affected cells, accepts nonconflicting incorrect guesses, counts newly introduced conflict actions once; off does not count mistakes. Same repeated no-op does not count. Undo/redo never changes cumulative mistake/hint count; redo not counted again. In fixed modes settings locked in session snapshot.

## Rewards (M6)
XP = base 20 × tier index (1..8) × completion factor (1 unassisted, 0.6 with hints, 0.3 if continued after fail; round down). Credit unique puzzle per mode once; daily separately tracked, avoid double grant by reward key. XP measures participation not cognitive ability. Ranks: Rookie 0, Thinker 200, Analyst 600, Strategist 1500, Mastermind 3000, Grandmaster 6000, Legend 12000 XP; rank also requires 3/5/8/12/16/20 verified strategy badges for ranks after Rookie respectively. Skill tree: strategy lesson + 3 independently solved new examples. No lost streak penalties. Show personal best, optional daily goals, calm animation and skip. No randomness for paid rewards, no monetization.

## Audio/haptics
Local, subtle, disabled initially. No vibration permission unless required by actual API; respect system settings. No forced sound or flashing. Celebrate completion briefly, then offer retry/next/review.
