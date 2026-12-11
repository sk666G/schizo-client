# Schizo 0.1.0 — release notes

Build: `clean build`, pin `ba742689` (branch `merged/latest-hud`).
Minecraft 1.21.11 · Fabric Loader 0.19.5 · Java 21 · ViaFabricPlus `YzQYJEjP`.

## What ships

- The red Masonic loading screen with the pink progress bar, and the `schizo`
  wordmark in brand red in-game (no purple emblem).
- Catalogue contracts for 64 modules (`docs/modules/`), 54 implemented and
  compiled, 10 HELD with reasons in `docs/modules/LABELS.md`.
- New this release: `ThreatRank`, `FarHaul`, `LightOverlay`, `KeybindOverlay`.
- Pure state machines with tests: `DesyncQueue` (DS-01..14), `PhaseMachine` +
  `PhaseProofBook` (PH-01..15).
- Anti-cheat server profiles: `2b2t`, `6b6t`, `Grim`, `NCP`, `Vulcan`, `Auto`
  (host auto-detect on join).
- Perf budgets measured in `HotPathBudgetTest`.

## Evidence

- Unit lane: **398 suites / 1884 tests / 0 failures** (`logs/pb-item7-full.log`).
- `clean build` BUILD SUCCESSFUL in 1m 59s; jar `6,047,219 B`.
- SHA-256 of `dist/schizo-0.1.0.jar`:
  `6331921FD8C1561050751C46B2FC14BB3283F2563066A0331034B2FB466FE270`
- Ping-bypass sidecar: 43 targeted tests green (`logs/pb-item6-client.log`);
  G2 `G2 cycles=10 failures=0`; A2 `minutes=30 keepalives=1801 badFrames=0`.
- `fabric.mod.json` inside the jar reports `id: schizo`, `version: 0.1.0`,
  `license: MIT`, `environment: client`.
- `verifyViaPin`: SHA-256 `D98C7F3E...0FF8248` verified.

## Honest limits

- No live P0/P1 join was possible here (offline account; both targets require
  auth). Every catalogue module is therefore `UNVERIFIED` or `HELD`.
- `PriorityGuard` / `QueueMonitor` wait on the packet-queue consumer; the state
  machines are tested but not yet wired.
- `CrashVaultView` is not implemented.

## Files

- `dist/schizo-0.1.0.jar` + `dist/SHA256SUMS`
- `LICENSE`, `THIRD_PARTY_NOTICES.md`
- `OMEGA_PIN.md`, `OMEGA_LEDGER.md`, `docs/`
