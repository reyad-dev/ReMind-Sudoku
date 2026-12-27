# TASKS — implementation backlog

All tasks unchecked because this kit contains specifications, not code. Execute in dependency order; cross-milestone parallel work only after required gate and contracts. A task is done only with passing real acceptance evidence in PROGRESS.md. If blocked, leave unchecked and record reason. For each task read milestone docs, plus linked domain specs and applicable skill. Range dependencies mean every task in that range. Gate scope changes require explicit ADR/owner approval; never silently skip an unmet dependency.

Priority: M0/M1/M2 = P0; M3/M4/M5 = P1; M6 = P2; M7 = mandatory for any public release. M7 can run for the declared completed M2 scope without M3–M6, then repeat for expanded release.

## M0 — Foundation
Relevant docs: 03,12,17.

- [x] **M0-01** — Inspect workspace, Git, JDK, SDK, ADB; record exact versions and blockers
  - Depends: —.
  - Acceptance: Actual preflight outputs recorded, no destructive action.

- [x] **M0-02** — Select compatible stable AGP/Gradle/Kotlin/KSP/Compose/JDK and target/min SDK; ADR and version catalog
  - Depends: M0-01.
  - Acceptance: Official compatibility checked, pinned versions, no alpha or ranges.

- [x] **M0-03** — Create real Android scaffold and Gradle wrapper; keep docs, ignore machine paths/secrets
  - Depends: M0-02.
  - Acceptance: Wrapper runs --version and projects; real files present.

- [x] **M0-04** — Create model/game-api, pure sudoku JVM and design-system modules; configure app
  - Depends: M0-03.
  - Acceptance: Dependency graph compiles; pure engine has no Android imports.

- [x] **M0-05** — Implement app DI, single Activity, nav shell, theme tokens with persisted default Light
  - Depends: M0-04.
  - Acceptance: Launchable app; system dark first-run test passes; no dead links.

- [x] **M0-06** — Set up JVM tests, Compose test dependency, lint, GitHub Actions smoke workflow
  - Depends: M0-04.
  - Acceptance: Local tests/lint/assembleDebug pass; workflow uses pinned toolchain.

- [x] **M0-07** — Build installable debug APK and run emulator/device launch
  - Depends: M0-05,M0-06.
  - Acceptance: APK path verified, app opens, actual device/API and log recorded; if no device block gate.

## M1 — Classic Sudoku core
Relevant docs: 02,04,08,09,10,11,17.

- [x] **M1-01** — Implement immutable BoardSpec, classic regions, masks, givens and constraint validation
  - Depends: M0-07.
  - Acceptance: Unit fixtures reject wrong size, out-of-range and duplicate givens.

- [x] **M1-02** — Build MRV exact solver with count cap, cancellation, timeout, seeded tie rules
  - Depends: M1-01.
  - Acceptance: Known unique/multiple/invalid/unsat fixtures, independent reference check; timeout Indeterminate.

- [x] **M1-03** — Implement deterministic full board generator and clue removal
  - Depends: M1-02.
  - Acceptance: Golden seed, unique after every accepted removal, no main-thread work.

- [x] **M1-04** — Implement logical step proof model and naked/hidden single
  - Depends: M1-01.
  - Acceptance: Positive and negative fixtures, legal candidate masks, trace replay.

- [x] **M1-05** — Implement locked candidates and naked/hidden pairs
  - Depends: M1-04.
  - Acceptance: Exact elimination fixture, negative fixture and independent soundness.

- [x] **M1-06** — Implement triples/quads and X-Wing
  - Depends: M1-05.
  - Acceptance: Proof replay and mutated patterns, no valid solution eliminated.

- [x] **M1-07** — Implement Swordfish, XY-Wing, XYZ-Wing
  - Depends: M1-06.
  - Acceptance: Positive/negative fixtures for each, deterministic priority.

- [x] **M1-08** — Classify Fast–Expert via successful logical trace, build fallback bank and cache
  - Depends: M1-03,M1-07.
  - Acceptance: 10 unique exact-band puzzles per enabled tier smoke; 100 each extended; bounded retries; no downgrade.

- [x] **M1-09** — Implement typed reducer, locked givens, place/erase/select semantics and rule snapshots
  - Depends: M1-01.
  - Acceptance: Tests for bounds, no-op, given immutability, correct completion.

- [x] **M1-10** — Implement note masks, auto-clean, undo/redo reversible deltas
  - Depends: M1-09.
  - Acceptance: Property tests restore full board/notes, branch clears redo.

