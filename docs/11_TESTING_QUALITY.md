# Test strategy and quality gates
## Test pyramid
Pure JVM engine/unit tests for constraints, solution count, generator seeded results, hint soundness, difficulty, reducer, codec, adaptive math. Property/fuzz tests with reproducible seeds and malformed payloads; independent oracle. Room instrumented tests for transactions, FK, migration, idempotency, import rollback, restore. Compose tests for screen state and controls; Android lifecycle tests rotate/background/process-death (ADB force stop and relaunch) and airplane mode. Manual TalkBack, keyboard, font size, theme, RTL and device test. No network needed in app; dependency download during development allowed.

## Required scenarios
| ID | Expected |
|---|---|
| QA-01 | Clean install with system dark launches Light; choose Dark/System, reboot retains setting |
| QA-02 | New game valid and unique, exact difficulty trace, no main-thread solve |
| QA-03 | Given cannot change; notes toggle; auto-clean atomic; undo/redo exact; redo invalidated on branch |
| QA-04 | Each error policy, cap, continue unranked, restart; no counter rollback or repeated no-op |
| QA-05 | Hint stages accurate, count once, stale hint rejected; unsupported honest; no implicit reveal |
| QA-06 | Force-stop after moves, resume exact committed board/history/notes/counters; timer within checkpoint tolerance |
| QA-07 | Pause/background/rotation/clock shift/reboot; no time counted inactive |
| QA-08 | Complete only valid grid, result/XP/daily once under double taps/retry |
| QA-09 | Daily golden seed across restarts, UTC boundary, past replay no duplicate credit |
| QA-10 | All flows airplane mode, no INTERNET in merged release manifest, no SDK telemetry |
| QA-11 | EN/AR, RTL surrounding fixed LTR board, digit setting, TalkBack, 200% font, landscape |
| QA-12 | Export/import round-trip, corrupt/oversize/unknown schema rejected, reset confirmed, migration preserves data |
| QA-13 | Variant/other games oracle, independent generation validation, reproducible difficulty, state recovery |
| QA-14 | Adaptive thresholds, nulls, replay/assisted ignored, plan restore, honest comparison and labels |
| QA-15 | Signed release artifact, no debug flags/secrets, license list, store declarations match behavior |

## Performance targets (proposed, measure and record actual)
Reference device/emulator: record model, API, RAM and build type. Cold launch p95 ≤2.5s on midrange physical device; tap-to-committed UI p95 ≤100ms excluding slow disk failure; no ANR; classic prevalidated puzzle open ≤500ms p95; on-device generation budget ≤3s classic / ≤8s giant or complex before fallback (measure, tune); animation jank measured with Macrobenchmark where available. 30+ minute game no runaway memory, no unbounded history/cache. Use stable list keys, minimal recomposition, no solving on main thread. CI smoke every change, extended seeded suites scheduled/manual; report failures and timeout count, not only successes.

## Gates
M0 clean `assembleDebug`, unit test and lint; M1 QA01–07 core, QA11 partial; M2 QA01–12 and advanced tiers generation samples, real device test; M3/M4 QA13 each game; M5 QA14; M6 reward/mode tests; M7 full suite and QA15. A gate is PASS only with command outputs and device evidence; SDK unavailable → blocked, never mark pass. Manual scenarios recorded in PROGRESS. Use fixtures independent of production solver. Never weaken assertion to satisfy broken code.
