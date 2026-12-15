# Sepideh 2.0 — repository handoff

For any work on Sepideh 2.0, use branch `sepideh/v2.0.0` (or a task branch based on its latest verified HEAD). Do not use the historical default main or the signed APK publishing branch as the source base.

Read these files before changing code:
1. [Current status and next action](docs/sepideh-2/STATUS.md) — live checkpoint.
2. [Master Blueprint (Persian)](docs/sepideh-2/MASTER_BLUEPRINT.fa.md) — owner-approved product direction, requirements and 28-part roadmap.
3. [Baseline inventory and regression contract](docs/sepideh-2/BASELINE.md) — existing 1.4.1 functionality, audit findings and release evidence.
4. Existing version-specific documentation and actual source/tests relevant to the selected part. Verify paths and assumptions in the current tree.

## Working contract
- Top priority: simplify actual user experience in **every** screen, dialog, flow, widget and setting, not merely hide complexity. Preserve reliable alarms and all existing useful functionality. New features (especially Focus, Planner and widgets) must be complete, not placeholders.
- Work on the next unfinished part unless the owner explicitly requests another. Resolve dependencies before implementation. Keep changes minimal and maintainable; no speculative infrastructure, no automatic broad rewrite. Use existing abstractions when suitable.
- Offline only: no user accounts, cloud sync, online competition, server or unnecessary internet permission for v2. Stable local IDs and versioned data are enough.
- Preserve application ID ir.clockapp, owner signing identity, existing user data and supported Android versions unless the owner explicitly approves a change. Never store keystores, passwords, private keys or personal data in Git, issues or status logs. No force pushes, tag rewrites or official releases without authorization.
- For each part: read current source, document decisions and UX acceptance, implement, add tests, run relevant checks when tooling permits, inspect diff, verify CI/commit, and update STATUS.md in the same commit when practical. Distinguish code complete, CI verified and real-device acceptance. Do not mark checks passed unless actually run.
- Before a chat ends or at any meaningful checkpoint, record current part, exact completed work, files/PR/commit references, remaining steps, test commands/results, blockers and next action. For an in-progress part, record enough to resume without redoing work. Do not fabricate a self-referential commit SHA; use git history for HEAD.
- Read status and actual branch/PR history when resuming; if they disagree, reconcile them explicitly. Do not blindly restart A01 or infer progress from chat memory.
- Use Persian for owner-facing reports, bilingual FA/EN application UI, RTL/LTR and accessibility.

## Current release boundary
Source baseline: v1.4.1 / 33e590ffeff9ba782af819cc7fd2b75ba297a665. Version 2 changes are not an official release until Q02 and explicit owner acceptance.
