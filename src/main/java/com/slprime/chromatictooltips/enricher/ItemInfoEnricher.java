package com.slprime.chromatictooltips.enricher;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.ForgeEventFactory;

import com.slprime.chromatictooltips.api.EnricherPlace;
import com.slprime.chromatictooltips.api.ITooltipEnricher;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.config.EnricherConfig;
import com.slprime.chromatictooltips.event.ItemInfoEnricherEvent;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class ItemInfoEnricher implements ITooltipEnricher {

    @Override
    public String sectionId() {
        return "itemInfo";
    }

    @Override
    public EnricherPlace place() {
        return EnricherPlace.BODY;
    }

    @Override
    public EnumSet<TooltipModifier> mode() {
        return EnumSet.of(TooltipModifier.NONE, TooltipModifier.SHIFT);
    }

    @Override
    public TooltipLines build(TooltipContext context) {

        if (!context.getTarget()
            .isItem()) {
            return null;
        }

        return new TooltipLines(getItemInformation(context.getTarget()));
    }

    public static List<Object> getItemInformation(TooltipTarget target) {
        final Minecraft mc = TooltipUtils.mc();
        final boolean advancedItemTooltips = mc.gameSettings.advancedItemTooltips;
        final ITooltipFlag flag = advancedItemTooltips ? ITooltipFlag.TooltipFlags.ADVANCED
            : ITooltipFlag.TooltipFlags.NORMAL;
        final List<String> tooltip = new ArrayList<>();
        final ItemStack stack = target.getItem()
            .copy();
        tooltip.add("Unnamed"); // temporary name added for information gathering

        try {
            // enchanted books list their enchantments in addInformation, they are drawn by the enchantment enricher
            if (!(stack.getItem() instanceof ItemEnchantedBook)) {
                stack.getItem()
                    .addInformation(stack, mc.world, tooltip, flag);
            }

            if (stack.hasTagCompound() && stack.getTagCompound()
                .hasKey("display", 10)) {
                addItemColorAndLore(stack, tooltip, advancedItemTooltips);
            }

            ForgeEventFactory.onItemTooltip(stack, mc.player, tooltip, flag);
        } catch (Exception e) {}

        if (!tooltip.isEmpty()) {
            tooltip.remove(0); // remove temporary name
        }

        removeDuplicateLines(stack, tooltip);

        final ItemInfoEnricherEvent event = new ItemInfoEnricherEvent(target, tooltip);
        TooltipUtils.postEvent(event);

        return event.tooltip;
    }

    protected static final String[] DUPLICATED_ATTRIBUTES = { "generic.attackDamage", "generic.attackSpeed",
        "generic.armor", "generic.armorToughness", "generic.knockbackResistance", "generic.maxHealth",
        "generic.movementSpeed" };

    /**
     * Drops lines that this mod already shows in another place: the mod name line of "Mod Name Tooltip" (the mod info
     * enricher shows it) and plain "+3.7 Attack Damage" style lines of mods such as Tinkers' Construct (the stats row
     * shows the attribute).
     */
    protected static void removeDuplicateLines(ItemStack stack, List<String> tooltip) {
        final String modName = EnricherConfig.modInfo.isEnabled() ? ModInfoEnricher.getModName(stack) : null;
        final List<Pattern> statPatterns = new ArrayList<>();
        // enchantments are drawn by the enchantment enricher, items that also print them in their own tooltip (Quark's Ancient Tome)
        final Set<String> enchantmentNames = new HashSet<>();

        try {
            for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack)
                .entrySet()) {
                if (entry.getKey() != null) {
                    final String name = TextFormatting
                        .getTextWithoutFormattingCodes(entry.getKey().getTranslatedName(entry.getValue()));
                    if (name != null) enchantmentNames.add(name.trim());
                }
            }
        } catch (RuntimeException | LinkageError ignored) {}

        for (String key : DUPLICATED_ATTRIBUTES) {
            if (hasAttribute(stack, key)) {
                statPatterns.add(
                    Pattern.compile(
                        "^[+-]?[\\d.,]+%?\\s*" + Pattern.quote(I18n.format("attribute.name." + key)) + "$",
                        Pattern.CASE_INSENSITIVE));
            }
        }

        tooltip.removeIf(line -> {
            final String plain = TextFormatting.getTextWithoutFormattingCodes(line);

            if (plain == null) return false;

            final String trimmed = plain.trim();

            if (modName != null && trimmed.equals(modName)) return true;

            if (enchantmentNames.contains(trimmed)) return true;

            for (Pattern pattern : statPatterns) {
                if (pattern.matcher(trimmed)
                    .matches()) return true;
            }

            return false;
        });
    }

    protected static boolean hasAttribute(ItemStack stack, String key) {
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (stack.getAttributeModifiers(slot)
                .containsKey(key)) {
                return true;
            }
        }

        return false;
    }

    protected static void addItemColorAndLore(ItemStack stack, List<String> arraylist, boolean advancedItemTooltips) {
        final NBTTagCompound nbttagcompound = stack.getTagCompound()
            .getCompoundTag("display");

        if (nbttagcompound.hasKey("color", 3)) {
            if (advancedItemTooltips) {
                arraylist.add(
                    "Color: #" + Integer.toHexString(nbttagcompound.getInteger("color"))
                        .toUpperCase());
            } else {
                arraylist.add(TextFormatting.ITALIC + I18n.format("item.dyed"));
            }
        }

        if (nbttagcompound.hasKey("Lore", 9)) {
            final NBTTagList nbttaglist1 = nbttagcompound.getTagList("Lore", 8);

            for (int j = 0; j < nbttaglist1.tagCount(); ++j) {
                arraylist.add(
                    TextFormatting.DARK_PURPLE + "" + TextFormatting.ITALIC + nbttaglist1.getStringTagAt(j));
            }
        }
    }

}
