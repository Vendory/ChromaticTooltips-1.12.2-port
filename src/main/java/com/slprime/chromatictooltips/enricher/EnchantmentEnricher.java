package com.slprime.chromatictooltips.enricher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.util.text.TextFormatting;

import com.slprime.chromatictooltips.api.EnchantmentData;
import com.slprime.chromatictooltips.api.EnricherPlace;
import com.slprime.chromatictooltips.api.ITooltipEnricher;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.component.EnchantmentComponent;
import com.slprime.chromatictooltips.config.EnricherConfig;
import com.slprime.chromatictooltips.event.EnchantmentEnricherEvent;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class EnchantmentEnricher implements ITooltipEnricher {

    protected static final Map<EnumEnchantmentType, TextFormatting> enchantmentColors = new HashMap<>();
    protected static final Map<EnumEnchantmentType, String> enchantmentIcons = new HashMap<>();

    static {
        enchantmentColors.put(EnumEnchantmentType.ARMOR, TextFormatting.GOLD);
        enchantmentColors.put(EnumEnchantmentType.ARMOR_FEET, TextFormatting.DARK_GREEN);
        enchantmentColors.put(EnumEnchantmentType.ARMOR_LEGS, TextFormatting.DARK_PURPLE);
        enchantmentColors.put(EnumEnchantmentType.ARMOR_CHEST, TextFormatting.LIGHT_PURPLE);
        enchantmentColors.put(EnumEnchantmentType.ARMOR_HEAD, TextFormatting.AQUA);
        enchantmentColors.put(EnumEnchantmentType.BOW, TextFormatting.BLUE);
        enchantmentColors.put(EnumEnchantmentType.WEAPON, TextFormatting.DARK_RED);
        enchantmentColors.put(EnumEnchantmentType.FISHING_ROD, TextFormatting.DARK_AQUA);
        enchantmentColors.put(EnumEnchantmentType.DIGGER, TextFormatting.GREEN);

        enchantmentIcons.put(EnumEnchantmentType.ARMOR, "chestplate");
        enchantmentIcons.put(EnumEnchantmentType.ARMOR_FEET, "boots");
        enchantmentIcons.put(EnumEnchantmentType.ARMOR_LEGS, "leggings");
        enchantmentIcons.put(EnumEnchantmentType.ARMOR_CHEST, "chestplate");
        enchantmentIcons.put(EnumEnchantmentType.ARMOR_HEAD, "helmet");
        enchantmentIcons.put(EnumEnchantmentType.BOW, "bow");
        enchantmentIcons.put(EnumEnchantmentType.WEAPON, "sword");
        enchantmentIcons.put(EnumEnchantmentType.FISHING_ROD, "fishing");
        enchantmentIcons.put(EnumEnchantmentType.DIGGER, "pickaxe");
    }

    @Override
    public String sectionId() {
        return "enchantments";
    }

    @Override
    public EnricherPlace place() {
        return EnricherPlace.BODY;
    }

    @Override
    public EnumSet<TooltipModifier> mode() {
        return EnumSet.of(TooltipModifier.NONE);
    }

    @Override
    public TooltipLines build(TooltipContext context) {

        if (!context.getTarget()
            .isItem()) {
            return null;
        }

        final List<EnchantmentData> enchantments = getEnchantments(context.getTarget());
        final TooltipLines enchantmentsList = new TooltipLines();

        for (final EnchantmentData enchantmentData : enchantments) {
            enchantmentsList.line(createEnchantmentComponent(enchantmentData));
        }

        return enchantmentsList;
    }

    public static List<EnchantmentData> getEnchantments(TooltipTarget target) {
        final List<EnchantmentData> enchantmentList = new ArrayList<>();

        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(target.getItem())
            .entrySet()) {
            if (entry.getKey() != null) {
                enchantmentList.add(new EnchantmentData(entry.getKey(), entry.getValue()));
            }
        }

        final EnchantmentEnricherEvent event = new EnchantmentEnricherEvent(target, enchantmentList);
        TooltipUtils.postEvent(event);

        Collections.sort(
            event.enchantments,
            (EnchantmentData a, EnchantmentData b) -> a.enchantment.type.compareTo(b.enchantment.type));

        for (EnchantmentData enchantmentData : event.enchantments) {
            if (enchantmentData.hint.isEmpty()) {
                final String hintKey = enchantmentData.enchantment.getName() + ".hint";

                if (!hintKey.equals(I18n.format(hintKey))) {
                    enchantmentData.hint.add(I18n.format(hintKey));
                }
            }
        }

        return event.enchantments;
    }

    protected EnchantmentComponent createEnchantmentComponent(EnchantmentData enchantmentData) {
        final String icon = enchantmentIcons.getOrDefault(enchantmentData.enchantment.type, "star");
        final TextFormatting color = enchantmentColors
            .getOrDefault(enchantmentData.enchantment.type, TextFormatting.YELLOW);
        final List<String> hint = EnricherConfig.enchantmentHint.isEnabled() ? enchantmentData.hint
            : Collections.emptyList();

        return new EnchantmentComponent(
            "enchantments/" + icon + ".png",
            TooltipUtils
                .applyBaseColorIfAbsent(enchantmentData.enchantment.getTranslatedName(enchantmentData.level), color),
            hint);
    }

}
