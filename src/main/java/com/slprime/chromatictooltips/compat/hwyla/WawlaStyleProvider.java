package com.slprime.chromatictooltips.compat.hwyla;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockStem;
import net.minecraft.block.IGrowable;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.config.HwylaConfig;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;

/**
 * Wawla-like extra lines for the Hwyla HUD: harvestability, hardness, resistance, light / redstone, stored energy,
 * fluid tanks, growth of modded crops and AgriCraft crops. Hwyla draws the lines, {@link HwylaCompat} frames them.
 */
public class WawlaStyleProvider implements IWailaDataProvider {

    private static final String TAG_ENERGY = "ctt_energy";
    private static final String TAG_ENERGY_MAX = "ctt_energy_max";
    private static final String TAG_TANKS = "ctt_tanks";

    private static boolean failureLogged = false;

    // ---------------------------------------------------------------- Hwyla API

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return ItemStack.EMPTY;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tooltip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tooltip;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {

        if (!HwylaConfig.enabled) {
            return tooltip;
        }

        try {
            final World world = accessor.getWorld();
            final BlockPos pos = accessor.getPosition();

            if (world == null || pos == null) {
                return tooltip;
            }

            final IBlockState state = world.getBlockState(pos);
            final Block block = state.getBlock();
            final TileEntity tile = accessor.getTileEntity();

            if (HwylaConfig.agriCraft && AgriCraftInfo.isLoaded() && AgriCraftInfo.addInfo(tile, accessor.getNBTData(), tooltip)) {
                // an AgriCraft crop: the crop lines replace the generic block lines
                return tooltip;
            }

            if (HwylaConfig.growth) {
                addGrowth(tooltip, state, block);
            }

            if (HwylaConfig.harvest) {
                addHarvest(tooltip, world, pos, state, block, accessor.getPlayer());
            }

            if (HwylaConfig.hardness) {
                final float hardness = state.getBlockHardness(world, pos);

                add(
                    tooltip,
                    hardness < 0 ? I18n.format("chromatictooltips.hwyla.unbreakable")
                        : I18n.format("chromatictooltips.hwyla.hardness", format(hardness)));
            }

            if (HwylaConfig.resistance) {
                add(
                    tooltip,
                    I18n.format(
                        "chromatictooltips.hwyla.resistance",
                        format(block.getExplosionResistance(world, pos, null, null))));
            }

            if (HwylaConfig.lightAndPower) {
                final int light = state.getLightValue(world, pos);
                final int power = world.getStrongPower(pos);

                if (light > 0) {
                    add(tooltip, I18n.format("chromatictooltips.hwyla.light", light));
                }

                if (power > 0) {
                    add(tooltip, I18n.format("chromatictooltips.hwyla.power", power));
                }
            }

            if (tile != null) {
                final NBTTagCompound data = accessor.getNBTData();

                if (HwylaConfig.energy) {
                    addEnergy(tooltip, tile, data);
                }

                if (HwylaConfig.fluids) {
                    addFluids(tooltip, tile, data);
                }

                if (HwylaConfig.blockNbt) {
                    addNbt(tooltip, tile, data);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            logFailure(e);
        }

        return tooltip;
    }

    /**
     * Server side: copy the energy and the tanks of the tile into the sync tag, the client tile usually has neither.
     */
    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world,
        BlockPos pos) {

        if (tile == null) {
            return tag;
        }

        try {
            if (tile.hasCapability(CapabilityEnergy.ENERGY, null)) {
                final IEnergyStorage energy = tile.getCapability(CapabilityEnergy.ENERGY, null);

                if (energy != null && energy.getMaxEnergyStored() > 0) {
                    tag.setInteger(TAG_ENERGY, energy.getEnergyStored());
                    tag.setInteger(TAG_ENERGY_MAX, energy.getMaxEnergyStored());
                }
            }

            if (tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)) {
                final IFluidHandler handler = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);

                if (handler != null) {
                    tag.setTag(TAG_TANKS, writeTanks(handler.getTankProperties()));
                }
            }
        } catch (RuntimeException | LinkageError e) {
            logFailure(e);
        }

