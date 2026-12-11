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

- Unit lane: **391 suites / 1841 tests / 0 failures** (`logs/item10-release.log`).
- `clean build` BUILD SUCCESSFUL in 2m 25s; jar `5,995,707 B`.
- SHA-256 of `dist/schizo-0.1.0.jar`:
  `1B10C6200EFDB102039D6A37278FE4693E81036B740FFEE495C11DEF4438742B`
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
