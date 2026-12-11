# OMEGA_PIN

Single source of truth for the version straddle. No other document restates it.

| Fact | Value |
|---|---|
| Pin commit | ba742689 (`merged/latest-hud`, working tree carries items 0-1) |
| Date | 2026-12-11 |
| Minecraft | 1.21.11 |
| Fabric Loader | 0.19.5 |
| Loom | 1.18.4 |
| Fabric API | 0.141.6+1.21.11 |
| Java toolchain | 21 (Gradle runtime 25) |

## ViaFabricPlus

| Fact | Value |
|---|---|
| Coordinate | `maven.modrinth:viafabricplus:YzQYJEjP` |
| Jar | `viafabricplus-YzQYJEjP.jar` |
| Size | 26,546,161 B |
| SHA-256 | `D98C7F3E800E1F50537E7295F0214F126E296C0E83C6D86EFBE9906ED0FF8248` |
| Vendored | `libs/viafabricplus-YzQYJEjP.jar` (release copy) |
| Enforcement | `gradlew verifyViaPin`, wired into `check` and `build` |
| Resolution status | PROVEN (Gradle module cache, hash matches) |

## Join status

| End | Endpoint | Status | Reason |
|---|---|---|---|
| P0 | 2b2t.org (1.21.4 down-straddle) | `UNVERIFIED` | no P0 account, queue is days long |
| P1 | 6b6t.org (native 1.21.11) | `UNVERIFIED` | client runs offline-mode account; 6b6t requires Mojang auth |

Both join proofs are owed before §17. A pin bump invalidates every proof recorded
against this file; affected side reverts to `UNVERIFIED` until re-drilled.