        return tag;
    }

    // ---------------------------------------------------------------- lines

    private static void addHarvest(List<String> tooltip, World world, BlockPos pos, IBlockState state, Block block,
        EntityPlayer player) {

        if (state.getBlockHardness(world, pos) < 0) {
            return;
        }

        final String tool = block.getHarvestTool(state);
        final int level = block.getHarvestLevel(state);
        final boolean canHarvest = player != null && ForgeHooks.canHarvestBlock(block, player, world, pos);

        final String toolName = tool != null ? tool : I18n.format("chromatictooltips.hwyla.tool.any");
        final String levelPart = tool != null && level >= 0 ? " (" + level + ")" : "";
        final TextFormatting color = canHarvest ? TextFormatting.GREEN : TextFormatting.RED;
        final String mark = canHarvest ? "\u2714" : "\u2718";

        add(tooltip, I18n.format("chromatictooltips.hwyla.harvest", toolName + levelPart) + " " + color + mark);
    }

    /**
     * Hwyla already shows vanilla crops, stems and nether wart; this covers the other growable blocks with an "age"
     * property.
     */
    private static void addGrowth(List<String> tooltip, IBlockState state, Block block) {

        if (!(block instanceof IGrowable) || block instanceof BlockCrops
            || block instanceof BlockStem
            || block instanceof BlockNetherWart) {
            return;
        }

        for (IProperty<?> property : state.getPropertyKeys()) {

            if (property instanceof PropertyInteger integer && "age".equals(property.getName())) {
                final int value = state.getValue(integer);
                final int max = Collections.max(integer.getAllowedValues());

                if (max > 0) {
                    add(
                        tooltip,
                        I18n.format("chromatictooltips.hwyla.growth", value * 100 / max + "% (" + value + "/" + max + ")"));
                }

                return;
            }
        }
    }

    private static void addEnergy(List<String> tooltip, TileEntity tile, NBTTagCompound data) {
        int stored = 0;
        int max = 0;

        if (data != null && data.hasKey(TAG_ENERGY_MAX)) {
            stored = data.getInteger(TAG_ENERGY);
            max = data.getInteger(TAG_ENERGY_MAX);
        } else if (tile.hasCapability(CapabilityEnergy.ENERGY, null)) {
            final IEnergyStorage energy = tile.getCapability(CapabilityEnergy.ENERGY, null);

            if (energy != null) {
                stored = energy.getEnergyStored();
                max = energy.getMaxEnergyStored();
            }
        }

        if (max > 0) {
            add(tooltip, I18n.format("chromatictooltips.hwyla.energy", stored + " / " + max + " FE"));
        }
    }

    private static void addFluids(List<String> tooltip, TileEntity tile, NBTTagCompound data) {
        IFluidTankProperties[] tanks = null;

        if (data != null && data.hasKey(TAG_TANKS)) {
            readTanks(tooltip, data.getTagList(TAG_TANKS, 10));
            return;
        }

        if (tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)) {
            final IFluidHandler handler = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            tanks = handler != null ? handler.getTankProperties() : null;
        }

        if (tanks == null) {
            return;
        }

        for (IFluidTankProperties tank : tanks) {
            final FluidStack contents = tank.getContents();

            addTankLine(tooltip, contents != null ? contents.getLocalizedName() : null, contents != null ? contents.amount : 0,
                tank.getCapacity());
        }
    }

    /**
     * Debug output: the NBT of the tile as one string split into tooltip lines. Hwyla's synced data (the server
     * side tile NBT) is preferred, the client tile is the fallback.
     */
    private static void addNbt(List<String> tooltip, TileEntity tile, NBTTagCompound data) {
        NBTTagCompound nbt;

        if (data != null && !data.isEmpty()) {
            nbt = data.copy();
        } else {
            nbt = tile.writeToNBT(new NBTTagCompound());
        }

        nbt.removeTag(TAG_ENERGY);
        nbt.removeTag(TAG_ENERGY_MAX);
        nbt.removeTag(TAG_TANKS);

        final String text = nbt.toString();
        final int chunk = 48;
        int lines = 0;

        for (int i = 0; i < text.length(); i += chunk) {

            if (lines++ >= HwylaConfig.blockNbtMaxLines) {
                tooltip.add(TextFormatting.DARK_GRAY + "... (" + text.length() + " chars)");
                return;
            }

            tooltip.add(TextFormatting.GRAY + text.substring(i, Math.min(text.length(), i + chunk)));
        }
    }

    private static net.minecraft.nbt.NBTTagList writeTanks(IFluidTankProperties[] tanks) {
        final net.minecraft.nbt.NBTTagList list = new net.minecraft.nbt.NBTTagList();

        for (IFluidTankProperties tank : tanks) {
            final NBTTagCompound entry = new NBTTagCompound();
            final FluidStack contents = tank.getContents();

            entry.setInteger("capacity", tank.getCapacity());

            if (contents != null) {
                entry.setString("fluid", contents.getFluid().getName());
                entry.setInteger("amount", contents.amount);
            }

            list.appendTag(entry);
        }

        return list;
    }

    private static void readTanks(List<String> tooltip, net.minecraft.nbt.NBTTagList list) {

        for (int i = 0; i < list.tagCount(); i++) {
            final NBTTagCompound entry = list.getCompoundTagAt(i);
            String name = null;

            if (entry.hasKey("fluid")) {
                final net.minecraftforge.fluids.Fluid fluid = net.minecraftforge.fluids.FluidRegistry
                    .getFluid(entry.getString("fluid"));

                if (fluid != null) {
                    name = fluid.getLocalizedName(new FluidStack(fluid, 1));
                }
            }

            addTankLine(tooltip, name, entry.getInteger("amount"), entry.getInteger("capacity"));
        }
    }

    private static void addTankLine(List<String> tooltip, String name, int amount, int capacity) {

        if (capacity <= 0) {
            return;
        }

        add(
            tooltip,
            I18n.format(
                "chromatictooltips.hwyla.tank",
                name != null ? name : I18n.format("chromatictooltips.hwyla.tank.empty"),
                amount + " / " + capacity + " mB"));
    }

    // ---------------------------------------------------------------- helpers

    /** Adds the line unless an identical one (ignoring colours) is already there, e.g. from Hwyla or AgriCraft. */
    static void add(List<String> tooltip, String line) {
        final String plain = TextFormatting.getTextWithoutFormattingCodes(line);

        for (String existing : tooltip) {
            if (plain != null && plain.equals(TextFormatting.getTextWithoutFormattingCodes(existing))) {
                return;
            }
        }

        tooltip.add(line);
    }

    private static String format(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format("%.1f", value);
    }

    private static void logFailure(Throwable e) {
        if (!failureLogged) {
            failureLogged = true;
            ChromaticTooltips.LOG.warn("Extra Hwyla lines failed (logged once)", e);
        }
    }

}
