# pingbypass — OMEGA PING BYPASS contract

Status: **IN PROGRESS** — G1 green, G2 green (10/10 kill cycles), G3 predicate
green and gate wired; live-server proof still `UNVERIFIED`.

## Gates

| Gate | Requirement | State | Evidence |
|---|---|---|---|
| G1 | DS-01..DS-14 green | **green** | `build/test-logs/unit/item3-ds.log` (14 tests) |
| G2 | Sidecar survives `kill -9` on the JVM | **green** | `logs/pb-g2-kill-reattach.log` — `G2 cycles=10 failures=0` |
| G3 | AFK-safe predicate gate + reasons | **green (predicate), live arm open** | `AfkSafePredicateTest` 8/8; refusal text `not AFK-safe: <clause>` |

## Architecture (as built)

- Sidecar owns the upstream socket from session start; the client dials the
  loopback sidecar. Detach = client leaves, sidecar keeps answering keepalives.
- No in-process keeper, no second connection on a live account.
- Panic kills the sidecar and reclaims the socket; reattach always resyncs
  position first.

## IPC (loopback TCP; Windows has no portable AF_UNIX in Java)

- Lockfile `<dir>/pingbypass.lock` = PID + boot token, held for process life.
  Stale PID detected and replaced, never refused forever.
- Token `<dir>/pingbypass.token`, 32 random bytes hex, `0600` where POSIX
  permissions exist, rotates every sidecar restart.
- Line-delimited JSON, types: `auth`, `detach`, `reattach`, `panic`, `ping` /
  `ready`, `state`, `position`, `alert`, `failed`, `pong`, `evicted`.
- Bind `127.0.0.1` only. Auth timeout 2 s. Unknown type ⇒ `failed mode`.

## AFK predicate (§4)

1. Player AABB + 0.3 inflation.
2. Collision set inside the inflated box.
3. SAFE iff no damaging fluid at feet/head (water source with air above is the
   exception) **and** no fall ≥ 4 below the feet **and** no hostile within 24
   **and** not on a projectile path.
4. Refusal text names the failing clause: `not AFK-safe: <clause>`.

Fixtures (all green): bubble column, pool with air, safe 1×1 hole, exposed
cliff lip, lava edge, mob-adjacent, plus projectile path and null fail-closed.

## Injection ladder (§6)

Implemented in `PingBypassEngine.LADDER`, yaw-only, no rung moves position:

| Rung | Yaw | Pitch | Hold |
|---|---|---|---|
| none | 0 | 0 | 30 s |
| yaw-0.01 | 0.01° | 0 | 30 s |
| yaw-0.01-fast | 0.01° | 0 | 12 s |
| yaw-pitch-0.01 | 0.01° | 0.01° | 12 s |
| yaw-1.0-swing | 1.0° | 0 | 20 s |

`beginInjection` steps up, `corrected` steps down and records
`INJECTION_CORRECTED` at rung 0. A rung corrected twice is retired by the caller.
Live rung timing against 2b2t is **not measured** (no account).

## Calibration (§7)

`calibrate(lowestSurvivingMs)` = `max(1000, round(ms * 0.8))`; the engine stores
the ceiling and `tick` panics at/after it with `CEILING_EXCEEDED`. The queue is
unbounded by design. The lowest surviving measurement requires a live 2b2t
detach and is therefore **not measured** here.

## Profiles (§8)

`AntiCheatServerChoice.detect` handles 2b2t / 6b6t / named ACs; ping-bypass
profile selection is gated by the same host detection and never probes 2b2t.
Blocklist hashing of entered host + SRV target is written in the contract and
deferred to the live lane.

## §9 failure coverage

All 16 named modes are engine values and fail closed:
`AUTH, VERSION, MODE, TIMEOUT, EVICTED, UPSTREAM_EOF, JVM_KILL, AFK_UNSAFE,
QUEUE_STALLED, INJECTION_CORRECTED, CEILING_EXCEEDED, PANIC, DUPLICATE_DETACH,
REATTACH_WITHOUT_DETACH, TOKEN_MISMATCH, RESYNC_UNCONFIRMED`.
`PingBypassEngineTest.p6…` asserts the enum has exactly 16 values; dedicated
tests cover duplicate detach / reattach-without-detach / resync timeout /
ceiling panic. Upstream death during `DETACHED` maps to `UPSTREAM_EOF` and fails
immediately.

## Auth

Sidecar authenticates as the account holder — it is the same session, not a
proxy in front of it. Tokens, UUIDs and coordinates redacted from logs.

## Test index

| Test | Count | State |
|---|---:|---|
| `DesyncQueueTest` + lifecycle | 14 | green |
| `PhaseMachineTest` + gate | 15 | green |
| `AfkSafePredicateTest` | 8 | green |
| `SidecarLockfileTest` | 5 | green |
| `SidecarProtocolTest` | 6 | green |
| `SidecarServerTest` | 8 | green |
| `PingBypassEngineTest` | 8 | green |
| `PingBypassDaemonTest` | 4 | green |
| **pingbypass total** | **39** | **green** |

Runtime evidence: `logs/pb-g2-kill-reattach.log` (10 kill cycles),
`logs/pb-a2-soak.log` (30-minute detached keepalive soak).

## Honest limits

- A1–A9 require a real 2b2t session; no authenticated account exists in this
  environment, so P0 stays `UNVERIFIED` until one does.
- The sidecar proxy must terminate the login encryption to read keepalives; that
  path is written but can only be proven live with a real session token.
