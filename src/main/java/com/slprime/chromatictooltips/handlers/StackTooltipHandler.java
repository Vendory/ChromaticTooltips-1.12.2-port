package com.slprime.chromatictooltips.handlers;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.TooltipHandler;
import com.slprime.chromatictooltips.compat.hei.HeiCompat;

/** Recovers the item for GUIs that only submit text to Forge. */
public final class StackTooltipHandler {

    private static final int RECORD_LIMIT = 16;
    private static final long RECORD_MAX_AGE_MS = 250;
    private static final Deque<ItemTooltipRecord> RECORDS = new ArrayDeque<>();

    private static final class ItemTooltipRecord {

        final ItemStack stack;
        final List<String> lines;
        final long time = System.currentTimeMillis();

        ItemTooltipRecord(ItemStack stack, List<String> lines) {
            this.stack = stack;
            this.lines = lines;
        }
    }

    /**
     * Remembers which stack the tooltip lines were built for. GUIs that keep only the lines (BetterQuesting panels)
     * call {@code drawHoveringText(List)} right after {@code ItemStack.getTooltip}, so the stack can be found again.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemTooltip(ItemTooltipEvent event) {
        final ItemStack stack = event.getItemStack();

        if (stack == null || stack.isEmpty()) {
            return;
        }

        synchronized (RECORDS) {
            RECORDS.addFirst(new ItemTooltipRecord(stack, event.getToolTip()));

            while (RECORDS.size() > RECORD_LIMIT) {
                RECORDS.removeLast();
            }
        }
    }

    public static boolean drawRecordedStackTooltip(ItemStack stack, List<String> lines) {

        if ((stack != null && !stack.isEmpty()) || lines == null || lines.isEmpty()) {
            return false;
        }

        final long now = System.currentTimeMillis();
        ItemStack found = null;

        synchronized (RECORDS) {
            for (ItemTooltipRecord record : RECORDS) {

                if (now - record.time > RECORD_MAX_AGE_MS) {
                    break;
                }

                if (record.lines == lines || record.lines.equals(lines)) {
                    found = record.stack;
                    break;
                }
            }
        }

        if (found == null) {
            return false;
        }

        try {
            TooltipHandler.drawHoveringText(found, HeiCompat.extraLinesForItem(found, lines));
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * Some mods (AE2 terminals) build the tooltip lines themselves and call {@code drawHoveringText(List, ...)}, so the
     * event carries no stack. When the first line is the name of the item in the hovered slot, the tooltip is drawn as
     * that item, and the lines the mod added are kept.
     */
    public static boolean drawHoveredSlotTooltip(ItemStack stack, List<String> lines) {

        if ((stack != null && !stack.isEmpty()) || lines == null || lines.isEmpty()) {
            return false;
        }

        final Minecraft mc = Minecraft.getMinecraft();

        if (!(mc.currentScreen instanceof GuiContainer)) {
            return false;
        }

        try {
            final Slot slot = ((GuiContainer) mc.currentScreen).getSlotUnderMouse();
            final ItemStack hovered = slot != null ? slot.getStack() : ItemStack.EMPTY;

            if (hovered.isEmpty()) {
                return false;
            }

            // advanced tooltips (F3+H) append " (#0326)" to the name line
            final String first = TextFormatting.getTextWithoutFormattingCodes(lines.get(0));
            final String name = TextFormatting.getTextWithoutFormattingCodes(hovered.getDisplayName());

            if (first == null || name == null || name.isEmpty() || !first.startsWith(name)) {
                return false;
            }

            TooltipHandler.drawHoveringText(hovered, HeiCompat.extraLinesForItem(hovered, lines));
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
