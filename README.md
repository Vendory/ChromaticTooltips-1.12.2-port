# ChromaticTooltips

[![Build](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/actions/workflows/build.yml/badge.svg)](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.12.2-green)
![License](https://img.shields.io/badge/License-GPL--3.0-blue)

Customizable tooltips for **Minecraft 1.12.2 Forge** with dynamic colors, animated themes, item attributes and enchantment icons.

An unofficial, AI-assisted port of [ChromaticTooltips](https://github.com/slprime/ChromaticTooltips) by **SLPrime**, originally developed for Minecraft 1.7.10.

## Features

- **Dynamic colors** — match tooltip colors to item textures and rendered models.
- **Custom themes** — customize backgrounds, borders, gradients, textures and animations.
- **Item information** — see attributes, durability, enchantments, food effects, fuel values and stack amounts.
- **Fluid and gas tooltips** — display dedicated layouts with matching color palettes.
- **Multi-page tooltips** — long descriptions automatically split into pages.
- **Resource pack support** — share JSON themes through resource packs.
- **Configurable sections** — choose which information appears in your tooltips.

## Installation

1. Install Minecraft **1.12.2** with Forge.
2. Place the ChromaticTooltips `.jar` in your `mods` folder.
3. Launch the game.

ChromaticTooltips runs **client-side only**. You can play on servers without installing it on the server.

## Mod Compatibility

All integrations are optional.

| Mod | Integration |
|---|---|
| Had Enough Items (HEI) | Ingredient tooltips, recipe information and variant previews |
| Hwyla | Themed HUD with additional block information |
| Mekanism | Gas and slurry tooltips |
| AgriCraft | Crop statistics and machine information through Hwyla |
| AppleSkin | Food overlay compatibility |
| Quark | Tooltip overlay compatibility |
| CoFH Core / Thermal | Themed GUI tooltips |

[MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter) is required for CoFH and Thermal GUI integration.

## Controls

| Default key | Action |
|---|---|
| `Z` | Next tooltip page |
| Unbound | Previous tooltip page |
| Hold `Shift` | Show ingredient variants in supported HEI recipe slots |
| `F3 + H` | Toggle advanced tooltip information |

Reassign the page navigation keys under **Options → Controls → Chromatic Tooltips**.

## Configuration

Minecraft generates the following files in the `config/` directory.

| File | Settings |
|---|---|
| `chromatictooltips-general.cfg` | Scale, width, animations, display delay and themes |
| `chromatictooltips-enricher.cfg` | Tooltip sections and information visibility |
| `chromatictooltips-stackamount.cfg` | Item and fluid amount formatting |
| `chromatictooltips-hwyla.cfg` | Additional Hwyla information |

## Custom Themes

Start with the [theme template](src/main/resources/assets/chromatictooltips/tooltip.template.json) or the [default theme](src/main/resources/assets/chromatictooltips/tooltip.default.json). Save your theme as `tooltip.json` in a resource pack. You can also add separate files for item and fluid tooltips.

```text
YourResourcePack/
├── pack.mcmeta
└── assets/
    └── chromatictooltips/
        ├── tooltip.json
        ├── tooltip.item.json
        └── tooltip.fluid.json
```

Set `"pack_format": 3` in `pack.mcmeta` for Minecraft 1.12.2.

Most themes from the original 1.7.10 version work with this port. Some mod-specific filters may need adjustments.

## Known Limitations

- AppleSkin and Quark overlays may appear slightly misaligned.
- Compatibility may vary across versions of optional mods.
- This port does not include the original NEI and GTNH-specific integrations.

## Building from Source

Requires **JDK 17 or newer**.

```bash
git clone https://github.com/Vendory/ChromaticTooltips-1.12.2-port.git
cd ChromaticTooltips-1.12.2-port
./gradlew build
```

On Windows, use `gradlew.bat build`.

Find the compiled JARs in `build/libs/`. For gameplay, use the JAR without a `-dev` or `-sources` suffix.

## Issues

Found a bug or have a suggestion? [Open an issue in this repository](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/issues).

This port is independent of SLPrime's original project. Please direct reports about the port to this repository.

## Credits & License

| Project | Contribution | License |
|---|---|---|
| [ChromaticTooltips](https://github.com/slprime/ChromaticTooltips) by SLPrime | Original mod, design, themes and textures | [GPL-3.0](LICENSE) |
| [ChromaticSpectrum](https://github.com/Danastroovakim/ChromaticSpectrum) by Danastroovakim | Item color extraction and palette system | [MIT](LICENSE-ChromaticSpectrum) |
| [GregTechCEu Buildscripts](https://github.com/GregTechCEu/Buildscripts) | Gradle build system | [MIT](LICENSE-Buildscripts) |

Ported and maintained by **Vendory**.

Distributed under the [GNU GPL v3.0](LICENSE). Adapted MIT-licensed components retain their respective license notices.
