# Decisions and open questions
| Topic | Default decision | Status / revisit |
|---|---|---|
| Platform | Native Android only; Kotlin Compose | Baseline |
| App name | ReMind (Arabic: ريمايند) | Owner decision 2026-12-22, ADR-003; store/trademark availability unverified |
| Package ID | `com.reyad.remind` | Used by the public GitHub release 0.1.0, so it must not change (ADR-007) |
| Themes | Light on first run; Light/Dark/System in settings | Confirmed user requirement |
| Design | Petrol/saffron cell identity; Tajawal (OFL, bundled) for Arabic and Latin | Accepted by owner 2026-12-23, ADR-005 and ADR-006 |
| Languages | Arabic on first run; Arabic/English/Device in settings | Owner asked for Arabic 2026-12-23, ADR-006 |
| Network | No INTERNET in merged release manifest, no cloud | Baseline |
| Business model | Free, no ads, no subscription, no IAP | Baseline from prior scope; revisit only explicitly |
| Min SDK | 26 (Android 8) | Verified against selected libraries, ADR-004 |
| Target SDK | API 37 (compile SDK 37.0) | ADR-004; Play currently requires 36+; recheck at release |
| Difficulty | 8 named classic bands; Giant is a board format | Custom scale, not exact competitor internal scale |
| Error limit | Classic default 3; customizable 1/3/5/unlimited | Proposed |
| Progress | Local profile, no medical/IQ scoring | Required |
| Data backup | Manual export/import via SAF; automatic OS backup disabled by default | Proposed privacy-first |
| Notifications | None for launch; future optional local only | Deferred |
| Release | Local debug APK, then signed AAB only after approval | Required |

Open decisions that do not block M0: final logo, final palette, package ID before Play, whether app icon uses abstract brain or grid. Use temporary text/vector mark; never use Easybrain brand. Confirm public listing and signing independently. No exact competitor levels/database available. No Vercel, server, AI API or login needed.

## ADR-008 · Guided Sudoku hints (2026-12-24)
Show the focus area, the rule and the result in three separate views. The third view offers a separate Apply action. The engine rejects early application of logical hints. The guide may be closed at any point. This preserves the four interactions described in docs/04 while letting players act manually.

## ADR-009 · Bundled puzzles for Medium, Hard and Expert (2026-12-24)
Only about 1 in 180 generated boards is rated Hard, so a search of 200 boards often took many seconds and failed about one time in three. These three tiers now draw from 200 bundled puzzles (`BundledPuzzleBank`, version 1001), rearranged by digit, row, column and transpose, then solved and rated again on the device. Fast and Easy are still generated. Tests prove uniqueness and tier for every entry and for 300 rearranged draws. No tier is ever substituted for another.

## ADR-010 · Classic Sudoku completion feedback (2026-12-26)
Accepted board changes can trigger a brief visual cue for a correctly completed digit, row or box. The last move plays its cue before the result opens. All five available difficulties have distinct victory artwork and motion. These are transient presentation effects. The timer and result are committed by the existing game flow as soon as the final move is accepted. Motion follows the system animation scale.

## ADR-011 · Optional Classic Sudoku sound effects (2026-12-27)
The completion cue and victory result each have a short, bundled sound effect. A move that completes several milestones plays one effect. The final move plays the victory effect as the result opens. The Sound effects preference starts off and persists locally. There is no music track.
