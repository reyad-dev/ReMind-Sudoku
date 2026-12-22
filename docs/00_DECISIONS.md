# Decisions and open questions
| Topic | Default decision | Status / revisit |
|---|---|---|
| Platform | Native Android only; Kotlin Compose | Baseline |
| App name | ReMind (Arabic: ريمايند) | Owner decision 2026-12-22, ADR-003; store/trademark availability unverified |
| Package ID | `com.reyad.remind` | Provisional; confirm ownership before Play release |
| Themes | Light on first run; Light/Dark/System in settings | Confirmed user requirement |
| Design | Indigo/teal neutral, Tajawal Arabic if bundled legally, system Latin | Proposed; approve at M1 visual review |
| Languages | Device locale if Arabic, otherwise English; explicit switch | Proposed; both required |
| Network | No INTERNET in merged release manifest, no cloud | Baseline |
| Business model | Free, no ads, no subscription, no IAP | Baseline from prior scope; revisit only explicitly |
| Min SDK | 26 (Android 8) proposed | Validate compatibility and device reach |
| Target SDK | At least API 36 at planning date; recheck Play at release | Verify official current rule/toolchain |
| Difficulty | 8 named classic bands; Giant is a board format | Custom scale, not exact competitor internal scale |
| Error limit | Classic default 3; customizable 1/3/5/unlimited | Proposed |
| Progress | Local profile, no medical/IQ scoring | Required |
| Data backup | Manual export/import via SAF; automatic OS backup disabled by default | Proposed privacy-first |
| Notifications | None for launch; future optional local only | Deferred |
| Release | Local debug APK, then signed AAB only after approval | Required |

Open decisions that do not block M0: final logo, final palette, package ID before Play, whether app icon uses abstract brain or grid. Use temporary text/vector mark; never use Easybrain brand. Confirm public listing and signing independently. No exact competitor levels/database available. No Vercel, server, AI API or login needed.
