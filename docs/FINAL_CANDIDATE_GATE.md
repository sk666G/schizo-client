# Schizo final candidate gate — 2026-12-09

Candidate branch: `lunyx/final-no-theme-studio-20261209`

Candidate source head before this gate marker: `43910d4b0cd7364db9a02d0d7d68b7d33f535556`

Production change:
- Remove the visible Theme Studio utility and its theme-editor sub-screens.
- Keep Ctrl+1 through Ctrl+5 mapped to HUD Editor, Performance Center, Expedition, Health Center and Quick Access.
- Keep the shared focus and widget primitives used by other existing screens.
- Mini-game implementation classes and the game panel are absent from the candidate.

The pull-request build for the production change passed, and its remapped JAR was independently checked for Fabric metadata, Java 21 classfiles, the Minecraft 1.21.11 target, and absence of the removed Theme Studio and mini-game implementation classes.

This branch exists to run the repository's final client GameTest and stability/font acceptance workflows. Do not treat this marker as a release or as a substitute for those runtime results.
