# Lifecycle, compatibility and performance — §15

## Module lifecycle

1. **Construct** — settings registered in the ctor, defaults are the shipped
   behaviour. No packet leaves a module before `onEnable`.
2. **Enable** — `Module.enable()` subscribes to the event bus, posts
   `ModuleToggleEvent`, then `onEnable`. Re-enabling is a no-op.
3. **Tick / packet handlers** — every handler that touches the world checks
   `isWorldUnavailable()` first or is event-driven (tick/render packet events do
   not fire without a world).
4. **Disable** — `onDisable()` must release every external resource: tick-rate
   multipliers (`TickShift`), queued packets (`Blink` flush), rendering boxes
   (`FeatureBoxRenderer`), timers. `Module.disable()` unsubscribes from the bus.
5. **Config** — `resetSettingsToDefaults()` before `fromJson` makes preset
   application deterministic; unknown keys are ignored per module.

## Compatibility

- Minecraft **1.21.11 locked**; Loader >= 0.19.5; Java >= 21 (toolchain 21).
- ViaFabricPlus pinned artifact `YzQYJEjP`; `verifyViaPin` fails the build on any
  hash drift. P0 target 2b2t = 1.21.11 via the pin; P1 6b6t = 1.21.11 native.
- Old server protocols are the pin's job, not a second code path in Schizo.
- Optional mods (`sodium`, `lithium`, `entityculling`, `immediatelyfast`,
  `xaerominimap`, `baritone`) are `suggests` only; no hard compile dependency.

## Performance budget

Measured in `HotPathBudgetTest` on the build JVM:

| Path | Work | Budget | Measured |
|---|---|---:|---:|
| `DesyncQueue.add/drain` | 200k add + bounded drain | 1 s | 0.054 s |
| `PhaseProofBook.record/validCount` | 64 proofs | 50 ms | 0.043 s |

Render path rules that stay enforced: box sets capped at 512 per configuration,
no per-frame stream/comparator in targeting, keybind scan cached by revision,
`ColorUtils` clamps instead of throwing.

## Known lifecycle gap

`DesyncQueue` and `PhaseMachine` are pure, tested state machines with **no
consumer wired into the packet pipeline yet**. That is why `PriorityGuard` and
`QueueMonitor` are HELD: wiring the queue consumer is the prerequisite. Until
then the modules are default-off and labelled UNVERIFIED.