- [x] **M1-11** — Implement solution/rule/off mistakes, configurable cap, Zen and continue practice
  - Depends: M1-09.
  - Acceptance: Counters monotonic, conflict no-op not recounted, fail/continue state tests.

- [x] **M1-12** — Implement 4-stage logical hint provider, invalidation and explicit reveal
  - Depends: M1-07,M1-10.
  - Acceptance: Sound hint fixtures, request count once, stale hint denied, no guessed explanation.

- [x] **M1-13** — Add Room puzzle/session/active_slot/move tables, repo transactions, codec
  - Depends: M1-09.
  - Acceptance: Roundtrip, revision conflict, write failure preserves committed state.

- [x] **M1-14** — Implement timer, pause/resume lifecycle and 5-second checkpoints
  - Depends: M1-13.
  - Acceptance: Fake clock, rotation, wall shift, force-stop tests; inactive not counted.

- [x] **M1-15** — Implement result transaction and active slot handling
  - Depends: M1-13,M1-11.
  - Acceptance: Double completion credited once; restart and replace confirmation; result only valid board.

- [x] **M1-16** — Build Home, level picker, game start loading/cancel, continue flow
  - Depends: M1-08,M1-13.
  - Acceptance: Real generated puzzle; unsupported tier hidden, recoverable errors.

- [x] **M1-17** — Compose board/pad/toolbar with selection, note, error and hint visuals
  - Depends: M1-10,M1-11,M1-12,M1-16.
  - Acceptance: Actual taps update state; LTR board; given lock; UI test each control.

- [x] **M1-18** — Pause/failed/complete screens and play review
  - Depends: M1-14,M1-15,M1-17.
  - Acceptance: Functional actions, no fake stats; correct back navigation and resume.

- [x] **M1-19** — Implement English/Arabic resources, digit switch, both themes, accessibility alternatives
  - Depends: M1-17.
  - Acceptance: QA01/11 partial, 360dp/landscape, font scaling, TalkBack controls.

- [x] **M1-20** — M1 integration gate and debug build
  - Depends: M1-18,M1-19.
  - Acceptance: QA01–07 plus QA11 core, generation samples, screenshots and device play evidence.

## M2 — Complete Classic
Relevant docs: 02,04,10,11,13.

- [x] **M2-01** — Implement Jellyfish, simple coloring, W-Wing with proof replay
  - Depends: M1-20.
  - Acceptance: All fixtures and independent soundness; Extreme exact trace samples.

- [x] **M2-02** — Implement bounded AIC and grouped chains
  - Depends: M2-01.
  - Acceptance: Proof graph validated, negative/cycle cases, Master exact trace samples.

- [x] **M2-03** — Implement bounded forcing chains and classifier integration
  - Depends: M2-02.
  - Acceptance: Proof branches replayed, Grandmaster sample gate; hide if unavailable.

- [x] **M2-04** — Generalize classic engine to 16×16 with 4×4 regions and size-specific tiers
  - Depends: M1-20.
  - Acceptance: 20 exact valid unique per enabled tier extended; bounded fallback.

- [x] **M2-05** — Giant board zoom/pan, symbol mapping 1–9/A–G and accessible selector
  - Depends: M2-04.
  - Acceptance: 16×16 can be completed, saved, resumed with correct coordinate labels.

- [x] **M2-06** — Implement daily UTC date/version seed, calendar and one-time credit
  - Depends: M1-20.
  - Acceptance: Golden seeds, clock boundary, past replay and transactional idempotency.

- [x] **M2-07** — Build progress/history queries, cohort filters, actual metrics and empty state
  - Depends: M1-20.
  - Acceptance: Known DB fixtures show correct counts/median/accuracy; no mock data.

- [x] **M2-08** — Settings for theme, locale, digits, assists, error cap, haptic/audio and motion
  - Depends: M1-20.
  - Acceptance: Persistent after relaunch; fixed session rules immutable; off defaults.

- [x] **M2-09** — Implement versioned manual export/import via SAF, bounded validation and reset
  - Depends: M2-07,M2-08.
  - Acceptance: Roundtrip, malicious/corrupt files rejected, rollback/recovery, reset verified.

- [x] **M2-10** — Add Room migration test and exported schemas; audit manifest and privacy
  - Depends: M2-09.
  - Acceptance: No destructive migration or INTERNET; airplane mode core passes.

- [x] **M2-11** — M2 release-quality gate (if high tiers blocked, owner agrees explicit narrower scope and ADR)
  - Depends: M2-03,M2-05,M2-06,M2-07,M2-08,M2-10.
  - Acceptance: QA01–12, advanced/giant samples, real device, build APK; no hidden unsupported claims.

