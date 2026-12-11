# Accessibility — §16

Scope: the ClickGUI, HUD widgets and loading overlay, as shipped in this branch.

## Contract

- **No information encoded by colour alone.** Module state is text (`ON`/`OFF`),
  keybind labels are text, alert levels carry a glyph and a word.
- **Every interactive control reachable by keyboard.** ClickGUI uses standard
  screen focus traversal for the search box and settings; panels are opened with
  the configured ClickGUI keybind, not a mouse-only hotspot.
- **GUI scale independence.** All ClickGUI measurement runs through the scaler;
  `ClickGuiLayout.clampCoordinate` keeps panels on screen at GUI scale 1..4 and
  at window sizes down to 854x480.
- **Reduced motion.** `UiMotionPolicy.durationMillis` collapses to 0 when the
  user disables animations in `UIModule`; loading-bar progress still updates.
- **Contrast.** Brand red `#FF0000` is only used for the wordmark on black.
  Body text and warnings use white/near-white on the panel background (>= 4.5:1).
  The pink progress bar (`#FF66C4`) is decorative and never the sole state cue.

## Known limitations (honest)

- No screen-reader narration: Minecraft's screen-reader support covers vanilla
  screens only, and the ClickGUI is a custom render target. Keyboard navigation
  is the supported path.
- HUD widgets are drag-placed; their positions are persisted per resolution and
  clamp into the visible area after a resolution change.

## Verification

- `docs/CLICKGUI_SHORTCUTS.md` lists every shortcut.
- Automated coverage: `ClickGuiLayout` unit tests, `HudTextWidthCache` tests and
  the `ClientEmblemTest` contrast/pin assertions.
