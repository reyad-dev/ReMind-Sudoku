# Implementation state
- Current milestone: M1 (in progress); M0 gate passed on an emulator.
- Next task: M1-06.
- Last verified state: M1-05, 2026-12-22. M0 and M1-01 to M1-05 are uncommitted; the owner wants them pushed before closing the session.
- Last successful build: 2026-12-22, debug.
- Test evidence: 85 JVM tests and 4 device tests (last run at M0) pass; details in the session log.
- APK/AAB: debug APK at app/build/outputs/apk/debug/app-debug.apk (0.1.0, about 13 MB); no AAB.
- Toolchain: machine inspected (M0-01); versions pinned in gradle/libs.versions.toml (M0-02, ADR-004).

## Session log (append, do not erase history)
| Date | Task | Status | Changed files | Command and actual result | Remaining blocker |
|---|---|---|---|---|---|
| 2026-12-22 | Documentation handoff | Ready | Markdown kit | ZIP integrity checked at packaging; Android code not built | Need local SDK/toolchain |
| 2026-12-22 | M0-01 Preflight | Done | PROGRESS, TASKS, README, START_HERE, docs 00/10/12/13 (rename) | Read-only version checks of Git, JDK, SDK, ADB, emulator; results below | None for M0-02; open items below |
| 2026-12-22 | Repository and public README | Done | README, docs/DEVELOPMENT_KIT, .gitignore, .gitattributes | Owner approved a public GitHub repository under reyad-dev; previous README moved to docs/DEVELOPMENT_KIT.md | No license chosen yet (owner decision) |
| 2026-12-22 | M0-02 Toolchain | Done | gradle/libs.versions.toml, PROGRESS, TASKS, docs/00 | Probe with Compose, Hilt, Room, KSP and serialization: `gradle :engine:build :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` gave BUILD SUCCESSFUL; 1 test, 0 failures; lint 0 errors, 6 newer-version warnings; debug APK produced (probe only, not the app) | None |
| 2026-12-22 | M0-03 Scaffold and wrapper | Done | settings/build files, gradle.properties, gradlew, gradle/wrapper | `gradlew --version` = 9.7.0; `gradlew projects` lists all modules; distribution and wrapper jar SHA-256 match the official values | None |
| 2026-12-22 | M0-04 Modules | Done | app, core/model, core/game-api, core/designsystem, core/data, engine/sudoku | All modules compile; engine is a JVM module and a test confirms Android/Compose classes are unreachable | None |
| 2026-12-22 | M0-05 App shell | Done | app, core/data, core/designsystem | Clean install with system dark opened Light; Dark survived force-stop and relaunch; System followed the device; only Play and Settings tabs exist | Light launch window, see below |
| 2026-12-22 | M0-06 Tests, lint, CI | Done | test sources, .github/workflows/android.yml | `gradlew test lintDebug assembleDebug connectedDebugAndroidTest`: BUILD SUCCESSFUL, 12 JVM tests and 4 device tests, 0 failures; lint 0 errors, 7 newer-version warnings | Workflow has not run on GitHub yet |
| 2026-12-22 | M0-07 Debug APK | Done | none | APK installed and launched on emulator Medium_Phone_API_37.0 (API 37, x86_64); crash buffer empty; screenshots reviewed in English/Arabic, Light/Dark and 200% font | Emulator only, no physical device |
| 2026-12-22 | M1-01 Board model | Done | engine/sudoku: BoardSpec, CandidateMask, Grid | `gradlew test lintDebug assembleDebug`: BUILD SUCCESSFUL; 31 JVM tests, 0 failures (20 in the engine). Wrong size, out-of-range and duplicate givens rejected; conflicts and candidates match an independent check on 200 seeded grids, 4×4 to 16×16. Device tests not rerun: the app does not use this code yet | Extra constraints wait for M3 variants |
| 2026-12-22 | M1-02 Exact solver | Done | engine/sudoku ExactSolver; core/game-api SeededRandom (SplitMix64) | `gradlew test lintDebug assembleDebug`: BUILD SUCCESSFUL; 46 JVM tests, 0 failures. Unique, multiple, invalid and unsatisfiable fixtures pass; 240 seeded boards (4×4, 6×6, 9×9) match an independent Algorithm X solver: 104 unique, 76 multiple, 60 none. Timeout and cancellation return Indeterminate. Device tests not rerun: the app does not use this code yet | 12×12 and 16×16 solving not tested; due in M2-04 and M3-08 |
| 2026-12-22 | M1-03 Puzzle generator | Done | engine/sudoku PuzzleGenerator (version 1) | `gradlew test lintDebug assembleDebug`: BUILD SUCCESSFUL; 58 JVM tests, 0 failures. Golden seed 20261222 pinned and checked with a separate Python solver; 40 seeds and every intermediate board of one removal path confirmed unique by Algorithm X; work stays off the calling thread; timeout gives Unavailable. 100 seeds at 9×9 on the development PC: p50 7 ms, p95 22 ms, max 154 ms, 22–27 clues. Device tests not rerun: the app does not use this code yet | No difficulty rating until M1-08; clue fingerprint still to add for M1-08/M1-13; not timed on a phone |
| 2026-12-22 | M1-04 Logical steps and singles | Done | engine/sudoku: CandidateBoard, Step, Technique, LogicalSolver | `gradlew test lintDebug assembleDebug`: BUILD SUCCESSFUL; 76 JVM tests, 0 failures; lint 0 errors, 7 warnings. Naked and hidden single have positive and negative fixtures; altered, stale and reordered steps are rejected. On 90 generated puzzles (4×4, 6×6, 9×9) every step agrees with the Algorithm X solution and singles stop exactly where a separate fixpoint does: 64 solved, 26 stalled. State hash matches a separate Python calculation. Device tests not rerun: the app does not use this code yet | Stalled puzzles need M1-05 to M1-07 |
| 2026-12-22 | M1-05 Locked candidates and pairs | Done | engine/sudoku: LockedCandidates, Subsets; Step gained a pattern field (docs/04 updated) | `gradlew test lintDebug assembleDebug`: BUILD SUCCESSFUL; 85 JVM tests, 0 failures; lint 0 errors, 7 warnings. Exact elimination, near-miss and altered-step fixtures pass. On 80 boards (6×6, 9×9; 27 with several solutions) no step removed a solution listed by Algorithm X (up to 200 per board), and a separate search found the same patterns present or absent on every board of every trace. 38 of the 53 unique boards solved. Device tests not rerun: the app does not use this code yet | Naked and hidden pairs came up only 10 times each in those traces |