## M3 — Sudoku Academy and variants
Relevant docs: 04,05,08,17.

- [x] **M3-01** — Build Academy lesson schema, localized proof visualizer, practice records
  - Depends: M2-11.
  - Acceptance: Each enabled technique has tutorial and three fresh practice examples.

- [x] **M3-02** — Add Diagonal constraints, generator, hints and renderer
  - Depends: M3-01.
  - Acceptance: QA13; both diagonals enforced; unique bank, proof fixtures.

- [x] **M3-03** — Add Killer cages, sum propagation, generator and renderer
  - Depends: M3-01.
  - Acceptance: QA13; connected partition, unique solution, cage arithmetic hints.

- [x] **M3-04** — Add Jigsaw region topology and renderer
  - Depends: M3-01.
  - Acceptance: QA13; connected region partition, uniqueness and border semantics.

- [x] **M3-05** — Add Thermo strict paths and bounds hints
  - Depends: M3-01.
  - Acceptance: QA13; path validity, unique solution, overlaps tested.

- [x] **M3-06** — Add Arrow circle/path sum constraints and UI
  - Depends: M3-01.
  - Acceptance: QA13; sum feasibility and valid hint/uniqueness fixtures.

- [x] **M3-07** — Add Samurai global overlap constraint solver and adaptive view
  - Depends: M3-01.
  - Acceptance: QA13; overlapping cells shared, full unique solution, accessible navigation.

- [x] **M3-08** — Add 4×4 tutorial, 6×6 and 12×12 verified formats
  - Depends: M3-01.
  - Acceptance: QA13; dimensions/regions correct, tutorial excluded stats.

- [x] **M3-09** — M3 integration gate
  - Depends: M3-02,M3-03,M3-04,M3-05,M3-06,M3-07,M3-08.
  - Acceptance: All exposed variants complete/resume, localized rules, size-specific difficulty and tests.

## M4 — First six mind games
Relevant docs: 06,10,17.

- [x] **M4-01** — Implement typed game registry bridge, versioned codec and generic session contract
  - Depends: M2-11.
  - Acceptance: A second engine registers without core UI switch; unsupported codec rejected.

- [x] **M4-02** — Implement G01 Code Breaker, feedback multiset, difficulty, UI and tutorial
  - Depends: M4-01.
  - Acceptance: Exact/misplaced counts correct incl duplicates, resume, oracle, accessibility.

- [x] **M4-03** — Implement G02 Arithmetic Cages, exact rational solver and generator
  - Depends: M4-01.
  - Acceptance: Unique Latin/cage solutions, division edge cases, real UI and resume.

- [x] **M4-04** — Implement G03 Nonogram, run clues, unique solver and grid UI
  - Depends: M4-01.
  - Acceptance: Row/column validation, uniqueness, undo and resume, accessible controls.

- [x] **M4-05** — Implement G04 Memory Matrix, exposure/recall timer and UI
  - Depends: M4-01.
  - Acceptance: Correct set oracle, no timing exploit after pause, accessibility alternative.

- [x] **M4-06** — Implement G05 Tower of Hanoi, legal move engine and UI
  - Depends: M4-01.
  - Acceptance: Minimum move oracle, no illegal moves, undo/resume.

- [x] **M4-07** — Implement G06 Logic Grid CSP and bilingual clue renderer
  - Depends: M4-01.
  - Acceptance: Unique solution, each clue sound, accessible grid, save/restore.

- [x] **M4-08** — Build library categories and common result records; QA13 gate
  - Depends: M4-02,M4-03,M4-04,M4-05,M4-06,M4-07.
  - Acceptance: All six fully playable offline, no placeholders, engine and UI tests pass.

## M5 — Adaptive training
Relevant docs: 07,10,11.

- [x] **M5-01** — Implement versioned cohorts and event eligibility/dedupe
  - Depends: M4-08.
  - Acceptance: Repeat/assisted/null results separated, no double process.

- [x] **M5-02** — Implement adaptive rolling window thresholds, bounds and reasons
  - Depends: M5-01.
  - Acceptance: All threshold/boundary cases pass; free play never overridden.

- [x] **M5-03** — Implement optional baseline and reserved unseen assessment items
  - Depends: M5-01.
  - Acceptance: Five comparable samples threshold, skip/resume, no duplicate fingerprint.

