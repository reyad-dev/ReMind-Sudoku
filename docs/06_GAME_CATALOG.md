# Brain game catalog (30 distinct activities, excluding Sudoku variants)
The catalog is staged, not a demand to create all at launch. Each row defines a rule, progression and acceptance. M4 first six; M6 expansion one game at a time. Define an independent typed engine, versioned payload, generation, oracle, interaction, accessibility, metrics and tutorial before marking complete. Use original generated puzzles; never reproduce proprietary question banks, branded assets or clinical test items. Working generic names may need trademark review.

| ID / game | Skill practiced / rules | Difficulty and proof |
|---|---|---|
| G01 Code Breaker (Mastermind-style) | Deduction: guess secret, feedback exact and misplaced, duplicates handled as multiset | Length 3–6/colors 4–8; feedback oracle, no double count; seed secret; accessible numbered shapes |
| G02 Arithmetic Cages | Calculation: Latin square with target arithmetic cages | 3–6 grid; operations + − × ÷, two-cell subtraction/division unordered; exact unique solver |
| G03 Nonogram | Spatial deduction: fill runs from row/column clues | 5–15 grid; clues generated from original art; unique solution verified |
| G04 Memory Matrix | Remember highlighted cells, reproduce after hide | 3×3 to 6×6, count/exposure; exact set compare, visible phase timer and pause-safe |
| G05 Tower of Hanoi | Planning: move one disk, larger never on smaller | 3–8 disks; oracle legality and minimal 2^n−1 moves for 3 rods |
| G06 Logic Grid | Deduce 1:1 relationships from clues | 3–5 categories/values; CSP unique; local original bilingual clue templates |
| G07 Kakuro | Sum runs, distinct digits within run | 5–12 grid; clue constraints and exact unique solver |
| G08 Binary Puzzle | Equal zero/one counts, no three adjacent, unique rows/columns | Even sizes 4–12; unique solver |
| G09 Futoshiki | Latin grid with inequalities | 4–8; exact unique solver, inequality checks |
| G10 Number Sequences | Infer next term from explicit rule family | Add/multiply/alternating; restrict candidates and ensure unique among allowed family; explain rule |
| G11 Mental Math | Solve generated arithmetic | Operand range, operations, optional time; integer/rational exact oracle, no division by zero |
| G12 Target Number | Combine supplied numbers with operators to reach target | 3–6 operands; expression parser, no eval, search proves at least one solution |
| G13 Number Recall | Recall digit sequence in order | Length/exposure, exact ordered compare, accessible nonvisual alternative |
| G14 Pattern Recall | Recall sequence of shapes | Length/variety; deterministic sequence, ordered compare |
| G15 N-Back-style | Judge current symbol equals one n positions prior | n=1–3, sequence balanced matches, no scoring before n; d-prime optional only if documented |
| G16 Sequence Memory | Repeat progressively longer symbol taps | 2–15 length, exact prefix oracle; pause doesn't expose new clue |
| G17 Color-Word Interference | Choose ink color not text meaning | Congruent/incongruent trials, translated words; accessible alternate shape conflict, separate scores |
| G18 Visual Search | Find target among distractors | Grid density/similarity, target present count verified |
| G19 Number Hunt | Tap ordered numbers in shuffled grid | 3×3 to 7×7, no duplicates; ordered input oracle |
| G20 Find Difference | Identify changes between original generated patterns | 1–8 known mutations; exact regions, alternative text mode |
| G21 Selective Attention | Respond to defined target, ignore distractors | Rate and distractor similarity, explicit correct/false alarms |
| G22 Chess Tactics | Find legal forced tactic from original positions | Verify legal moves and goal via local licensed engine or exact bounded search; no imported copyrighted puzzles |
| G23 Sliding Cars | Move vehicles on grid to free target | BFS/A* solvability and minimum move count; legal occupancy |
| G24 Sokoban-style | Push crates onto goals, no pulling | Original maps; solver proves solution, deadlock-aware generation |
| G25 Route Planning | Find shortest route with constraints | Graph size/weights, Dijkstra/A* oracle; ties accepted |
| G26 Mental Rotation | Choose equivalent rotated shape, not mirror | Generated asymmetric shapes; canonical rotation equivalence, reject ambiguities |
| G27 Tangram-style | Arrange pieces into silhouette without overlaps | Discrete grid rotations/placements; exact cover validation |
| G28 Connect Paths | Join matching endpoints without overlap | Generated disjoint paths, rules specify full coverage; unique solver if claimed |
| G29 Shape Reasoning | Infer missing shape under bounded rule set | Rule composition, unique among displayed options; no copied Raven items |
| G30 Mixed Logic Challenge | Series of unseen tasks from verified engines | Balanced time, no extra fabricated score; composite records by component and no duplicate XP |

## Shared non-Sudoku rubric
Untimed accuracy option, clear rules, hints if meaningful, no fake difficulty. Each session stores item ID/version, attempts, correct, active time, assists, outcome and mode. For puzzles requiring unique answer prove unique; for open planning tasks accept any legal solution meeting goal, use optimality only when proven. Memory/attention use original deterministic trials, not unique puzzle solver. Do not compare motor speed or accessible alternative with original mode; separate cohorts/settings locally. No game claims clinical efficacy.
