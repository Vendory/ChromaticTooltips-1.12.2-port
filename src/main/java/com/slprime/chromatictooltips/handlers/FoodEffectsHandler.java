package com.slprime.chromatictooltips.handlers;

import java.lang.reflect.Field;

import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemFishFood;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.event.FoodEffectsEvent;
import com.slprime.chromatictooltips.util.ReflectUtil;

public class FoodEffectsHandler {

    // ItemFood keeps its effect in private fields, there is no accessor
    private static final Field FOOD_EFFECT = ReflectUtil.findField(ItemFood.class, "potionId", "field_77851_ca");
    private static final Field FOOD_PROBABILITY = ReflectUtil
        .findField(ItemFood.class, "potionEffectProbability", "field_77858_cd");

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFoodEffects(FoodEffectsEvent event) {
        final ItemStack stack = event.target.getItem();

        if (stack.getItem() instanceof ItemFood food) {

            if (food instanceof ItemAppleGold) {

                if (stack.getItemDamage() > 0) {
                    event.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 400, 1));
                    event.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 6000, 0));
                    event.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 6000, 0));
                    event.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 2400, 3));
                } else {
                    event.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 1));
                    event.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 2400, 0));
                }

            } else if (food instanceof ItemFishFood) {
                final ItemFishFood.FishType fishtype = ItemFishFood.FishType.byItemStack(stack);

                if (fishtype == ItemFishFood.FishType.PUFFERFISH) {
                    event.addPotionEffect(new PotionEffect(MobEffects.POISON, 1200, 3));
                    event.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 300, 2));
                    event.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 300, 1));
                }

                addDefaultFoodEffects(food, event);
            } else {
                addDefaultFoodEffects(food, event);
            }
        }
    }

    protected void addDefaultFoodEffects(ItemFood food, FoodEffectsEvent event) {
        final PotionEffect effect = ReflectUtil.get(FOOD_EFFECT, food, null);
        final float probability = ReflectUtil.get(FOOD_PROBABILITY, food, 0.0F);

        if (effect != null && probability > 0.0F) {
            event.addPotionEffect(new PotionEffect(effect), probability);
        }
    }

}
