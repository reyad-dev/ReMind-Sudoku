# Sudoku engine specification
## Representation and constraints
`BoardSpec(size, boxRows, boxCols, regions, extras)` where size 4/6/9/12/16, region map covers N² cells in N regions of N; for classic boxRows×boxCols=N. Cell index row*N+col, 0-based; givens array 0..N; use immutable copies, content equality not Kotlin IntArray reference equality. Candidate bit mask `1 shl (value-1)` using Int for ≤16. `Constraint` provides legality and candidate propagation, and full validation; each variant declares its own supported constraints. Do not apply row/col/box-only uniqueness test to variants.

## Exact solver (separate from human solver)
Validate shape, givens range, region shape, duplicate givens and extra constraints. MRV backtracking with bit masks and deterministic tie break, count up to 2; empty contradiction returns 0, unique returns 1 + solution, multiple returns >=2; cancellation/time budget yields `Indeterminate`, never unique. Seeded RNG only for generation order. A full filled board must pass every constraint. No solution leaked to UI except requested final hint and completion review. Local offline code is not a secrecy boundary; do not claim solutions cryptographically hidden.

## Generation
1. Generate complete valid board with seeded randomized search; deterministic PRNG/version (document algorithm, fixed ordering, golden seeds, no platform-dependent hashCode).
2. Shuffle cell removal order (optional rotational symmetry), tentatively remove clue(s); count solutions limit 2. Restore if not exactly 1; repeat until candidate target. 3. Run independent human solver, record technique trace and difficulty. Accept only exact requested bucket, solution equality, uniqueness, all constraints. 4. Bounded retries and deadline; prevalidated local bank fallback same tier/version, else show unavailable/retry. No downgrade. Use canonical clue fingerprint with SHA-256 and history; exact duplicates avoided; optional symmetry-aware fingerprint for assessment. Curated bank independently generated, not competitor content. All imported/bundled puzzles validated in CI and at trust boundary. Generation separate from UI; cancellable loading, prefetch after completion; avoid unlimited CPU. Track generator version and seed. Cache 3–5 per classic tier after first idle, bounded storage; do not prefetch giant aggressively.

## Human logical solver
State of legal candidates is separate from player notes. Each `Step` includes technique ID/version, premises (units, cells, candidate masks), pattern (candidates that form the technique), eliminations, placements, explanation key/args, before hash. Apply one sound step, revalidate masks, detect contradictions, repeat until solved or stalled. Deterministic technique priority, stable order; no backtracking used to claim human solution. Exact solver is oracle in tests, not hint source. Use stable explanation templates localized in UI; no LLM.

| Tier | Maximum newly required techniques (proposed internal calibration) | Notes |
|---|---|---|
| Fast | Naked/Hidden single | ≤20 placement steps in 9×9 proposed; calibrate |
| Easy | Naked/Hidden single | >20 placement steps or not Fast |
| Medium | Locked candidates, Naked/Hidden pairs | At least one tier technique |
| Hard | Naked/Hidden triples/quads, X-Wing | At least one |
| Expert | Swordfish, XY-Wing, XYZ-Wing | At least one |
| Extreme | Jellyfish, simple coloring, W-Wing | At least one |
| Master | AIC and grouped chains within tested limits | At least one |
| Grandmaster | Advanced forcing chains within explicit proof bounds | At least one |

Difficulty = highest tier in deterministic successful trace (Fast exception), plus weighted effort score `sum(weight[technique])` where tier weights [1,1,3,6,10,16,24,36]; record counts and steps. These are starting design weights, not evidence-backed. Ensure all lower enabled techniques attempted before higher. A trace does not prove minimal possible technique, label as solver-based classification; calibrate against human play tests, version changes, never retroactively overwrite historical rating. Stalled exact-solvable puzzles are not ranked until supported. Giant uses separate size-specific fixtures/thresholds; early Giant tiers restricted to implemented techniques. Never promise all 8 if generation quality fails.

## Hint algorithm
Check wrong entries first using unique solution or conflict policy; show correction option, never silently overwrite. Candidate derivation ignores user notes (display discrepancies only). Tier 1 focus unit, tier 2 identify rule, tier 3 show eliminations/placement explanation, tier 4 apply valid placement or supported elimination via explicit tap. Advanced elimination hints modify notes only after consent; logical solver maintains derived candidates independently, can reconstruct previous steps from board. If no supported step, show honest unavailable and optional separate reveal action marked assisted. Hint sequence ID tied to state hash, invalidated on board mutation. Count request once at first stage; applying a hint is an auditable move. No hint consumption/ads/coins.

## Acceptance tests
- Known unique, multiple, invalid, unsatisfiable, filled, malformed, cancellation and timeout fixtures. Independent reference solver for sampled puzzles, cross-validate full constraints. 100 generated per enabled 9×9 tier in extended CI; 10 per tier in smoke; giant/variant at least 20 per enabled tier in extended run. Log seeds, latency, trace, timeout rate; failures cannot be skipped. If bounded generation fails, test fallback/unavailable explicitly and do not count as valid sample.
- Technique fixture: given candidate board, assert exact placements/eliminations and no valid solution removed; mutated negative examples must not trigger. Each enabled technique needs fixtures, including advanced chain proof replay. Verify each generated trace completes and no contradictions.
- Seed/version golden fixture, undo/redo property tests, note mask constraints, completion exactness, duplicate detection, no generation on main thread, cancellation. See 17 for concrete known puzzle.
