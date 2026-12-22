package com.slprime.chromatictooltips.compat.hei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.util.TooltipRenderUtils;

/**
 * Own grid of the items a recipe slot accepts, used when HEI gives no ready preview for the slot. No HEI classes.
 */
public class VariantGridComponent implements ITooltipComponent {

    private static final int CELL = 18;
    private static final int MAX_COLUMNS = 9;
    private static final int MAX_ITEMS = 45;

    private final List<Object> items;

    /** Distinct items and fluids of the list, or null when there are fewer than two of them. */
    static ITooltipComponent of(List<?> all) {

        if (all == null) {
            return null;
        }

        final List<Object> distinct = new ArrayList<>();

        for (Object o : all) {
            Object copy = null;

            if (o instanceof ItemStack stack && !stack.isEmpty()) {
                copy = stack.copy();
                ((ItemStack) copy).setCount(1);
            } else if (o instanceof FluidStack fluid) {
                copy = fluid.copy();
            }

            if (copy != null && !contains(distinct, copy)) {
                distinct.add(copy);
                if (distinct.size() == MAX_ITEMS) break;
            }
        }

        return distinct.size() > 1 ? new VariantGridComponent(distinct) : null;
    }

    private static boolean same(Object a, Object b) {

        if (a instanceof ItemStack x && b instanceof ItemStack y) {
            return ItemStack.areItemsEqual(x, y) && ItemStack.areItemStackTagsEqual(x, y);
        }

        if (a instanceof FluidStack x && b instanceof FluidStack y) {
            return x.isFluidEqual(y);
        }

        return false;
    }

    private static boolean contains(List<Object> list, Object o) {

        for (Object other : list) {
            if (same(other, o)) {
                return true;
            }
        }

        return false;
    }

    private VariantGridComponent(List<Object> items) {
        this.items = items;
    }

    private int columns() {
        return Math.min(MAX_COLUMNS, this.items.size());
    }

    @Override
    public int getWidth() {
        return columns() * CELL;
    }

    @Override
    public int getHeight() {
        return (this.items.size() + MAX_COLUMNS - 1) / MAX_COLUMNS * CELL;
    }

    @Override
    public int getSpacing() {
        return 4;
    }

    @Override
    public void draw(int x, int y, int availableWidth, TooltipContext context) {
        final int columns = columns();

        for (int i = 0; i < this.items.size(); i++) {
            final Object item = this.items.get(i);

            GlStateManager.pushMatrix();
            GlStateManager.translate(x + (i % columns) * CELL + 1, y + i / columns * CELL + 1, 0);

            try {
                if (item instanceof ItemStack stack) {
                    TooltipRenderUtils.drawItemStack(stack, 0, false);
                } else if (item instanceof FluidStack fluid) {
                    TooltipRenderUtils.drawFluidStack(fluid, 0);
                }
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    @Override
    public int hashCode() {
        return this.items.size() * 31 + (this.items.isEmpty() ? 0 : String.valueOf(this.items.get(0)).hashCode());
    }

    @Override
    public boolean equals(Object obj) {

        if (!(obj instanceof VariantGridComponent other) || other.items.size() != this.items.size()) {
            return false;
        }

        for (int i = 0; i < this.items.size(); i++) {
            if (!same(this.items.get(i), other.items.get(i))) {
                return false;
            }
        }

        return true;
    }

}
