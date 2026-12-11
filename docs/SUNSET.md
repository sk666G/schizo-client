# Sunset and orphan policy — §13

## Decision

The release contract is the **64 catalogue modules** (`docs/modules/CATALOGUE.md`).
Everything else registered in `ModuleRegistry` (108 modules on top of the 64) is
**non-contract**: it stays compiled, default-off, labelled `UNVERIFIED`, and is a
sunset candidate if it fails a future release gate.

## Orphan audit (this pin)

- Four modules existed in the tree without registration on this branch and were
  wired in item 5: `Trigger`, `ThreatRank`, `FarHaul`, `LightOverlay`,
  `KeybindOverlay` (HUD registry).
- `PhaseDrill`, `TrustResetWatch`, `ExitScan`, `SeedBook`, `PriorityGuard`,
  `QueueMonitor`, `ChatSanitiser`, `RuleWatcher`, `RejoinBudget`,
  `CrashVaultView` have contracts but no implementation: HELD with reasons in
  `docs/modules/LABELS.md`.
- No module is deleted in this release. Deleting non-contract modules before a
  working P0 live lane exists would remove capability nobody has measured.

## Sunset rules for the next release

1. A non-contract module that crashes, spams packets, or fails a live lane twice
   is removed from `ModuleRegistry` and moved to `modules/sunset/` (unregistered).
2. A HELD catalogue module with no consumer dependency (PhaseDrill, ExitScan,
   SeedBook) is implemented before any non-contract module is restored.
3. Removing a module also removes its settings from shipped presets in the same
   change; preset keys for absent modules are ignored by design.