- [x] **M5-04** — Implement workout planner 15/30/60, due review and skill balance
  - Depends: M5-02,M5-03.
  - Acceptance: Durations sum, absent game handling, no repeats, deterministic resume.

- [x] **M5-05** — Implement training UI, breaks, skip, plan restore and recommendation override
  - Depends: M5-04.
  - Acceptance: Actual workouts from enabled engines, no forced timers.

- [x] **M5-06** — Implement comparable weekly reassessment and retention follow-up
  - Depends: M5-03.
  - Acceptance: Same frozen cohort only, dates/n/limitations shown, no IQ.

- [x] **M5-07** — Implement progress dashboard skill cards and comparable charts
  - Depends: M5-01,M5-06.
  - Acceptance: Real DB metrics, insufficient data state; no fake radar or misleading aggregate.

- [x] **M5-08** — QA14 gate and privacy/copy audit
  - Depends: M5-05,M5-07.
  - Acceptance: Local deterministic tests, process death, no IQ/medical claims.

## M6 — Extended games and gamification
Relevant docs: 02,06,07,10.

- [x] **M6-01** — Implement versioned XP ledger, rank and mastery requirements
  - Depends: M5-08.
  - Acceptance: Idempotent reward keys, no duplicate XP, rank not IQ.

- [x] **M6-02** — Add achievement rules, skill tree and nonpunitive goals
  - Depends: M6-01.
  - Acceptance: Badges based on verified tasks, no streak penalty, reset tested.

- [x] **M6-03** — Add No Hint, Blind and Ghost modes
  - Depends: M6-01.
  - Acceptance: Fixed policy, no hidden clue removal, records separate, ghost personal only.

- [x] **M6-04** — Add Survival, Adventure, Boss and Custom modes
  - Depends: M6-03.
  - Acceptance: Validated level graph/run persistence; no paid gates; separate scoring.

- [x] **M6-05** — Implement G07 Kakuro: Sum runs, distinct digits within run; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 5–12 grid; clue constraints and exact unique solver; QA13, original content, accessible controls and exact resume.

- [x] **M6-06** — Implement G08 Binary Puzzle: Equal zero/one counts, no three adjacent, unique rows/columns; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Even sizes 4–12; unique solver; QA13, original content, accessible controls and exact resume.

- [x] **M6-07** — Implement G09 Futoshiki: Latin grid with inequalities; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 4–8; exact unique solver, inequality checks; QA13, original content, accessible controls and exact resume.

- [x] **M6-08** — Implement G10 Number Sequences: Infer next term from explicit rule family; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Add/multiply/alternating; restrict candidates and ensure unique among allowed family; explain rule; QA13, original content, accessible controls and exact resume.

- [x] **M6-09** — Implement G11 Mental Math: Solve generated arithmetic; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Operand range, operations, optional time; integer/rational exact oracle, no division by zero; QA13, original content, accessible controls and exact resume.

- [x] **M6-10** — Implement G12 Target Number: Combine supplied numbers with operators to reach target; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 3–6 operands; expression parser, no eval, search proves at least one solution; QA13, original content, accessible controls and exact resume.

- [x] **M6-11** — Implement G13 Number Recall: Recall digit sequence in order; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Length/exposure, exact ordered compare, accessible nonvisual alternative; QA13, original content, accessible controls and exact resume.

- [x] **M6-12** — Implement G14 Pattern Recall: Recall sequence of shapes; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Length/variety; deterministic sequence, ordered compare; QA13, original content, accessible controls and exact resume.

- [x] **M6-13** — Implement G15 N-Back-style: Judge current symbol equals one n positions prior; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: n=1–3, sequence balanced matches, no scoring before n; d-prime optional only if documented; QA13, original content, accessible controls and exact resume.

- [x] **M6-14** — Implement G16 Sequence Memory: Repeat progressively longer symbol taps; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 2–15 length, exact prefix oracle; pause doesn't expose new clue; QA13, original content, accessible controls and exact resume.

- [x] **M6-15** — Implement G17 Color-Word Interference: Choose ink color not text meaning; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Congruent/incongruent trials, translated words; accessible alternate shape conflict, separate scores; QA13, original content, accessible controls and exact resume.

- [x] **M6-16** — Implement G18 Visual Search: Find target among distractors; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Grid density/similarity, target present count verified; QA13, original content, accessible controls and exact resume.

- [x] **M6-17** — Implement G19 Number Hunt: Tap ordered numbers in shuffled grid; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 3×3 to 7×7, no duplicates; ordered input oracle; QA13, original content, accessible controls and exact resume.

