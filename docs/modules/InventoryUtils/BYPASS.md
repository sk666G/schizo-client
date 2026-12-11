# InventoryUtils — BYPASS contract

Module / class / package:  `modules.player.InventoryTweaksModule`
Fires on:                  category Player; module events only after enable.
Packets per tick:          module-owned; bounded by its own limit settings; no reordering.
Owner:                     client tick; no cross-thread mutation.
Phase class:               n/a
Block truth:               client-side view; server block truth assumed per P0 tier.
Tiers:                     P2; default off until a harness lane clears.
AC posture:                safe on unknown ACs; aggressive only when profile says so.
Degrade:                   flag -> module disables its packet path, keeps rendering.
Cleanup:                   disable, disconnect, death, dimension, null world, queue drain.
Tests:                     unit lane where present
Pin sensitivity:           unlikely unless it emits position packets.
Status:                    UNVERIFIED
