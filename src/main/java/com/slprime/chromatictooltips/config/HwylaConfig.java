package com.slprime.chromatictooltips.config;

import net.minecraftforge.common.config.Config;

import com.slprime.chromatictooltips.ChromaticTooltips;

/**
 * Extra Hwyla lines (a Wawla-like set). Only used when Hwyla is installed.
 */
@Config(modid = ChromaticTooltips.MODID, name = ChromaticTooltips.MODID + "-hwyla", category = "hwyla")
public class HwylaConfig {

    @Config.Comment("Master switch for the extra Hwyla lines (Wawla-like info).")
    @Config.LangKey("chromatictooltips.config.hwyla.enabled")
    public static boolean enabled = true;

    @Config.Comment("Show the tool / harvest level of the block and whether the player can harvest it.")
    @Config.LangKey("chromatictooltips.config.hwyla.harvest")
    public static boolean harvest = true;

    @Config.Comment("Show block hardness.")
    @Config.LangKey("chromatictooltips.config.hwyla.hardness")
    public static boolean hardness = true;

    @Config.Comment("Show block blast resistance.")
    @Config.LangKey("chromatictooltips.config.hwyla.resistance")
    public static boolean resistance = false;

    @Config.Comment("Show emitted light level and redstone power.")
    @Config.LangKey("chromatictooltips.config.hwyla.lightAndPower")
    public static boolean lightAndPower = false;

    @Config.Comment("Show stored energy (Forge Energy capability). Needs the server side data, works in singleplayer / LAN.")
    @Config.LangKey("chromatictooltips.config.hwyla.energy")
    public static boolean energy = true;

    @Config.Comment("Show fluid tanks (fluid handler capability). Needs the server side data, works in singleplayer / LAN.")
    @Config.LangKey("chromatictooltips.config.hwyla.fluids")
    public static boolean fluids = true;

    @Config.Comment("Show growth of modded crops that expose an 'age' block property (Hwyla already does vanilla crops).")
    @Config.LangKey("chromatictooltips.config.hwyla.growth")
    public static boolean growth = true;

    @Config.Comment("Show AgriCraft crop information (plant, growth stage, stats).")
    @Config.LangKey("chromatictooltips.config.hwyla.agricraft")
    public static boolean agriCraft = true;

    @Config.Comment("Debug: show the NBT (as a string) of the tile entity under the cursor. Off by default.")
    @Config.LangKey("chromatictooltips.config.hwyla.blockNbt")
    public static boolean blockNbt = false;

    @Config.Comment("Maximum number of tooltip lines used by the block NBT output.")
    @Config.RangeInt(min = 1, max = 100)
    @Config.LangKey("chromatictooltips.config.hwyla.blockNbtMaxLines")
    public static int blockNbtMaxLines = 12;

}
