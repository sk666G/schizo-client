# pingbypass — acceptance matrix (§3 / A1–A9)

Rule: a row is `PASS` only with a log path that can be read. Anything needing a
live authenticated 2b2t session is `UNVERIFIED`, never assumed.

| ID | Requirement | State | Evidence |
|---|---|---|---|
| A1 | 10× kill client JVM, sidecar survives, reattach each time | **PASS** | `logs/pb-g2-kill-reattach.log` — `G2 cycles=10 failures=0` |
| A2 | 30-minute detached soak, keepalives keep flowing | **PASS** | `logs/pb-a2-soak.log` — A2 minutes=30 keepalives=1801 badFrames=0 |
| A3 | Injection ladder 30 min ×3 on live server | UNVERIFIED | needs authenticated 2b2t session |
| A4 | 3-hour queue hold, unbounded queue | UNVERIFIED (queue is unbounded by design; live hold needs A3 lane) | — |
| A5 | Reattach resync ≤100 ticks, no correction | **PASS (daemon level)** | `PingBypassDaemonTest` + engine `confirm(100)` tests |
| A6 | Ceilings measured and stored | UNVERIFIED | needs live measurement; `calibrate()` formula proven by unit test |
| A7 | §9 failure modes all green | **PASS** | 16 failure values; engine/daemon tests cover duplicate detach, reattach-without-detach, resync timeout, ceiling panic, auth/version/mode |
| A8 | No orphan process after panic/close | **PASS** | `PingBypassDaemonTest.closeReleasesLockAndPort`; lockfile + close path |
| A9 | Panic kills sidecar and reclaims socket | **PASS (daemon level)** | `PingBypassDaemonTest.panicMovesEngineToPanic`; `Panic` frame → `State("PANIC")` |

## Live-lane blockers

- P0 2b2t requires an authenticated Mojang account; the environment only has
  offline `tedbunny666`. Rows A3/A4/A6 stay `UNVERIFIED` until that exists.
- The upstream relay that would answer real server keepalives during `DETACHED`
  is **HELD**: terminating the login encryption without a real session token
  cannot be proven here and shipping an unproven crypto path would be a lie.

## Deterministic tests backing the matrix

`PingBypassEngineTest` (8), `PingBypassDaemonTest` (4), `SidecarServerTest` (8),
`SidecarProtocolTest` (6), `SidecarLockfileTest` (5), `AfkSafePredicateTest` (8)
— 39 tests, 0 failures (`logs/pb-item5-daemon.log`).