- [x] **M6-18** — Implement G20 Find Difference: Identify changes between original generated patterns; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: 1–8 known mutations; exact regions, alternative text mode; QA13, original content, accessible controls and exact resume.

- [x] **M6-19** — Implement G21 Selective Attention: Respond to defined target, ignore distractors; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Rate and distractor similarity, explicit correct/false alarms; QA13, original content, accessible controls and exact resume.

- [x] **M6-20** — Implement G22 Chess Tactics: Find legal forced tactic from original positions; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Verify legal moves and goal via local licensed engine or exact bounded search; no imported copyrighted puzzles; QA13, original content, accessible controls and exact resume.

- [x] **M6-21** — Implement G23 Sliding Cars: Move vehicles on grid to free target; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: BFS/A* solvability and minimum move count; legal occupancy; QA13, original content, accessible controls and exact resume.

- [x] **M6-22** — Implement G24 Sokoban-style: Push crates onto goals, no pulling; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Original maps; solver proves solution, deadlock-aware generation; QA13, original content, accessible controls and exact resume.

- [x] **M6-23** — Implement G25 Route Planning: Find shortest route with constraints; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Graph size/weights, Dijkstra/A* oracle; ties accepted; QA13, original content, accessible controls and exact resume.

- [x] **M6-24** — Implement G26 Mental Rotation: Choose equivalent rotated shape, not mirror; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Generated asymmetric shapes; canonical rotation equivalence, reject ambiguities; QA13, original content, accessible controls and exact resume.

- [x] **M6-25** — Implement G27 Tangram-style: Arrange pieces into silhouette without overlaps; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Discrete grid rotations/placements; exact cover validation; QA13, original content, accessible controls and exact resume.

- [x] **M6-26** — Implement G28 Connect Paths: Join matching endpoints without overlap; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Generated disjoint paths, rules specify full coverage; unique solver if claimed; QA13, original content, accessible controls and exact resume.

- [x] **M6-27** — Implement G29 Shape Reasoning: Infer missing shape under bounded rule set; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Rule composition, unique among displayed options; no copied Raven items; QA13, original content, accessible controls and exact resume.

- [x] **M6-28** — Implement G30 Mixed Logic Challenge: Series of unseen tasks from verified engines; real UI, tutorial, versioned codec
  - Depends: M5-08.
  - Acceptance: Balanced time, no extra fabricated score; composite records by component and no duplicate XP; QA13, original content, accessible controls and exact resume.

- [x] **M6-29** — M6 integration and expansion gate
  - Depends: M6-01,M6-02,M6-03,M6-04,M6-05–M6-28.
  - Acceptance: All exposed games pass QA13; XP/modes and persistence tested; any deferred games recorded and hidden.

## M7 — Production readiness
Relevant docs: 11,13,14.

- [x] **M7-01** — Run full suite, extended seeds, device lifecycle/airplane/accessibility, performance benchmarks
  - Depends: Declared release scope gate.
  - Acceptance: Commands, device, p95 and failures recorded, no critical blockers.

- [x] **M7-02** — Audit dependencies/licenses, manifest, release logs, backups/import and privacy
  - Depends: M7-01.
  - Acceptance: No internet/ad SDK/secrets; actual data behavior documented.

> Owner decision 2026-12-23 (ADR-007): ReMind ships as a signed APK on GitHub, not on Google Play. M7-03 to M7-05 stay open only in case that changes.

- [ ] **M7-03** — Confirm final brand/package ID, Play requirements, target API, store listing and testing eligibility
  - Depends: M7-02.
  - Acceptance: Owner decision and official recheck; no unsupported claims.

- [ ] **M7-04** — Configure signing securely and build signed release AAB; verify bundle
  - Depends: M7-03.
  - Acceptance: Actual AAB path, bundletool check, release not debuggable, no secrets in repo.

- [ ] **M7-05** — Test release build and complete owner handoff; do not publish
  - Depends: M7-04.
  - Acceptance: Installed artifact tested, release notes, policy checklist and known issues; owner approval required for upload.


## Classic Sudoku polish

- [x] **UX-01** — Add Classic completion cues and difficulty-specific victory effects
  - Acceptance: Correct digit, row, and box completions show distinct cues; the final cue leads into one of five victory effects; board review and reduced motion work on the emulator.

- [x] **UX-02** — Add optional Classic Sudoku completion and victory sound effects
  - Acceptance: One short effect per milestone move or victory. The persisted EN/AR switch starts off. Both effects play offline.

Total tracked tasks: **99**.
