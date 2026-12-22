# Implementation contracts (illustrative Kotlin; implement and compile)
Names may change with ADR; invariants may not. Use pure immutable state; types below are not executable project code.
```kotlin
interface GameEngine<P : Any, S : Any, A : Any> {
    val gameId: String
    val codecVersion: Int
    suspend fun generate(request: PuzzleRequest): GenerationResult<P>
    fun initial(puzzle: P, rules: SessionRules): S
    fun reduce(state: S, action: A): ActionResult<S>
    fun outcome(state: S): Outcome
    fun encode(state: S): String
    fun decode(payload: String, version: Int): DecodeResult<S>
}
data class PuzzleRequest(val rulesetId: String, val size: Int,
    val difficultyId: String, val seed: Long, val generatorVersion: Int)
sealed interface GenerationResult<out P> {
    data class Success<P>(val puzzle: P) : GenerationResult<P>
    data class Unavailable(val reason: String) : GenerationResult<Nothing>
}
enum class Outcome { ACTIVE, PAUSED, FAILED, COMPLETED, ABANDONED }
sealed interface SudokuAction {
    data class Place(val cell: Int, val value: Int) : SudokuAction
    data class ToggleNote(val cell: Int, val value: Int) : SudokuAction
    data class Erase(val cell: Int) : SudokuAction
    data object Undo : SudokuAction
    data object Redo : SudokuAction
    data object Pause : SudokuAction
    data object Resume : SudokuAction
}
```
`ActionResult` distinguishes Accepted(new immutable state, optional delta, event), Rejected(reason), NoOp. `DecodeResult` distinguishes valid, unsupported version, invalid. Include `SessionRules` immutable snapshot (mode, check policy, limit nullable, assist toggles, accessibility mode); `Place` cannot mutate given or invalid value; no-op on same; check cell bounds. Extend actions for HintRequest/HintAdvance/HintApply with state hash; ContinuePractice and Restart create explicit transitions. Keep cumulative attempts/correct/mistakes/hints separate from reversible board delta. `GameRegistry` mapping stable GameId to typed definition with serialization checks; unsupported IDs fail safely.

## Repository ports
`observeSession(id): Flow<Session?>`, `createSession(request, rules)`, `commitAction(id, expectedRevision, result)`, `finalize(id, expectedRevision)`, `getOrCreateDaily(date, version)`, `observeResults(filter)`, `export`, `validateImport`, `replaceImport`, `reset`. Implement optimistic concurrency revision check plus single writer; transaction atomic. Never accept arbitrary completion from UI. `Clock` exposes `elapsedMillis`, `utcNow`; `RandomSource` explicit version and seed; `PuzzleBank` lookup by ruleset/tier/version; `DifficultyClassifier` outputs trace or stalled. `ExactSolver.countSolutions(board, limit=2)` typed result Unique/None/Multiple/Indeterminate. `HintProvider.next(board, stateHash)` returns proof or unsupported.

## Known 9×9 fixture (standard example supplied as test data; uniqueness cross-checked with a separate packaging-time Python solver; independently test Android implementation)
Puzzle:
```text
530070000
600195000
098000060
800060003
400803001
700020006
060000280
000419005
000080079
```
Expected solution:
```text
534678912
672195348
198342567
859761423
426853791
713924856
961537284
287419635
345286179
```
Fixture checks: givens match; no duplicate; exact solver unique, solution equal; `r5c5` (1-based) = 5 is naked single (zero-based index 40), note mask only bit 4. Empty 9×9 must yield multiple (cap 2); duplicate given mutate first row cell 2 to 5 (zero-based index 1), invalid. Unsatisfiable without initial duplicate: set r1c3=1 (packaging-time Python oracle returned zero solutions; independently test Android implementation). Time limit forced zero returns Indeterminate, not Unique. Add generated property fixtures, advanced strategy patterns and negative cases.

## State machine invariants
`NEW → ACTIVE ↔ PAUSED → COMPLETED/FAILED/ABANDONED`; FAILED → ACTIVE only via continue-practice flag; restart creates new session ID; terminal completed immutable. On background, active becomes paused and time checkpointed; resume explicitly or on restore only when visible. Result finalization idempotent. For undo, delta contains before/after cell+notes and auto-clean affected cells; history cursor bounds; no counter rollback. For daily credit uniqueness key date+challengeVersion; reward key puzzle/mode rule version. Test concurrent double finalization and old revision rejection.
