# OMEGA_LEDGER

`| claim | PROVEN / GUESSED | log path | date |`

| Claim | State | Evidence | Date |
|---|---|---|---|
| Item 0 prune written | PROVEN | `OMEGA_PRUNE.md` (176→139 rule units, 74 modules kept) | 2026-12-11 |
| Pin recorded, Via SHA-256 matches vendored jar | PROVEN | `OMEGA_PIN.md`; `gradlew verifyViaPin` log | 2026-12-11 |
| Vendored Via jar present and byte-identical to cache | PROVEN | `libs/viafabricplus-YzQYJEjP.jar` 26,546,161 B, SHA-256 `D98C7F3E…8248` | 2026-12-11 |
| Unit lane green on pin | PROVEN | `build/test-logs/unit/item2-unit.log` | 2026-12-11 |
| Client boots to title with Via loaded | PROVEN | local run screenshots + `latest.log` | 2026-12-11 |
| Client joins a world (LAN/localhost) | PROVEN | server log `tedbunny666 joined the game`; RCON `list` | 2026-12-11 |
| P0 (2b2t) reachable at down-straddle | UNVERIFIED | no P0 account; queue 1.5-2 days | — |
| P1 (6b6t) reachable native | UNVERIFIED | offline account, server requires Mojang auth | — |
| DS-01..DS-14 each have a passing test | PROVEN | 14 tests: `DesyncQueueTest` (8) + `DesyncQueueLifecycleTest` (6); `build/test-logs/unit/item3-ds.log` | 2026-12-11 |
| PH-01..PH-15 each have a passing test | PROVEN | 15 tests: `PhaseMachineTest` (8) + `PhaseGateTest` (7), BUILD SUCCESSFUL 16s; `build/test-logs/unit/item4-phase.log` | 2026-12-11 |
| 64 catalogue modules contracted | PROVEN | `docs/modules/CATALOGUE.md` + 64 `docs/modules/<name>/BYPASS.md`; 10 HELD documented | 2026-12-11 |
| Four new catalogue modules compile + registered | PROVEN | `ThreatRank`, `FarHaul`, `LightOverlay`, `KeybindOverlay` registered; `compileJava` EXIT=0 | 2026-12-11 |
| Unit lane green after module additions | PROVEN | 390 suites / 1839 tests / 0 failures; `build/test-logs/unit/item5b-full.log` | 2026-12-11 |
| Perf budgets hold | PROVEN | `HotPathBudgetTest`: 200k queue churn 0.054 s, proof book 0.043 s | 2026-12-11 |
| Via pin enforced by build | PROVEN | `gradlew verifyViaPin` -> `ViaFabricPlus pin OK` + SHA-256 line, BUILD SUCCESSFUL 12s | 2026-12-11 |
| Licensing closure | PROVEN | `LICENSE` (MIT) + `THIRD_PARTY_NOTICES.md` + `"license": "MIT"` in fabric.mod.json | 2026-12-11 |
| Labels audited | PROVEN | `docs/modules/LABELS.md`: 0 VERIFIED, 0 DEGRADED, 10 HELD, 54 UNVERIFIED | 2026-12-11 |
| Release build + artifact hashed | PROVEN | `clean build` 1m59s; 398 suites / 1884 tests / 0 failures; jar 6,047,219 B; SHA-256 `6331921F...FE270`; `dist/SHA256SUMS` | 2026-12-11 |
| G2 sidecar survives client JVM kill | PROVEN | `logs/pb-g2-kill-reattach.log`: cycles 1-10 `PROBE_READY`, `G2 cycles=10 failures=0` | 2026-12-11 |
| A2 30-min detached soak | PROVEN | `logs/pb-a2-soak.log`: `A2 minutes=30 keepalives=1801 badFrames=0`, reattach -> ATTACHED | 2026-12-11 |
| Phase proofs per class, pin-stamped | UNVERIFIED | no live proof export yet | — |
