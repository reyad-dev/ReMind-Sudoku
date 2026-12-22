# Agent workflows and reusable prompts
## Resume prompt
Read AGENTS.md, PROGRESS.md, TASKS.md. Inspect actual git status and build state. Find earliest unblocked unchecked task. Read relevant spec and custom skill. Implement, test and record evidence. Continue dependency order until next gate or genuine blocker. Never overwrite user changes, mark unchecked task done without actual evidence, or generate planning documents instead of code. Report in Egyptian Arabic.

## UI/UX review prompt
Use `.agents/skills/compose-ui-ux/SKILL.md` and docs/08,09,16. Inspect actual running screenshots or Compose previews, both themes and Arabic/English. Confirm light initial on dark system, check actual board interaction, semantic labels, 200% font, small screen/tablet, no clipping, no fake stats. Fix issues and run tests. If no emulator/device, report that visual runtime review is blocked, do not claim pass.

## Engine audit prompt
Use puzzle-engine skill and docs/04,05,17. Verify exact solver independently, candidate trace soundness, unique generation, cancellation/timeout and deterministic seeds; run sample suite per enabled tier. Check error/undo/hint counter rules and state codec. Fix actual failures; no difficulty fallback to another tier. Report failing seed and trace, timings and sample size.

## Release review prompt
Use quality-release skill and docs/11,13,14. Run tests/lint/release build, inspect merged manifest for network/permissions, dependency licenses, migration and export, signed build configuration without exposing secrets. Verify actual APK/AAB exists. Do not publish. Record remaining blockers and exact paths.

## Official optional skills
Android has official agent skills; inspect `https://developer.android.com/tools/agents/android-skills` and your agent's discovery rules. If Android CLI installed, `android skills list` then `android skills add <verified-skill-name>` as supported. Review downloaded instructions and license, record version. No third-party skills preinstalled by this ZIP. `.agents/skills` discovery varies by tool; explicitly read SKILL.md if unsupported. No Vercel/web-specific skill required because this is native offline Android.
