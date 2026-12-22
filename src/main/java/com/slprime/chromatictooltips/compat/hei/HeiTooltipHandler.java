package com.slprime.chromatictooltips.compat.hei;

import java.awt.Point;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidStack;

import com.slprime.chromatictooltips.TooltipHandler;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipRequest;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;

import com.slprime.chromatictooltips.component.SpaceComponent;

/** Routes HEI ingredients, including pinned previews and Mekanism gases. */
public final class HeiTooltipHandler {

    private HeiTooltipHandler() {}

    /**
     * Tooltips of the HEI ingredient list, bookmarks and recipe screen. The event alone cannot say which ingredient it
     * is for (fluids arrive as a filled bucket or as plain lines), so the ingredient under the mouse is asked from HEI.
     *
     * @return true when the tooltip was handed to the tooltip handler
     */
    public static boolean draw(ItemStack stack, List<String> lines, Point mouse) {

        if (lines == null || lines.isEmpty() || !HeiCompat.isLoaded()) {
            return false;
        }

        // Shift: HEI pins the recipe slot's tooltip and redraws it every frame at the pinned point, wherever the mouse
        // is; that tooltip is recognised by its position and takes its ingredient and grid from the pin
        final HeiCompat.Pinned pinned = HeiCompat.getPinned(mouse);

        if (pinned != null && !pinned.own) {
            // HEI also draws the tooltip of the grid cell under the mouse; the handler keeps one tooltip and the last
            // call wins its position, so it would drag the pinned tooltip after the mouse. Not drawn while pinned.
            return true;
        }

        final Object ingredient = pinned != null ? pinned.ingredient : HeiCompat.getHoveredIngredient();
        if (ingredient == null) return false;
        final HeiCompat.HoveredSlot slot = pinned == null ? HeiCompat.hoveredSlot(false, true) : null;
        final ITooltipComponent preview = pinned != null ? pinned.preview : slot != null ? slot.preview : null;
        final boolean recipeSlot = pinned != null || slot != null;

        final TooltipTarget target;
        final List<String> extras;
        if (ingredient instanceof FluidStack fluid) {
            if (!HeiCompat.isTooltipOfFluid(fluid, stack, lines)) return false;
            target = TooltipTarget.ofFluid(fluid);
            extras = HeiCompat.extraLinesForFluid(fluid, stack, lines);
        } else if (ingredient instanceof ItemStack hovered) {
            if (stack == null || stack.isEmpty() || (preview == null && !ItemStack.areItemsEqual(hovered, stack))) {
                return false;
            }
            target = TooltipTarget.ofItem(stack);
            extras = HeiCompat.extraLinesForItem(stack, lines);
        } else {
            final Object gas = GasCompat.gasOf(ingredient);
            if (gas == null || !matchesGas(gas, lines.get(0))) return false;
            target = TooltipTarget.ofGas(gas, GasCompat.nameOf(gas), GasCompat.amountOf(ingredient));
            extras = HeiCompat.extraLinesForGas(lines);
        }

        final TooltipLines tooltip = new TooltipLines(extras).recipeSlot(recipeSlot);
        if (preview != null) {
            tooltip.line(new SpaceComponent(4)).line(preview);
        }
        TooltipHandler.drawHoveringText(new TooltipRequest(null, target, tooltip, preview != null ? mouse : null));
        return true;
    }

    private static boolean matchesGas(Object gas, String firstLine) {
        final String title = TextFormatting.getTextWithoutFormattingCodes(firstLine);
        final String expected = TextFormatting.getTextWithoutFormattingCodes(GasCompat.localizedNameOf(gas));
        return title != null && expected != null && title.trim().equals(expected.trim());
    }
}
