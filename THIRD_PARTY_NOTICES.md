# Third-party notices

Schizo itself is MIT (see `LICENSE`). The build vendors or downloads the
following components; their licenses travel with them and are not relicensed.

| Component | Where | License | Notes |
|---|---|---|---|
| ViaFabricPlus `YzQYJEjP` | `libs/viafabricplus-YzQYJEjP.jar` (vendored) + `maven.modrinth` | GPL-3.0 (ViaVersion family) | Unmodified upstream artifact. SHA-256 pinned in `OMEGA_PIN.md` and enforced by `verifyViaPin`. |
| Fabric API 0.141.6 | Modrinth / runtime | Apache-2.0 | Runtime dependency, not bundled. |
| Meteor Baritone (`baritone-meteor-1.21.11-SNAPSHOT`) | build.gradle ivy repo | LGPL-3.0 | Runtime/compile dependency for pathfinding, not bundled in the jar. |
| Discord IPC | `LICENSES/DiscordIPC-APACHE-2.0.txt` | Apache-2.0 | License text kept verbatim. |
| EntityCulling / Sodium / Lithium / ImmediatelyFast / Xaero's Minimap | user instances | their own licenses | Optional `suggests` entries only. |

## Redistribution rules

- Do not relicense vendored GPL/LGPL artifacts as MIT.
- Keep `LICENSES/DiscordIPC-APACHE-2.0.txt` in every source and binary distribution.
- The release jar contains only Schizo classes, assets and the red loading raster;
  no third-party mod classes are shaded in. Verify with `jar tf` before publishing.
