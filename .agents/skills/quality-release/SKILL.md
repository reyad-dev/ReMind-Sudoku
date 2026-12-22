---
name: quality-release
description: Run Android quality gates, privacy/security review, tests and local release builds.
---
# quality-release
Read docs/11,13,14,12. Run unit, lint, instrumented tests where device available, inspect actual artifacts and merged manifest, no network/ad SDK. Check migrations, export bounds and rollback, accessibility and actual device. Never disable failing tests or claim build without evidence. Do not publish or expose signing credentials. Update PROGRESS and TASKS.

Resolve paths from project root (three directories up from this skill directory). Follow AGENTS.md and TASKS.md. If auto-discovery is unavailable, read manually. This is a project-authored skill, not an official external skill.
