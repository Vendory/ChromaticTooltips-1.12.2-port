package com.slprime.chromatictooltips.config;

import net.minecraftforge.common.config.Config;
import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.util.TooltipUtils;

@Config(modid = ChromaticTooltips.MODID, name = ChromaticTooltips.MODID + "-enricher", category = "enricher")
public class EnricherConfig {

    public enum EnricherVisibility {

        OFF,
        ALWAYS,
        EXTENDED;

        public boolean isEnabled() {
            return switch (this) {
                case OFF -> false;
                case ALWAYS -> true;
                case EXTENDED -> TooltipUtils.mc().gameSettings.advancedItemTooltips;
            };
        }
    }

    @Config.Comment("Show hotkey tooltip information.")
    @Config.LangKey("chromatictooltips.config.enricher.hotkeysEnabled")
    public static EnricherVisibility hotkeys = EnricherVisibility.ALWAYS;

    @Config.Comment("Show attribute modifier information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.attributeModifierIconsEnabled")
    public static EnricherVisibility attributeModifierIcons = EnricherVisibility.ALWAYS;

    @Config.Comment("Show stack amount information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.stackAmountEnabled")
    public static EnricherVisibility stackAmount = EnricherVisibility.ALWAYS;

    @Config.Comment("Show burn time information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.burnTimeEnabled")
    public static EnricherVisibility burnTime = EnricherVisibility.ALWAYS;

    @Config.Comment("Show food information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.foodStatsEnabled")
    public static EnricherVisibility foodStats = EnricherVisibility.ALWAYS;

    @Config.Comment("Show food effect information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.foodEffectsEnabled")
    public static EnricherVisibility foodEffects = EnricherVisibility.ALWAYS;

    @Config.Comment("Show durability information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.durabilityEnabled")
    public static EnricherVisibility durability = EnricherVisibility.ALWAYS;

    @Config.Comment("Show ore dictionary information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.oreDictionaryEnabled")
    public static EnricherVisibility oreDictionary = EnricherVisibility.ALWAYS;

    @Config.Comment("Show enchantment icons in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.enchantmentIconsEnabled")
    public static EnricherVisibility enchantmentIcons = EnricherVisibility.ALWAYS;

    @Config.Comment("Show enchantment hint text in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.enchantmentHintEnabled")
    public static EnricherVisibility enchantmentHint = EnricherVisibility.ALWAYS;

    @Config.Comment("Show keyboard modifier hints in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.keyboardModifiersEnabled")
    public static EnricherVisibility keyboardModifiers = EnricherVisibility.ALWAYS;

    @Config.Comment("Show an icon before RF / FE values in energy lines.")
    @Config.LangKey("chromatictooltips.config.enricher.energyIconsEnabled")
    public static EnricherVisibility energyIcons = EnricherVisibility.ALWAYS;

    @Config.Comment("Show mod information in tooltips.")
    @Config.LangKey("chromatictooltips.config.enricher.modInfoEnabled")
    public static EnricherVisibility modInfo = EnricherVisibility.ALWAYS;

    @Config.Comment("Show item/fluid id information in tooltip titles.")
    @Config.LangKey("chromatictooltips.config.enricher.itemIdEnabled")
    public static EnricherVisibility itemId = EnricherVisibility.EXTENDED;

}
