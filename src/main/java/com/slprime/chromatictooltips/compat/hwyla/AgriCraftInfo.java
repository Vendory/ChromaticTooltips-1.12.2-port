package com.slprime.chromatictooltips.compat.hwyla;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.Loader;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.util.ReflectUtil;

/**
 * AgriCraft (1.12.2) crop information for the Hwyla HUD.
 * <p>
 * AgriCraft is not a compile-time dependency: the crop tile entity is asked through reflection for the method
 * {@code addDisplayInfo(Consumer<String>)} (AgriCraft's own "displayable" interface that its debugger / Waila overlay
 * use). If the method is not found the AgriCraft lines are simply not added and nothing else is affected.
 */
public final class AgriCraftInfo {

    public static final String MOD_ID = "agricraft";
    private static final String PACKAGE = "com.infinityraider.agricraft";

    private static final Map<Class<?>, Method> METHODS = new HashMap<>();
    private static final Set<Class<?>> MISSING = new HashSet<>();
    private static final int STAT_MAX = 10;
    private static boolean failureLogged = false;

    private AgriCraftInfo() {}

    public static boolean isLoaded() {
        return Loader.isModLoaded(MOD_ID);
    }

    /**
     * @return true if the tile is an AgriCraft crop and its info was handled (even if every line was a duplicate)
     */
    public static boolean addInfo(TileEntity tile, NBTTagCompound synced, List<String> tooltip) {

        if (tile == null || !tile.getClass()
            .getName()
            .startsWith(PACKAGE)) {
            return false;
        }

        final List<String> stats = unanalyzedStats(tile, synced);
        final List<String> lines = new ArrayList<>();
        final Method method = findMethod(tile.getClass());
        boolean handled = !stats.isEmpty();

        if (method != null) {

            try {
                final Consumer<String> sink = line -> WawlaStyleProvider.add(lines, line);

                if (method.getParameterTypes()[0] == Consumer.class) {
                    ReflectUtil.invoke(method, tile, sink);
                } else {
                    final List<String> raw = new ArrayList<>();
                    ReflectUtil.invoke(method, tile, raw);
                    raw.forEach(sink);
                }

                handled = true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {

                if (!failureLogged) {
                    failureLogged = true;
                    ChromaticTooltips.LOG.warn("AgriCraft crop info failed (logged once)", e);
                }
            }
        }

        if (!stats.isEmpty()) {
            // same place where AgriCraft prints the stats of an analyzed plant: right after the "Growth: 12%" line
            int at = lines.size();

            for (int i = 0; i < lines.size(); i++) {

                if (lines.get(i)
                    .contains("%")) {
                    at = i + 1;
                    break;
                }
            }

            lines.addAll(at, stats);
        }

        lines.forEach(line -> WawlaStyleProvider.add(tooltip, line));

        return handled;
    }

    /**
     * Growth / gain / strength read straight from the crop NBT, in AgriCraft's own "- Growth: [1/10]" format but
     * in a muted grey. Only for plants that are not analyzed: analyzed ones get these lines from AgriCraft itself.
     */
    private static List<String> unanalyzedStats(TileEntity tile, NBTTagCompound synced) {
        final List<String> result = new ArrayList<>();
        NBTTagCompound nbt = synced != null && synced.hasKey("agri_growth") ? synced : null;

        if (nbt == null) {
            nbt = tile.writeToNBT(new NBTTagCompound());
        }

        if (!nbt.hasKey("agri_growth") || !nbt.hasKey("agri_gain")
            || !nbt.hasKey("agri_strength")
            || nbt.getInteger("agri_analyzed") != 0) {
            return result;
        }

        result.add(statLine("growth", nbt.getInteger("agri_growth")));
        result.add(statLine("gain", nbt.getInteger("agri_gain")));
        result.add(statLine("strength", nbt.getInteger("agri_strength")));

        return result;
    }

    private static String statLine(String key, int value) {
        return TextFormatting.GRAY + I18n.format("chromatictooltips.hwyla.agri." + key, value, STAT_MAX);
    }

    private static Method findMethod(Class<?> type) {

        if (MISSING.contains(type)) {
            return null;
        }

        Method found = METHODS.get(type);

        if (found == null) {
            found = search(type);

            if (found == null) {
                MISSING.add(type);
                return null;
            }

            METHODS.put(type, found);
        }

        return found;
    }

    private static Method search(Class<?> type) {

        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            final Method own = match(c);

            if (own != null) return own;

            for (Class<?> iface : c.getInterfaces()) {
                final Method viaInterface = searchInterface(iface);

                if (viaInterface != null) return viaInterface;
            }
        }

        return null;
    }

    private static Method searchInterface(Class<?> iface) {
        final Method own = match(iface);

        if (own != null) return own;

        for (Class<?> parent : iface.getInterfaces()) {
            final Method found = searchInterface(parent);

            if (found != null) return found;
        }

        return null;
    }

    private static Method match(Class<?> c) {

        for (Method m : c.getDeclaredMethods()) {

            if (m.getName()
                .equals("addDisplayInfo") && m.getParameterCount() == 1
                && (m.getParameterTypes()[0] == Consumer.class || m.getParameterTypes()[0] == List.class)) {
                m.setAccessible(true);
                return m;
            }
        }

        return null;
    }

}
