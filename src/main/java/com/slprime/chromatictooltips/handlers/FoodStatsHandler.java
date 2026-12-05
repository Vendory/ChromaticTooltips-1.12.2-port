package com.slprime.chromatictooltips.handlers;

import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.event.FoodStatsEvent;

public class FoodStatsHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFoodStats(FoodStatsEvent event) {
        final ItemStack stack = event.target.getItem();

        if (stack.getItem() instanceof ItemFood food) {
            event.hunger = food.getHealAmount(stack);
            event.saturationModifier = food.getSaturationModifier(stack);
        }
    }

}
