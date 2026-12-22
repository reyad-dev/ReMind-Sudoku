# Local persistence & data contract
Room is canonical durable state; DataStore Preferences for settings. Use UUID strings for IDs, integer UTC epoch millis, duration elapsed monotonic time (never wall-clock delta), stable enum string IDs, versioned JSON payload via Kotlin serialization. Persist snapshot/diff in transaction; validate on restore/import; no destructive migration.

| Table | Fields (primary / indexes / constraints) |
|---|---|
| puzzle | id PK, gameId, rulesetId, size, difficultyId, generatorVersion, difficultyVersion, seed, fingerprint unique with game/ruleset, givensPayload, solutionPayload, traceMeta, createdAt |
| session | id PK, puzzleId FK, gameId, modeId, status, rulesSnapshotJson, stateJson, codecVersion, revision, activeMs, activeCheckpointAt, mistakes, hintRequests, attempts, correctAttempts, assisted, continuedAfterFail, createdAt, updatedAt, finishedAt; index status/game, puzzleId |
| active_slot | slotKey PK (gameId/mode/size), sessionId FK unique; one active per slot |
| move | sessionId + sequence PK, before/after delta JSON, actionType, applied, createdAt; session historyCursor in state, truncate redo branch on new action |
| result | sessionId PK/FK, puzzleId, cohortKey, completed, ranked, activeMs, attempts, correct, hints, mistakes, assisted, scoringVersion, finishedAt; index cohort/date |
| daily | utcDate + challengeVersion PK, puzzleId, creditedSessionId nullable unique, completedAt; stable date/version policy |
| mastery | gameId + skillId + scoringVersion PK, qualifiedDistinctCount, stage, nextReviewAt, lastPracticedAt |
| adaptive_state | cohortKey PK, tier, windowPayload, algorithmVersion, lastProcessedSessionId, revision |
| adaptive_event | sessionId + algorithmVersion PK, cohortKey, reason, processedAt (dedupe) |
| training_plan | id PK, localDate, durationMin, plannerVersion, stateJson, status, createdAt |
| assessment_item | assessmentId + itemIndex PK, reservedFingerprint, cohortKey, baseline/followup, sessionId nullable unique, status |
| reward | rewardKey PK, sessionId, xp, ruleVersion, createdAt (idempotent) |
| achievement | achievementId PK, unlockedAt, ruleVersion |

Foreign keys enforce ownership; delete all in dependency order/transaction or cascade audited; no dangling result. Active slots reconciled on restore. Use Room migration tests for each version; export schema JSON to Git. Snapshot state: board values, notes, history cursor, phase, hint state/hash, selected cell optional, locked settings, mistakes/attempts counters, elapsed ms. Never rely on SavedStateHandle for durable data. Store delta for each move (including auto-clean peer notes). Finish in same transaction as result/daily credit/reward where enabled; training updates idempotent via event table. Unique constraints + transaction prevent double credit on process death/double tap. Result can be recreated only from validated completed state, not UI button.

## Timing
Inject elapsedRealtime and wallClock. Start active anchor on visible/resumed game; checkpoint elapsed at each committed move and periodic ~5 seconds and on pause/background. Stop on dialog pause, finish/fail or background. Restore only committed accumulated time, no counting wall-clock gap; at most last checkpoint interval lost on abrupt kill (documented tolerance). Handle reboot (new monotonic anchor). Never count generation/loading. Daily UTC date from injected wall clock; if user changes clock, local daily can be replayed but idempotency by date/version; no claim of tamper-proof ranking.

## Export/import and reset
Manual Storage Access Framework JSON (or versioned ZIP with bounded one manifest and JSON), explicit user action; no storage-wide permission. Header format `remind-backup`, schemaVersion, exportedAt, appVersion, checksum SHA-256 canonical payload (integrity only, not authentication), records incl settings, all local state; exclude temporary cache and secrets. Warn unencrypted file can expose history. Cap input 20 MiB proposed, record count/size and nesting limits, strict allowed game/codec versions, shape/range/enum/FK checks, validate puzzle uniqueness with bounded work, duplicate IDs rejected. Import into validated staging, show summary, confirm replace (not merge initially), atomic transaction for Room; settings staged with recovery marker until DataStore success. On failure preserve previous data; tested interruption and rollback; no automatic arbitrary file execution. Reset confirmation, then clear DB + prefs with recovery marker, no silent retain; theme returns Light. OS auto backup disabled initially; review Android dataExtractionRules including device transfer. No claim that already exported user file is deleted.
