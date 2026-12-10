# Schizo — Completion Plan

Baseline: `gradlew --no-daemon compileJava` → BUILD SUCCESSFUL (JDK 25 runtime, JDK 21 toolchain).
Source: 1199 Java files, 350 module-related classes, 218 mixins, 180 registered modules
(zero missing versus the Zio `all` preset — every configured module already exists).
Fabric: MC 1.21.11 / Loader 0.19.5 / Loom 1.18.4 / Fabric API 0.141.6.

Each phase ends with `compileJava`; the final gate is `clean build`.

## Phase 1 — Crash-proofing and config integrity

1. Atomic file writes: temp file + `ATOMIC_MOVE` (fallback `REPLACE_EXISTING`) so a crash
   mid-write cannot truncate a config, preset, or preset index.
2. `ConfigurationManager.save()`: snapshot JSON on the caller thread, write `.bak` copy once,
   write files atomically. Add `saveAsync()` that snapshots on the game thread and writes on
   the executor — removes the current read-during-tick data race.
3. Config load: reject non-object JSON per configurable, log and keep the file, never wipe.
4. `EventBus`: isolate listener exceptions with a logged per-listener try/catch so one broken
   handler cannot kill a tick, a frame, or the network callback chain.
5. `Module`: idempotent enable/disable guard (no double event-bus subscribe).

## Phase 2 — Performance

1. `ModuleRegistry`: cache category lists; maintain a hold-key candidate list so the per-frame
   world-render loop stops scanning 180 modules; one keybind read per module per pass.
2. Render/hud: remove per-frame boxing and stream allocation in module iteration paths.
3. Combat/render entity scans (`Aura`, `ESP`, `Nametags`): squared-distance early-outs,
   reused buffers, no per-entity object churn in the hot loop.
4. `FeatureBoxRenderer`: bounded box count per configuration (cap, drop oldest).
5. Config save: synchronous snapshot + async disk write (Phase 1.2) keeps tick time flat.

## Phase 3 — New exploit modules (1.21.11, real mechanics)

All new modules: `EXPLOIT` category, registered in `ModuleRegistry`, full settings, clean
disable paths, no retained state across toggles.

1. **Blink** — queue outgoing packets (`PacketEvent.Send` cancel), flush on toggle or timed
   drain; optional smooth drain at one packet per tick to avoid detection burst.
2. **TickShift** — accumulate ticks while idle, grant a bounded burst of extra movement ticks.
3. **PacketFly** — position-packet driven flight with vertical velocity, ground-offset and
   anti-rubberband modes.
4. **AntiBed** — counter bed-bomb traps (place/break rhythm on beds within range).

Each ships only if it compiles and the state machine survives toggle-mid-action.

## Phase 4 — Anticheat evasion depth

1. Audit `AntiCheatModule` + `AntiCheatMovementHandler` profiles for 1.21.11.
2. Add a `Grim / NCP / Vulcan / Vanilla` strictness matrix wired into rotation, sprint,
   placement and packet pacing.
3. Verify every profile's settings change only documented module state.

## Phase 5 — Preset parity

1. Ship the supplied Zio `all` preset as a bundled Schizo preset so a fresh install loads the
   exact configuration: 180 modules, keys, states, colors, settings.
2. Verify round-trip: bundled preset → load → save → byte-identical semantics.

## Phase 6 — Verification

1. `compileJava` after every phase.
2. `clean build` final gate; JAR in `build/libs/`.
3. Static sweep: no unbounded collections, no `printStackTrace` on hot paths, no raw `null`
   reaching `toJson`/`fromJson`.
4. Report: files touched, modules added, open risks.

## Status — executed

Phases 1–5 are implemented; see `CHANGES.md` for the file-by-file record.
Phase 6 verification: `compileJava` green after each phase, final `clean build` gate.

## Known constraints

- No test source set exists; verification is compile + static review until tests are added.
- Mixin remap warnings from upstream (`Cannot remap ...`) are pre-existing, non-fatal.
- Client GameTest needs Xvfb/Mesa; not runnable on this Windows host as configured.
