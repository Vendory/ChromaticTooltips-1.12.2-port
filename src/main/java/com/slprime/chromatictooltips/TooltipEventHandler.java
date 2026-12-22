package com.slprime.chromatictooltips;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.compat.hei.HeiTooltipHandler;
import com.slprime.chromatictooltips.handlers.StackTooltipHandler;
import com.slprime.chromatictooltips.handlers.TankTooltipHandler;
import com.slprime.chromatictooltips.util.ForgeTooltipBridge;

/**
 * Replaces the vanilla / Forge tooltip drawing. In 1.12.2 every tooltip goes through
 * {@code GuiUtils.drawHoveringText}, which posts a cancellable {@link RenderTooltipEvent.Pre}.
 * Cancelling it is enough, so no mixins are required.
 */
public class TooltipEventHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderTooltipPre(RenderTooltipEvent.Pre event) {
        final ItemStack stack = event.getStack();
        final List<String> lines = event.getLines();

        ForgeTooltipBridge.remember(stack, lines, event.getFontRenderer());

        // Keep this priority: HEI pins take precedence over recovered stacks and plain tank text.
        if (HeiTooltipHandler.draw(stack, lines, new java.awt.Point(event.getX(), event.getY()))
            || StackTooltipHandler.drawRecordedStackTooltip(stack, lines)
            || StackTooltipHandler.drawHoveredSlotTooltip(stack, lines)
            || TankTooltipHandler.draw(stack, lines)) {
            event.setCanceled(true);
            return;
        }

        if (stack != null && !stack.isEmpty()) {
            TooltipHandler.drawHoveringText(stack, getContextLines(stack));
        } else if (lines != null && !lines.isEmpty()) {
            TooltipHandler.drawHoveringText(lines);
        }

        event.setCanceled(true);
    }

    /**
     * Creative "search" tab shows the creative tab the item belongs to.
     */
    protected static List<String> getContextLines(ItemStack stack) {
        final Minecraft mc = Minecraft.getMinecraft();

        if (!(mc.currentScreen instanceof GuiContainerCreative)) {
            return Collections.emptyList();
        }

        final int tabIndex = ((GuiContainerCreative) mc.currentScreen).getSelectedTabIndex();

        if (tabIndex < 0 || tabIndex >= CreativeTabs.CREATIVE_TAB_ARRAY.length
            || CreativeTabs.CREATIVE_TAB_ARRAY[tabIndex] != CreativeTabs.SEARCH) {
            return Collections.emptyList();
        }

        final List<String> textLines = new ArrayList<>();
        CreativeTabs creativetabs = stack.getItem()
            .getCreativeTab();

        if (creativetabs == null && stack.getItem() == Items.ENCHANTED_BOOK) {
            final Map<Enchantment, Integer> map = EnchantmentHelper.getEnchantments(stack);

            if (map.size() == 1) {
                final Enchantment enchantment = map.keySet()
                    .iterator()
                    .next();

                for (CreativeTabs tab : CreativeTabs.CREATIVE_TAB_ARRAY) {
                    if (tab.hasRelevantEnchantmentType(enchantment.type)) {
                        creativetabs = tab;
                        break;
                    }
                }
            }
        }

        if (creativetabs != null) {
            textLines
                .add("" + TextFormatting.BOLD + TextFormatting.BLUE + I18n.format("itemGroup." + creativetabs.getTabLabel()));
        }

        return textLines;
    }

}
