# Release checklist — §17 done gate

Run from the pin worktree (`merged/latest-hud`).

- [x] Pin recorded and enforced (`OMEGA_PIN.md`, `verifyViaPin` in `check`).
- [x] `clean build` green (tests included) — see `logs/item10-release.log`.
- [x] Unit lane counts recorded in `RELEASE_NOTES.md`.
- [x] Catalogue contracts: 64 modules in `docs/modules/CATALOGUE.md`.
- [x] Labels: `docs/modules/LABELS.md` (0 VERIFIED / 0 DEGRADED / 10 HELD / 54 UNVERIFIED).
- [x] Licensing: `LICENSE`, `THIRD_PARTY_NOTICES.md`, `fabric.mod.json` license field.
- [x] Perf budgets measured (`HotPathBudgetTest`).
- [x] Sunset policy: `docs/SUNSET.md`.
- [ ] Live P0 (2b2t) and P1 (6b6t) joins — blocked on authenticated accounts.
- [ ] Packet-pipeline consumer for `DesyncQueue`/`PhaseMachine` — HELD items.
