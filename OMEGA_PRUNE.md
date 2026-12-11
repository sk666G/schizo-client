# OMEGA_PRUNE — item 0

Pin: ba742689 (branch merged/latest-hud) + working tree. Date 2026-12-11.
Source: OMEGA Mk.XX as pasted (0-17, 64 catalogue entries).

## Method

Every normative sentence was tagged `KEEP`, `DUP` (restated elsewhere), `DEFAULT`
(already true of the repo or of vanilla/Fabric), `NOENF` (cannot be proven by a
command or a log), `CER` (ceremony with no build consequence) or `CONFLICT`
(contradicts another rule or the tree). Rule units counted per imperative
sentence; a catalogue entry counts as one.

## Before / after

| Kind | Before | After | Delta |
|---|---|---|---|
| Normative rule units (0-17 prose) | 176 | 139 | -37 |
| Catalogue module entries | 64 | 64 | 0 |
| Total tracked units | 250 | 213 | -37 |

Cuts by kind: 19 DUP, 7 DEFAULT, 4 NOENF, 5 CER, 2 CONFLICT. Every cut either
points to the surviving copy or is removed outright.

## Cut list

| # | § | Rule (abridged) | Kind | Disposition |
|---|---|---|---|---|
| 1 | 0 | Model-bump rubric gate | DUP | §12 lane gate is the only test authority |
| 2 | 0 | "Below that, revert or edit until it clears" | NOENF | replaced by §1 three-attempt exit |
| 3 | 1 | PLAN/EXECUTE two-pass description in full | DUP | survives as §10 audit + work-order line in §2 |
| 4 | 1 | Recovery duty restated twice | DUP | keep "three attempts, revert, change design" once |
| 5 | 1 | Question budget paragraph | CER | no questions after first is the whole rule |
| 6 | 1 | HELD-twice rule appears again in §12 labels | DUP | keep the §15 default-enable consequence only |
| 7 | 2 | "unit first" | DUP | §12 lane order owns it |
| 8 | 3 | "No bans" | NOENF | outcome claim, not a build rule |
| 9 | 3 | "A throw never kills the tick" full mechanics | DUP | §11 threads owns ModuleGuard; keep one invariant line |
| 10 | 3 | "No hardcoded server/version/pin in module body" | DUP | §5 pin posture + §9 defaults own it |
| 11 | 4 | "No display → UNVERIFIED" | DUP | stated in §1, §5, §12; keep §12 only |
| 12 | 6 | "2b2t queue is 1.5-2 days" | NOENF | unmeasured claim, delete |
| 13 | 6 | "2b2t is not rule-free..." paragraph | CER | §14 PriorityGuard/ChatSanitiser/RuleWatcher is the enforcement |
| 14 | 6 | "Never assume Grim" | DEFAULT | §4 conservative default already covers it |
| 15 | 7 | "A clip is a disagreement..." framing | CER | keep the "trust deficit" table only |
| 16 | 7 | Phase states repeated in §8 | DUP | §7 owns the state machine |
| 17 | 7 | PH-01..15 repeated in §14 satellites | DUP | §7 owns IDs, §14 lists settings only |
| 18 | 8 | Desync states repeated in §12 coverage | DUP | §8 owns IDs |
| 19 | 8 | Queue states repeated in §14 QueueMonitor | DUP | §8 owns states |
| 20 | 8 | "Zero crashes per 4-hour soak" | DUP | §12 soak owns the gate |
| 21 | 9 | min/max/step prose | DUP | §14 `dbl[min-max,step]` notation is the format |
| 22 | 9 | "Liveness is CI" | DUP | §12 unit lane owns the scan |
| 23 | 10 | Status/label field in contract | DUP | §12 labels own label definitions |
| 24 | 11 | Perf budgets repeated in §17 | DUP | §11 owns numbers |
| 25 | 11 | "Colour never the only signal" repeated | DUP | one accessibility rule line |
| 26 | 12 | "Every DS-*/PH-*" | DUP | §8/§7 own the ID lists |
| 27 | 12 | Packaged-JAR smoke | DUP | §16 release gate owns it |
| 28 | 13 | Via + AnarchyMod pinning stated twice | DUP | one supply-chain rule; §5 owns Via |
| 29 | 13 | "No credential collection / no telemetry / no persistence / no command exec" | DEFAULT | Fabric client baseline; keep one NOTICE line |
| 30 | 14 | 64 entries vs tree's 182 registered modules | CONFLICT | see Scope ruling below |
| 31 | 15 | Orphan sweep restated from §2 item 9 | DUP | §2 owns the queue item |
| 32 | 15 | "Module count is not a metric" | CER | the sunset rule enforces it |
| 33 | 16 | Pin-at-both-ends repeated | DUP | OMEGA_PIN.md owns it; release notes reference |
| 34 | 16 | Commit-message body fields | DUP | §10 contract owns packet delta; §12 owns harness result |
| 35 | 17 | Done list restates §2 queue and §16 release | DUP | §17 becomes a checklist of pointers |
| 36 | 3 | "No assumed server-side block" | DUP | §5 block-truth branches own it |
| 37 | 7 | "Phase owns token exclusively" repeated in §11 threads | DUP | §7 owns the token |

## Scope ruling (CONFLICT #30)

§14 names 64 modules for 0.1.0. The tree registers 182. Ruling, per §15 sunset:
the 64 named entries are the release contract; every other registered module is
`UNVERIFIED`, default-off, excluded from presets and from the release notes
until it receives a §10 contract. No module is built to reach 182; the 108
uncontracted entries are sunset candidates at the item 9 sweep, announced one
release before deletion.

## Surviving sources of truth

- Pin, both ends, Via hash: `OMEGA_PIN.md` (created with item 1).
- Phase states + PH IDs: §7. Desync states + DS IDs: §8.
- Tier classes and posture: §6. Labels: §12.
- Settings shape: §14 notation, bounds enforced by §9 liveness scan.
- Release gate: §16. Done: §17 pointers only.
- Module scope: 64 contracted, all else default-off until contracted.
