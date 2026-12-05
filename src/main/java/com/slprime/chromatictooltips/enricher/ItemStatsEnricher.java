package com.slprime.chromatictooltips.enricher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.EntityEquipmentSlot;

import com.slprime.chromatictooltips.api.EnricherPlace;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.ITooltipEnricher;
import com.slprime.chromatictooltips.api.ItemStats;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.component.InlineComponent;
import com.slprime.chromatictooltips.config.EnricherConfig;
import com.slprime.chromatictooltips.event.AttributeEnricherEvent;
import com.slprime.chromatictooltips.event.FoodEffectsEvent;
import com.slprime.chromatictooltips.event.FoodStatsEvent;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class ItemStatsEnricher implements ITooltipEnricher {

    private static final Map<Class<?>, Boolean> durabilityDisplayCache = new ConcurrentHashMap<>();

    protected static final int PADDING = 4;
    protected static final String SECTION_ID = "stats";
    protected boolean showOnlyIcons = false;

    public ItemStatsEnricher(boolean showOnlyIcons) {
        this.showOnlyIcons = showOnlyIcons;
    }

    @Override
    public String sectionId() {
        return SECTION_ID + (this.showOnlyIcons ? ":icons" : "");
    }

    @Override
    public EnricherPlace place() {
        return EnricherPlace.BODY;
    }

    @Override
    public EnumSet<TooltipModifier> mode() {
        return this.showOnlyIcons ? EnumSet.of(TooltipModifier.NONE)
            : EnumSet.of(TooltipModifier.NONE, TooltipModifier.SHIFT);
    }

    protected boolean shownIcons(TooltipContext context) {
        return EnricherConfig.attributeModifierIcons.isEnabled() && context.getRenderer()
            .getEnricherModes(SECTION_ID + ":icons", EnumSet.of(TooltipModifier.NONE))
            .contains(context.getActiveModifier());
    }

    @Override
    public TooltipLines build(TooltipContext context) {

        if (!context.getTarget()
            .isItem() || this.showOnlyIcons && !EnricherConfig.attributeModifierIcons.isEnabled()) {
            return null;
        }

        final boolean shownIcons = !this.showOnlyIcons && shownIcons(context);
        final List<ItemStats> attributeModifiers = getAttributeModifiers(context.getTarget());
        final List<ITooltipComponent> attributeModifiersList = new ArrayList<>();

        for (final ItemStats attributeData : attributeModifiers) {
            if (this.showOnlyIcons && attributeData.hasIcon()) {
                attributeModifiersList.add(attributeData.getIconComponent());
            } else if (!this.showOnlyIcons && (!shownIcons || !attributeData.hasIcon())) {
                attributeModifiersList.add(attributeData.getTextComponent());
            }
        }

        if (this.showOnlyIcons && !attributeModifiersList.isEmpty()) {
            return new TooltipLines(new InlineComponent(Collections.singletonList(attributeModifiersList), PADDING, 0));
        } else {
            return new TooltipLines(attributeModifiersList);
        }

    }

    public static List<ItemStats> getAttributeModifiers(TooltipTarget target) {
        final ItemStack stack = target.getItem();
        final List<ItemStats> stats = new ArrayList<>();

        final Set<String> seen = new HashSet<>();
        boolean armorAdded = false;

        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            for (Map.Entry<String, AttributeModifier> entry : stack.getAttributeModifiers(slot)
                .entries()) {

                // the same modifier can be listed for several slots
                if (!seen.add(
                    entry.getKey() + entry.getValue()
                        .getID())) {
                    continue;
                }

                if ("generic.armor".equals(entry.getKey())) {
                    armorAdded = true;
                    stats.add(
                        new ItemStats.ArmorStats(
                            (int) Math.round(ItemStats.getModifiedAmount(entry.getValue(), stack))));
                } else {
                    addAttributeStats(stats, entry, stack);
                }
            }
        }

        if (!armorAdded && stack.getItem() instanceof ItemArmor armor) {
            stats.add(new ItemStats.ArmorStats(armor.damageReduceAmount));
        }

        addUnbreakableAttribute(stack, stats);

        if (EnricherConfig.durability.isEnabled()) {
            addDurabilityAttribute(stack, stats);
        }

        if (EnricherConfig.burnTime.isEnabled()) {
            addBurnTimeAttribute(stack, stats);
        }

        if (EnricherConfig.foodStats.isEnabled()) {
            addFoodStats(target, stats);
        }

        if (EnricherConfig.foodEffects.isEnabled()) {
            addFoodEffects(target, stats);
        }

        final AttributeEnricherEvent event = new AttributeEnricherEvent(target, stats);
        TooltipUtils.postEvent(event);

        Collections.sort(event.stats, (ItemStats a, ItemStats b) -> Double.compare(b.getOrder(), a.getOrder()));

        return event.stats;
    }

    private static void addAttributeStats(List<ItemStats> stats, Map.Entry<String, AttributeModifier> entry,
        ItemStack stack) {
        final String key = entry.getKey();
        final double amount = ItemStats.getModifiedAmount(entry.getValue(), stack);

        if ("generic.attackDamage".equals(key)) {
            stats.add(new ItemStats.AttackDamageStats(amount));
        } else if ("generic.maxHealth".equals(key)) {
            stats.add(new ItemStats.MaxHealthStats(amount));
        } else if ("generic.knockbackResistance".equals(key)) {
            stats.add(new ItemStats.KnockbackResistanceStats(amount));
        } else if ("generic.movementSpeed".equals(key)) {
            stats.add(new ItemStats.MovementSpeedStats(amount));
        } else if ("generic.attackSpeed".equals(key)) {
            stats.add(new ItemStats.AttackSpeedStats(amount));
        } else if ("generic.armorToughness".equals(key)) {
            stats.add(new ItemStats.ArmorToughnessStats(amount));
        } else {
            final ItemStats.StatsOperator operator = ItemStats.StatsOperator.fromOperation(
                entry.getValue()
                    .getOperation());
            stats.add(new ItemStats(I18n.format("attribute.name." + key), amount, operator, null));
        }
    }

    private static void addUnbreakableAttribute(ItemStack stack, List<ItemStats> stats) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .getBoolean("Unbreakable")) {
            stats.add(new ItemStats.UnbreakableStats());
        }
    }

    private static void addDurabilityAttribute(ItemStack stack, List<ItemStats> stats) {
        if (stack.isItemStackDamageable() && !stack.getHasSubtypes()
            && !stack.isStackable()
            && hasVanillaDurabilityDisplay(stack.getItem())) {
            final int maxDurability = stack.getMaxDamage();
            final int durability = maxDurability - stack.getItemDamage();
            stats.add(new ItemStats.DurabilityStats(durability, maxDurability));
        }
    }

    private static void addBurnTimeAttribute(ItemStack stack, List<ItemStats> stats) {
        final int burnTime = TileEntityFurnace.getItemBurnTime(stack);
        if (burnTime > 0) {
            stats.add(new ItemStats.BurnTimeStats(burnTime));
        }
    }

    private static void addFoodEffects(TooltipTarget target, List<ItemStats> stats) {
        final FoodEffectsEvent effectsEvent = new FoodEffectsEvent(target);

        if (!TooltipUtils.postEvent(effectsEvent)) {
            for (Map.Entry<PotionEffect, Float> entry : effectsEvent.effects.entrySet()) {
                stats.add(ItemStats.PotionEffectStats.of(entry.getKey(), entry.getValue()));
            }
        }
    }

    private static void addFoodStats(TooltipTarget target, List<ItemStats> stats) {
        final FoodStatsEvent statsEvent = new FoodStatsEvent(target);

        if (!TooltipUtils.postEvent(statsEvent) && statsEvent.hunger > 0) {
            stats.add(new ItemStats.HungerStats(statsEvent.hunger));

            if (statsEvent.saturationModifier > 0.0F) {
                stats.add(
                    new ItemStats.SaturationStats(
                        Math.min(20, statsEvent.hunger * statsEvent.saturationModifier * 2.0F)));
            }
        }

    }

    private static boolean hasVanillaDurabilityDisplay(Item item) {
        return durabilityDisplayCache.computeIfAbsent(item.getClass(), cls -> {
            final int maxDamage = item.getMaxDamage();
            if (maxDamage <= 0) return false;
            final int testDamage = Math.max(1, maxDamage / 2);
            final ItemStack testStack = new ItemStack(item);
            testStack.setItemDamage(testDamage);
            final double expected = (double) testDamage / maxDamage;
            final double actual = item.getDurabilityForDisplay(testStack);
            return Math.abs(actual - expected) < 0.01;
        });
    }

}
