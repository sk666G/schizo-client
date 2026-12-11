# Label audit — §12

Rule: a label may only be raised to `VERIFIED` with a **read log or test artifact**
that proves the claim. Source inspection alone never upgrades a label. Joins that
need Mojang auth are `UNVERIFIED` because the only account available in this
environment is offline `tedbunny666`.

## Counts (64 catalogue modules)

| Label | Count | Meaning |
|---|---:|---|
| VERIFIED | 0 | No live P0/P1 join has been recorded in this environment. |
| DEGRADED | 0 | No module has a live log showing partial function. |
| HELD | 10 | Not implemented; contract exists with the blocking reason. |
| UNVERIFIED | 54 | Implemented and compiled; not yet exercised on a live server. |

## HELD reasons

| Module | Reason |
|---|---|
| PhaseDrill | Needs a human-driven phase run against the live target; cannot be automated without an authenticated P0 account. |
| TrustResetWatch | Needs live server-side trust-reset observation. |
| ExitScan | Needs live multi-connection harness. |
| SeedBook | Needs real server seeds from live runs. |
| PriorityGuard | Requires the packet queue consumer to land first (item 7); no queue is wired yet. |
| QueueMonitor | Same dependency on the packet queue consumer. |
| ChatSanitiser | No live chat lane; offline server has no other players. |
| RuleWatcher | Needs a real server rule feed. |
| RejoinBudget | Needs live disconnect/kick cycles on the target. |
| CrashVaultView | Not implemented; no crash-vault data source exists on this branch. |

## Evidence rule for future upgrades

1. Run the module on the named tier with `latest.log` captured.
2. Copy the log under `build/test-logs/live/` with a name that includes the pin.
3. Only then change `catalogue-map.json` status and this table.

Pin: `ba742689` · branch `merged/latest-hud` · unit lane: 390 suites / 1839 tests
(item5 run, log `build/test-logs/unit/item5-full.log`).
