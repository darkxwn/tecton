# Tecton

Survival-friendly building tools for Minecraft **26.3** (Fabric), structured with a MultiLoader (`common` + `fabric`) architecture.

**Current version:** `v0.1.1` (Fabric Loader `0.19.5+`)

## Tools

- **Builder's Trowel** (`Copper`, `Iron`, `Golden`, `Diamond`, `Netherite`): Places a random block from your hotbar (`1–9`). Enchantable with Unbreaking and Mending.
- **Spatula** (`Copper`, `Iron`, `Golden`, `Diamond`, `Netherite`): Right-click a block to swap it with the block in your offhand, dropping the original block intact (tier-checked). Enchantable with Unbreaking and Mending.
- **Tape Measure**: Right-click two blocks (up to 128 blocks apart) to measure dimensions/distance or highlight the midpoint (`1` block for odd spans, `2` for even spans) with 3D world highlights. Right-click air to clear; `Shift + Right-Click` switches modes.
- **Magnet**: `Shift + Right-Click` to toggle on/off. Pulls nearby items within `6` blocks from inventory or an optional Trinkets Updated `legs/belt` slot (pauses while sneaking).

## Optional Integrations

- **JEI** (`31.10.0.63+`): Tool info pages.
- **Trinkets Updated** (`4.2.1+26.3+`): Equippable `legs/belt` slot support for the Magnet.

## Building & Releases

- Build locally: `./gradlew build` (outputs in `fabric/build/libs/`)
- GitHub Actions automatically builds on push/PR and publishes a GitHub Release when pushing version tags (`v*`).