## M0-01 preflight results (2026-12-22)
| Item | Actual result |
|---|---|
| OS / hardware | Windows 11 Pro 10.0.26300; sufficient RAM and disk; long paths enabled |
| Workspace | Documentation only; no Gradle project or source code |
| Git | 2.54.0.windows.1. The project has no repository of its own: Git resolves to a repository rooted at the whole C: drive (branch master, no commits, no remote) |
| JDK | JAVA_HOME = Microsoft OpenJDK 17.0.20.1; Android Studio bundled JBR 25.0.3 |
| Android Studio | 2026.2.1 (build 262.9437.185) |
| SDK | Present at %LOCALAPPDATA%/Android/Sdk; platforms 35 and 37.0; build-tools 34.0.0, 35.0.0, 36.0.0; android-sdk-license file present |
| ADB | 1.0.41 (37.0.1-15733141); runs by full path; no device attached |
| Emulator | 37.2.12.0; WHPX acceleration usable; AVDs: Medium_Phone_API_37.0, Pixel_10 (listed, not booted) |
| Gradle | No global install; cached wrapper distributions 8.9 and 8.11.1 |

Open items:
- Git: resolved 2026-12-22 with a dedicated repository in the project folder (owner approved). The unrelated drive-level repository was left untouched.
- ANDROID_HOME and ANDROID_SDK_ROOT unset, and adb not on PATH: use a git-ignored `local.properties` and the full adb path.
- Platform 36 is not needed: M0-02 selected compile SDK 37.0, which is installed. SDK cmdline-tools are not installed and not needed so far.

## M0 notes for later tasks
- The launch window is always light, so users who chose Dark see a light screen until content appears. Review in M1-19.
- Cold launch was 3.4–4.0 s for the debug build on the emulator. This is not a performance result; measure against docs/11 on a physical device.
- DataStore tests run on Android because the Android artifact cannot replace an existing file on a Windows JVM.
- The home screen says the build has no puzzles. M1-16 replaces that text.
- Release manifest checked: no INTERNET permission. The only permission is the app-private one added by AndroidX.

## Gate record
| Milestone | Status | Evidence |
|---|---|---|
| M0 | Passed (emulator) | Clean unit tests, lint, assembleDebug and launch on API 37 |
| M1 | In progress | M1-01 to M1-05 done |
| M2–M7 | Not started | — |

## Decision log
| ID | Decision | Reason | Owner approval / status |
|---|---|---|---|
| ADR-001 | Kotlin + Compose, offline | Android-first and no operating costs | Proposed implementation baseline |
| ADR-002 | Light default, Dark/System optional | Explicit user preference | Confirmed requirement |
| ADR-003 | App name ReMind (Arabic: ريمايند); provisional package ID `com.reyad.remind`; backup header `remind-backup` | Owner chose the name; identifiers follow it before any code exists | Name confirmed by owner 2026-12-22; package ID provisional until Play release |
| ADR-004 | Gradle 9.7.0, AGP 9.3.1, Kotlin 2.4.21, KSP 2.3.16, Hilt 2.61, Compose BOM 2026.09.00, JDK 17, compile/target SDK 37, min SDK 26; the rest in gradle/libs.versions.toml | Newest stable set found that builds together; details below | Technical baseline, 2026-12-22 |

### ADR-004 details
- Hilt 2.61 fails on Kotlin 2.5.0 metadata (it supports up to 2.4.0), so Kotlin stays on 2.4.21.
- The Kotlin compatibility table lists Gradle up to 9.7.0 and AGP up to 9.3.1 as fully supported for Kotlin 2.4.21.
- AGP 9.3 requires Gradle 9.5.0+, JDK 17 and build-tools 36.0.0, and supports up to API 37.
- Compose BOM 2026.11.01 and 2026.12.00 require compile SDK 37.1. BOM 2026.09.00 works with the installed 37.0.
- Gradle 9.7.0 bin distribution SHA-256, matched against the official checksum: `84fbba45c7f4c64abc77460e1c00f541e9f960e3c7ed2538f1ede19eacd873ae`.
- AGP 9 has built-in Kotlin support: do not apply the `kotlin-android` plugin in Android modules.
- Revisit when Hilt supports Kotlin 2.5. Upgrade the set together, never one version alone.
- Sources: developer.android.com AGP 9.3 release notes and target API page; kotlinlang.org Gradle configuration page; AndroidX AAR metadata.

When resuming: inspect actual git/workspace rather than trusting this log alone. Mark blocked tasks with reason and a concrete recovery step; leave checkbox unchecked. Record test evidence and device/API. Never fabricate results.
