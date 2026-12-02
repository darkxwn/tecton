# Tecton

[![Build](https://github.com/darkxwn/tecton/actions/workflows/build.yml/badge.svg)](https://github.com/darkxwn/tecton/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/darkxwn/tecton)](https://github.com/darkxwn/tecton/releases)
![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-2ea44f?logo=minecraft)
![Fabric Loader 0.19.5+](https://img.shields.io/badge/Fabric%20Loader-0.19.5%2B-dbb691)
![Java 25](https://img.shields.io/badge/Java-25-orange)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

Survival-friendly building tools for Minecraft **26.3** (Fabric), structured with a MultiLoader (`common` + `fabric`) architecture.

**Current version:** `v0.2.3`

## Tools

- **Builder's Trowel** (`Copper`, `Iron`, `Golden`, `Diamond`, `Netherite`): Places a random block from your hotbar (`1–9`). Enchantable with Unbreaking and Mending.
- **Spatula** (`Copper`, `Iron`, `Golden`, `Diamond`, `Netherite`): Right-click a block to swap it with the one in your offhand, preserving orientation/shape (`facing`, `half`, `shape`, `axis`, `waterlogged`) and dropping the original intact (tier-checked). Enchantable with Unbreaking and Mending.
- **Tape Measure**: Right-click two blocks (up to 128 blocks apart) to measure dimensions/distance or highlight the midpoint (`1` block for odd spans, `2` for even spans) with 3D world highlights visible to nearby players while held. Right-click air to clear; `Shift + Right-Click` switches modes; points clear automatically on world exit.
- **Magnet**: `Shift + Right-Click` to toggle on/off. Pulls nearby items within `6` blocks from inventory or a Trinkets belt slot (pauses while sneaking).
- **Builder's Hard Hat**: Equippable in the head armor slot or Trinkets `head/hat` slot (visually replacing any helmet underneath). Grants `+1.5` block interaction range and full protection against falling anvils and stalactites.
- **Builder's Wrench**: `Shift + Right-Click` switches modes (`Rotate`, `Top / Bottom`, `Corner Shape`). Rotates blocks, pillars, logs, and chests (splitting double chests cleanly with inventories preserved), flips slabs (`Top`/`Bottom`), stairs, trapdoors, and cycles stair corner shapes.
- **Drafting Compass**: Right-click a block to highlight a horizontal circle centered there (radius `3` by default, minimum `1`), visible to nearby players while held. `Shift + Mouse Wheel` adjusts radius; right-click air or exit the world to clear.
- **Greenery Pouch**: Holds `64` charges (enchantable with Unbreaking, never breaks at `0`). `Shift + Right-Click` cycles **Create** (turns dirt soils into grass blocks and netherrack into nylium), **Sow** (plants grass, flowers, nether flora, or mushrooms on stone/cobble), and **Clear** (clears plants or reverts grass/nylium); `Shift + Mouse Wheel` toggles `1x1` / `3x3`. Recharge via crafting with Bone Meal (`+16`) or Seeds (`+8`), or by breaking plants with it (`+1`, absorbing drops).

## Optional Integrations

### Trinkets Updated (`4.2.1+26.3+`)

| Item | Trinkets Slot | Behavior |
| --- | --- | --- |
| **Magnet** | `legs/belt` | Pulls nearby dropped items within `6` blocks while enabled (pauses when sneaking). |
| **Builder's Hard Hat** | `head/hat` | Grants `+1.5` block reach, blocks falling anvil/stalactite damage, and replaces the rendered helmet model underneath. |

### JEI (`31.10.0.63+`)

- Registers localized info pages for every Tecton tool.

## Building & Releases

- Build locally: `./gradlew build` (outputs in `fabric/build/libs/`)
- GitHub Actions automatically builds on push/PR and publishes a GitHub Release when pushing version tags (`v*`).
