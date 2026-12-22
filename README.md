# ChromaticTooltips Unofficial

[![Build](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/actions/workflows/build.yml/badge.svg)](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.12.2-green)
![License](https://img.shields.io/badge/License-GPL--3.0-blue)

An unofficial, AI-assisted 1.12.2 port of [ChromaticTooltips](https://github.com/slprime/ChromaticTooltips).
The original mod was made by **SLPrime** for Minecraft 1.7.10 and is licensed under GPL-3.0.

If you find bugs or crashes, or have suggestions, please open an [Issue](https://github.com/Vendory/ChromaticTooltips-1.12.2-port/issues) here.
**Please do not report problems with this port to the original author.**

## Credits and original project

* Original project: [ChromaticTooltips](https://github.com/slprime/ChromaticTooltips) by **SLPrime** (Minecraft 1.7.10).
* All credit for the idea, the design, the JSON theme system and the original code goes to the original author.
* This is an unofficial port and is not affiliated with or endorsed by SLPrime.

## What it is

Flexible, themeable tooltips for Minecraft 1.12.2 (Forge), client-side only:

* Item, fluid and (with Hwyla) block tooltips drawn with a customizable theme: backgrounds, borders, gradients,
  textures, animated colors, colors taken from the item itself.
* Structured sections: attributes (damage, armor, durability, food, ...), enchantments, stack size, ore dictionary,
  mod name, fuel value, hotkeys and more. Every section can be switched on or off in the config.
* Themes are plain JSON (`tooltip.json`, `tooltip.<context>.json`) and can be shipped in resource packs.
* Optional integrations: HEI, Hwyla, Mekanism gases, AgriCraft, AppleSkin / Quark overlays, CoFH GUIs.

## How this port differs from the original

This is a port of the original source code, not a rewrite: most of the logic (theme system, sections, enrichers,
palettes, transforms) is carried over from the original and adapted to 1.12.2. What is different:

* Runs on Minecraft 1.12.2 (Forge) instead of 1.7.10. Rendering, config, item colors, fluids, item attributes and
  food effects were reworked for the new version.
* New in this port: integrations with HEI, Hwyla (with extra Wawla-like lines), Mekanism gases, AgriCraft and
  CoFH / Thermal GUIs, plus a bridge so AppleSkin and Quark overlays still appear.
* Item-based tooltip colors (two-tone HSV palette, framebuffer capture of 3D items, palette smoothing, animated
  "cosmic" items) are adapted from [ChromaticSpectrum](https://github.com/Danastroovakim/ChromaticSpectrum) by
  Danastroovakim (MIT, see [LICENSE-ChromaticSpectrum](LICENSE-ChromaticSpectrum)) and reworked for 1.12.2. Its
  GregTech and Thaumcraft parts are not included.
* Not ported: the compat mod of the 1.7.10 version (about 30 mods of the GTNH ecosystem) and its NEI integration.

## Requirements

* Minecraft 1.12.2 with Forge
* Optional: [MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter), only needed to theme CoFH /
  Thermal GUIs
* Optional: HEI, Hwyla, Mekanism, AgriCraft, AppleSkin, Quark (the integrations switch on when the mod is present)

## Installation

1. Install **JDK 17 or newer**
2. Get the code and build it (on Windows use `gradlew.bat` instead of `./gradlew`):

   ```
   git clone https://github.com/Vendory/ChromaticTooltips-1.12.2-port.git
   cd ChromaticTooltips-1.12.2-port
   ./gradlew build
   ```

3. Copy the jar from `build/libs` (the main one, not `-sources` or `-dev` if there are several) into the `mods` folder
   of your Minecraft 1.12.2 + Forge instance. The mod is not needed on a server.
4. Start the game. Settings are in `config/chromatictooltips-*.cfg`.

## Compatibility

| Status | What |
|--------|------|
| Implemented, not individually tested | HEI, Hwyla, Mekanism gases, AgriCraft, AppleSkin, Quark, CoFH / Thermal |

The integrations read the internals of other mods by reflection. They are guarded: if a mod version differs, the
feature turns itself off and writes a warning to `logs/latest.log` (search for `chromatictooltips`) instead of
crashing the game.

## Themes

Themes from 1.7.10 mostly work unchanged. When moving one over:

* Set `"pack_format": 3` in `pack.mcmeta` (1.12.2).
* `$param:` works in both object values and array elements. For example, use `"color": ["$param:top", "$param:bottom"]`
  or pass the whole array with `"color": "$param:iconBg"`.
* Keep `$ref` chains acyclic and at most 64 references deep. Invalid chains cause the theme file to be skipped.
* The `tier:<name>` item filter used by GregTech themes was provided by the 1.7.10 compat mod and does not exist here,
  so such panels are never applied.

## Known issues

* Overlays of AppleSkin / Quark are placed approximately.
* Integrations were checked only with the mod versions listed under "Integration details".

<details>
<summary>Differences from the 1.7.10 version (technical)</summary>

| Area | 1.7.10 | 1.12.2 |
|------|--------|--------|
| Tooltip hook | Mixins into `GuiScreen` / creative GUI | cancel `RenderTooltipEvent.Pre`; one late mixin only for CoFH |
| Config | GTNHLib `@Config` | Forge `@Config` |
| Number formatting | GTNHLib | `util/NumberFormatUtil` |
| Access transformers | AT file | reflection (`util/ReflectUtil`, dev + SRG names) |
| Rendering | `Tessellator.instance`, raw GL | `BufferBuilder`, `GlStateManager` |
| Item colours | FBO render + icons | sprites of the baked item model |
| Fluids | numeric ids, `IIcon` | registry names, still-sprite from the block atlas |
| Attributes | one multimap | all `EntityEquipmentSlot`s |
| Food effects | public `ItemFood` fields | reflection + hardcoded golden apple / pufferfish |

Reflection uses these SRG names, a warning is logged if one is not found: `domainResourceManagers` /
`field_110548_a`, `resourcePacks` / `field_110540_a`, `frmMetadataSerializer` / `field_110539_b`, `colorCode` /
`field_78285_g`, `potionId` / `field_77851_ca`, `potionEffectProbability` / `field_77858_cd`.

</details>

<details>
<summary>Integration details</summary>

**HEI** (`compat/hei/`): HEI tooltips use the ingredient under the mouse. Fluids and Mekanism gases get a real tooltip,
and the extra lines of recipe slots are kept. Hold Shift on a recipe slot that accepts several ingredients: the variants
grid is drawn inside the pinned tooltip. The dev environment uses HEI 4.38.0.

**Hwyla** (`compat/hwyla/`): draws Hwyla's tooltip with the mod's theme and adds extra lines (harvest tool and level,
hardness, blast resistance, light / redstone power, FE energy, fluid tanks, growth of `IGrowable` crops), each switchable
in `config/chromatictooltips-hwyla.cfg`. Energy and tanks are read on the server through Hwyla's NBT provider, so they
work in singleplayer / LAN; elsewhere the client tile is used. Dev environment: Hwyla 1.8.26.

**AgriCraft:** crop, sprinkler, channel, valve and other AgriCraft tile entities are shown through their
`addDisplayInfo` method, found by reflection. Checked against `agricraft-2.12.0-1.12.2-b2.jar` only.

**AppleSkin / Quark:** Forge's `PostText` event is re-sent after the tooltip is drawn so their overlays still appear.
Their own food and stat overlays are skipped because this mod draws those itself.

</details>

## License

The code is licensed under the **GNU General Public License v3.0**, the same license as the original (see
[LICENSE](LICENSE)). The original code is modified for Minecraft 1.12.2; the changes were made in 2026. Parts adapted from ChromaticSpectrum remain available under the MIT license
(see [LICENSE-ChromaticSpectrum](LICENSE-ChromaticSpectrum)); the combined mod is distributed under GPL-3.0.

## Credits

| Name | What | License |
|------|------|---------|
| [ChromaticTooltips](https://github.com/slprime/ChromaticTooltips) by SLPrime | original mod, themes, textures | GPL-3.0 |
| [ChromaticSpectrum](https://github.com/Danastroovakim/ChromaticSpectrum) by Danastroovakim | item color extraction (`util/color/ItemColorExtractor`, parts of `TooltipPalette`), adapted | MIT (see [LICENSE-ChromaticSpectrum](LICENSE-ChromaticSpectrum)) |
| [GregTechCEu/Buildscripts](https://github.com/GregTechCEu/Buildscripts) | Gradle build scripts | MIT (see [LICENSE-Buildscripts](LICENSE-Buildscripts)) |
