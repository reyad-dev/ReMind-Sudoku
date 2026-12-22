# Roadmap and release gates
| Gate | Outcome | Depends | Release evidence |
|---|---|---|---|
| M0 foundation | Runnable shell and verified toolchain | — | debug APK, unit/lint, actual commands |
| M1 classic core | Fully playable original 9×9 Fast–Expert and Zen | M0 | real play, resume, themes, fixtures |
| M2 classic complete | All verified advanced tiers, Giant, daily/stats/settings/export | M1 | full QA01–12, generator samples, device |
| M3 academy + variants | Rule-specific engines and lessons | M2 | QA13 per variant, no unsupported difficulty |
| M4 games | G01–G06 | M2 (M3 may be parallel after contracts stable) | each engine gate, no placeholder |
| M5 adaptive | Baseline, plans, reports, reassessment | M4 | QA14; local, clear labels |
| M6 extended | rewards/modes and G07–G30 incrementally | M5 | each game + mode tested, staged releases |
| M7 production | signed AAB, policies, full quality | selected release gates | QA15, owner approval |

M2 can be shipped first as a stand-alone local Sudoku build; M7 can run against a declared M2 release scope then repeat for later versions. No deadline promises. Estimate only after M0 toolchain and M1 engine profiling. Advanced tiers and variants are high-risk algorithm work: use verified bank and narrow supported tiers until sound implementation. Never expose unsupported features to satisfy a calendar.

## Definition of done
Code + tests + actual passing results + UI review where applicable + docs updated + no regression + task checked + artifact path verified if produced. For each gate record scope, known issues, version, device and evidence. Release blockers: invalid puzzles/hints, progress loss, privacy leakage, critical accessibility, crash, unsupported marketed features, inaccurate score claims. Optional features can be deferred transparently with product owner approval.
