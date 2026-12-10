# Schizo — Change Report

Every phase below was compiled with `gradlew --no-daemon compileJava`; the final
gate is `clean build` and the remapped JAR in `build/libs/`.

## 1. Crash-proofing and config integrity

**`utils/FileUtils.java`**
- `writeBytes` now writes to a sibling temp file and `ATOMIC_MOVE`s it over the target
  (falls back to `REPLACE_EXISTING` when the filesystem refuses atomic moves).
  A crash mid-save can no longer truncate a config or preset.
- Creates parent directories; handles a null parent for relative paths.

**`managers/ConfigurationManager.java`**
- `save()` → snapshot on the calling thread, write on the executor. Serializing on a
  worker while the game thread mutates settings was a data race.
- New `saveAsync()` for UI paths.
- Writes are skipped when the file already matches (no pointless disk churn).
- One `.bak` copy is written before each real overwrite.
- Non-object JSON is rejected per configurable instead of throwing; a failed load
  leaves the file untouched instead of silently falling back to defaults.
- `printStackTrace` on the save path replaced with a logged warning.

**`events/bus/EventBus.java`**
- Listener failures are isolated: one broken module handler logs once (with class
  and event) instead of taking down the tick, frame, or netty callback chain.

**`gui/screens/ClickGuiScreen.java`**
- Closing the GUI calls `saveAsync()` (consistent snapshot, no read-during-tick race).

## 2. Performance

**`managers/ModuleRegistry.java`**
- The per-frame hold-to-toggle pass no longer walks ~180 modules with a fresh
  iterator every frame. A cached hold-bound list is rebuilt only when a module is
  registered or a keybind revision changes.

**`modules/Module.java`**
- Static `KEYBIND_REVISION` counter bumped by `setKeybind`/`modifyKeybind`, giving the
  registry a correct invalidation signal.

**`render/FeatureBoxRenderer.java`**
- Per-configuration render state (colors, line width, fade) hoisted out of the inner
  box loop — previously every box re-read five `ValueProvider`s.
- `unregister` now actually removes state instead of throwing
  `UnsupportedOperationException`.
- Late `addBox` after unregister is dropped quietly instead of throwing
  `NoSuchElementException` into the tick.

**`render/ColorUtils.java`**
- `blend` clamps weights/components instead of constructing a throwing `Color` and
  logging a stack trace every frame.

## 3. New / recovered modules

Registered four fully implemented modules that existed in the tree but were never
added to `ModuleRegistry` — dead code, now live:

| Module | Category | Notes |
|---|---|---|
| `AimAssist` | Combat | Rewritten: single-pass nearest-target scan (no per-frame stream + comparator), routes rotations through `RotationManager` at priority 3 instead of writing `setYRot` directly. |
| `LegacyCrystal` | Combat | Fixed crystal-slot detection (checked two blocks above the hit instead of one), guarded missing slots, fixed an unsynchronised map write from the netty thread. |
| `Trigger` | Combat | Unchanged implementation, now registered. |
| `Spiral` | Movement | Rewritten: sane expanding square spiral (previous generator produced points hundreds of blocks away), bounded waypoint list, index bounds check, rotation via `RotationManager`, no dead render handler. |

New module:

| Module | Category | Notes |
|---|---|---|
| `AntiBed` | Exploit | Breaks bed bombs under the player: finds the nearest bed in range, starts a destroy cycle, continues it each tick, optional rotation, optional threat check. |
| `Blink` | Exploit | Queues outgoing packets (movement-only or all), bounded at a configurable limit with oldest-first shedding, optional auto-release timer. Keepalives and pongs always pass; flush is ordered and always runs on disable. |
| `TickShift` | Exploit | Short tick-speed bursts (`Rate` 1.1–10x) for `BurstTicks`, then a configurable cooldown; releases the `TickRateController` multiplier on burst end, disable and toggle-off so no stale multiplier survives. |
| `PacketFly` | Exploit | Suppresses vanilla move packets, drives the server with direct `Pos`/`PosRot` packets, resolves collisions locally via `MoverType.SELF` so it cannot phase through blocks; anti-kick bob keeps stationary flight alive. |

## 4. Anti-cheat evasion depth

**`modules/client/AntiCheatModule.java`**
- Fixed a null-player crash in `shouldResyncSneakingAfterFlight` (permanent module
  ticks after disconnect and from the menu).
- New one-click `Profile` setting: `Vanilla`, `NCP`, `Grim`, `GrimStrict`, `Vulcan`,
  `Custom`. Each profile writes strict-direction, mining, placements, movement sync,
  rotations and packet-limiter settings; `Custom` leaves them untouched.

**`settings/options/AntiCheatProfileChoice.java`** — new enum.

## 5. Preset parity

- The supplied Zio `all` preset (180 modules) is bundled at
  `assets/schizo/presets/all/zio-all.json`.
- `render/BundledResourceInstaller.java` installs it to `presets/all/zio-all.json`
  on first run, next to the existing bundled shader/texture resources.

## 6. GUI

- No visual changes. `ClickGuiScreen` still builds exactly seven columns from
  `ModuleCategory.values()` minus HUD (COMBAT, MISC, RENDER, MOVEMENT, PLAYER,
  EXPLOIT, CLIENT). New modules appear in their existing categories.

## 7. Tests

New `src/test/java` with JUnit 5 (`testImplementation` + `useJUnitPlatform()`), 12 tests:

- `AtomicFileWriterTest` (6): new file, full replacement of longer content, parent
  directory creation, no leftover `.tmp` files, exact UTF-8 round trip, existing
  target untouched when the write is impossible.
- `LegacyBrandingTest` (6): direct module lookup, legacy-key fallback (`AntiVoid` →
  `Avoid`), unknown module returns null, `AutoFarm` `BPT` → `Frequency`, Watermark
  default text migrated while custom text is preserved, unrelated module object
  returned unchanged.

The atomic writer was extracted from `FileUtils` into `utils/AtomicFileWriter` so it
has no Minecraft dependencies and can be tested on a plain JVM.

## 8. Error-reporting cleanup

All 23 remaining `printStackTrace` sites are gone (0 across `src/main/java`).
Each one was converted deliberately rather than by regex: commands
(`EnemyFriendCommand`, `FolderCommand`, `NamehistoryCommand`, `PresetCommand`),
registries (`BlockColorRegistry`, `HudModuleRegistry`, `PresetRegistry`,
`TradeRegistry`, `WaypointRegistry`), render (`RenderTargetUtils`) and
`ExperimentalFeatures` now log through `ClientAccess.logger.warn` with the failing
operation named. Registry loaders keep going per-entry instead of aborting the file.

## Open items (honest)

- Client GameTest cannot run on this Windows host as configured (needs Xvfb/Mesa).
- A heuristic audit of modules whose render/tick handlers touch
  `schizoMinecraft.player` found only event-driven paths (WorldRender,
  LocalPlayerTick) that cannot fire without a world; no guard changes needed.
- Mixin remap warnings (`Cannot remap ...`) are pre-existing upstream noise, non-fatal.
