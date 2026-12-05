package com.slprime.chromatictooltips.config;

import net.minecraftforge.common.config.Config;

import com.slprime.chromatictooltips.ChromaticTooltips;

@Config(modid = ChromaticTooltips.MODID, name = ChromaticTooltips.MODID + "-general", category = "general")
public class GeneralConfig {

    @Config.Comment("Enable resource pack themes. This allows resource packs to define custom tooltip themes. Disabling this will prevent the game from loading any tooltip themes defined in resource packs.")
    @Config.LangKey("chromatictooltips.config.general.enabledResourcePackThemes")
    public static boolean enabledResourcePackThemes = true;

    @Config.Comment("Disabled tooltip animations.")
    @Config.LangKey("chromatictooltips.config.general.transformDisabled")
    public static boolean transformDisabled = false;

    @Config.Comment("Hide tooltip lines matching these patterns. Regexp are case insensitive.")
    @Config.LangKey("chromatictooltips.config.general.tooltipBlacklistLines")
    public static String[] tooltipBlacklistLines = new String[0];

    @Config.Comment("Scaling factor for tooltips. 0 = gui scale. Positive values increase the tooltip to the next scale steps, negative values decrease it.")
    @Config.LangKey("chromatictooltips.config.general.scaleFactor")
    @Config.RangeInt(min = -7, max = 7)
    public static int scaleFactor = 0;

    @Config.Comment("Maximum width of tooltips in scaled pixels. 0 = no limit.")
    @Config.LangKey("chromatictooltips.config.general.maxWidth")
    @Config.RangeInt(min = 0, max = 10000)
    public static int maxWidth = 0;

    @Config.Comment("Delay in milliseconds before showing tooltips.")
    @Config.LangKey("chromatictooltips.config.general.tooltipShowUpDelay")
    @Config.RangeInt(min = 0, max = 10000)
    public static int tooltipShowUpDelay = 0;

}
