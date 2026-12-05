package com.slprime.chromatictooltips.config;

import net.minecraftforge.common.config.Config;
import com.slprime.chromatictooltips.ChromaticTooltips;

@Config(modid = ChromaticTooltips.MODID, name = ChromaticTooltips.MODID + "-stackamount", category = "stackamount")
public class StackAmountConfig {

    @Config.Comment("Include container inventory when calculating stack amounts.")
    @Config.LangKey("chromatictooltips.config.stackamount.includeContainerInventory")
    public static boolean includeContainerInventory = true;

    @Config.Comment("Hide stack amount when the stack size is below the item's max stack size.")
    @Config.LangKey("chromatictooltips.config.stackamount.hideWhenBelowMaxStackSize")
    public static boolean hideWhenBelowMaxStackSize = true;

    @Config.Comment("Threshold for compact formatting of item stack amounts (10^N).")
    @Config.LangKey("chromatictooltips.config.stackamount.itemCompactThreshold")
    public static int itemCompactThreshold = 6;

    @Config.Comment("Threshold for compact formatting of fluid amounts (10^N).")
    @Config.LangKey("chromatictooltips.config.stackamount.fluidCompactThreshold")
    public static int fluidCompactThreshold = 9;

}
