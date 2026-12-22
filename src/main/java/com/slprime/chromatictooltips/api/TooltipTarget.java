package com.slprime.chromatictooltips.api;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

public class TooltipTarget {

    public static final TooltipTarget EMPTY = new TooltipTarget(null, null, 0, null, 0);

    private final ItemStack item;
    private final FluidStack fluid;

    private final long stackAmount;

    private final String gasName;
    private final Object gas;

    private final Fluid containedFluid;
    private final long containedFluidAmount;

    private TooltipTarget(ItemStack item, FluidStack fluid, long stackAmount, Fluid containedFluid,
        long containedFluidAmount) {
        this(item, fluid, stackAmount, containedFluid, containedFluidAmount, null, null);
    }

    private TooltipTarget(ItemStack item, FluidStack fluid, long stackAmount, Fluid containedFluid,
        long containedFluidAmount, Object gas, String gasName) {
        this.gas = gas;
        this.gasName = gasName;
        this.item = item != null && !item.isEmpty() ? item.copy() : null;
        this.fluid = fluid != null ? fluid.copy() : null;
        this.stackAmount = stackAmount;
        this.containedFluid = containedFluid;
        this.containedFluidAmount = containedFluidAmount;
    }

    public static TooltipTarget ofItem(ItemStack item, long stackAmount) {

        if (item == null || item.isEmpty()) {
            return TooltipTarget.EMPTY;
        }

        final FluidStack fluid = getFluid(item);

        if (fluid != null) {
            return new TooltipTarget(item, null, stackAmount, fluid.getFluid(), fluid.amount);
        } else {
            return new TooltipTarget(item, null, stackAmount, null, 0);
        }

    }

    public static TooltipTarget ofItem(ItemStack item) {

        if (item == null || item.isEmpty()) {
            return TooltipTarget.EMPTY;
        }

        return ofItem(item, item.getCount());
    }

    public static TooltipTarget ofFluid(FluidStack fluid, long stackAmount) {

        if (fluid == null) {
            return TooltipTarget.EMPTY;
        }

        return new TooltipTarget(null, fluid, stackAmount, null, 0);
    }

    public static TooltipTarget ofFluid(FluidStack fluid) {

        if (fluid == null) {
            return TooltipTarget.EMPTY;
        }

        return ofFluid(fluid, fluid.amount);
    }

    /** A Mekanism gas / slurry; only its colours are used, the rest of the tooltip comes from the lines. */
    public static TooltipTarget ofGas(Object gas, String name) {
        return ofGas(gas, name, 0);
    }

    public static TooltipTarget ofGas(Object gas, String name, long amount) {
        return new TooltipTarget(null, null, amount, null, 0, gas, name);
    }

    public boolean isGas() {
        return this.gasName != null;
    }

    public Object getGas() {
        return this.gas;
    }

    public String getGasName() {
        return this.gasName;
    }

    public TooltipTarget withContainedFluid(Fluid fluid, long amount) {
        return new TooltipTarget(item, this.fluid, stackAmount, fluid, amount, gas, gasName);
    }

    public TooltipTarget withContainedFluid(FluidStack fluid) {
        return fluid == null ? withContainedFluid(null, 0) : withContainedFluid(fluid.getFluid(), fluid.amount);
    }

    public TooltipTarget withStackAmount(long amount) {
        if (this.stackAmount == amount) return this;
        return new TooltipTarget(item, fluid, amount, containedFluid, containedFluidAmount, gas, gasName);
    }

    public long getStackAmount() {
        return this.stackAmount;
    }

    public Fluid getContainedFluid() {
        return this.containedFluid;
    }

    public long getContainedFluidAmount() {
        return this.containedFluidAmount;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public FluidStack getFluid() {
        return this.fluid;
    }

    public boolean isItem() {
        return this.item != null;
    }

    public boolean isFluidContainer() {
        return this.item != null && this.containedFluid != null;
    }

    public boolean isFluid() {
        return this.item == null && this.fluid != null;
    }

    protected static FluidStack getFluid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        try {
            // single-item copy, so that stacked containers are handled by the capability
            final ItemStack single = stack.copy();
            single.setCount(1);
            return FluidUtil.getFluidContained(single);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    public boolean equivalentTo(TooltipTarget other) {
        if (this == other) return true;
        if (other == null || containedFluid != other.containedFluid
            || containedFluidAmount != other.containedFluidAmount) return false;

        if (this.item != null || other.item != null) {
            if (this.item == null || other.item == null) return false;
            return isItemEqualWithNBT(this.item, other.item);
        }

        if (this.fluid != null || other.fluid != null) {
            if (this.fluid == null || other.fluid == null) return false;
            return this.fluid.isFluidEqual(other.fluid);
        }

        if (this.gasName != null || other.gasName != null) {
            return this.gasName != null && this.gasName.equals(other.gasName);
        }

        return true;
    }

    protected static boolean isItemEqualWithNBT(ItemStack stackA, ItemStack stackB) {
        if (stackA == stackB) return true;
        if (stackA == null || stackB == null || !stackA.isItemEqual(stackB)) return false;

        final net.minecraft.nbt.NBTTagCompound tagA = stackA.getTagCompound();
        final net.minecraft.nbt.NBTTagCompound tagB = stackB.getTagCompound();

        if (tagA != null && tagB != null) {
            return tagA.equals(tagB);
        }

        return (tagA == null || tagA.isEmpty()) && (tagB == null || tagB.isEmpty());
    }

}
