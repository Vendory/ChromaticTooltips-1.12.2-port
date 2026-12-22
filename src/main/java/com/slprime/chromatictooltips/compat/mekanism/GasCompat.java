package com.slprime.chromatictooltips.compat.mekanism;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.Loader;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.util.ReflectUtil;

/**
 * Mekanism gases and slurries are not Forge fluids, so they are reached by reflection (no Mekanism classes are
 * imported, the mod is optional). Gives the name, tint and sprite that the palette of a gas tooltip is made from.
 */
public final class GasCompat {

    public static final String MOD_ID = "mekanism";

    private static final Object NOT_FOUND = new Object();
    private static final Map<String, Object> BY_NAME = new HashMap<>();

    private static boolean resolved = false;
    private static boolean available = false;
    private static Class<?> gasStackClass;
    private static Method gasStackGetGas;
    private static Method registeredGases;
    private static Method gasGetName;
    private static Method gasGetLocalizedName;
    private static Method gasGetTint;
    private static Method gasGetSprite;
    private static Method gasGetIcon;
    private static java.lang.reflect.Field gasStackAmount;

    private GasCompat() {}

    public static void clearCache() {
        BY_NAME.clear();
    }

    private static boolean init() {

        if (resolved) {
            return available;
        }

        resolved = true;

        if (!Loader.isModLoaded("mekanism")) {
            return false;
        }

        try {
            final Class<?> gas = Class.forName("mekanism.api.gas.Gas");
            gasStackClass = Class.forName("mekanism.api.gas.GasStack");
            gasStackGetGas = gasStackClass.getMethod("getGas");
            registeredGases = Class.forName("mekanism.api.gas.GasRegistry")
                .getMethod("getRegisteredGasses");
            gasGetName = gas.getMethod("getName");
            gasGetLocalizedName = gas.getMethod("getLocalizedName");
            gasGetTint = find(gas, "getTint");
            gasGetSprite = find(gas, "getSprite");
            gasGetIcon = find(gas, "getIcon");
            gasStackAmount = gasStackClass.getField("amount");
            available = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.warn("Mekanism gas API unavailable", e);
            available = false;
        }

        return available;
    }

    private static Method find(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The Gas of a gas stack (an HEI ingredient), or null when the object is not a gas stack. */
    public static Object gasOf(Object ingredient) {

        if (ingredient == null || !init() || !gasStackClass.isInstance(ingredient)) {
            return null;
        }

        try {
            return ReflectUtil.invoke(gasStackGetGas, ingredient);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Amount (mB) of a gas stack, 0 when unknown. */
    public static long amountOf(Object ingredient) {

        if (ingredient == null || !init() || !gasStackClass.isInstance(ingredient)) {
            return 0;
        }

        try {
            return ((Number) gasStackAmount.get(ingredient)).longValue();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return 0;
        }
    }

    /** Looks a gas up by its localized name ("Hydrogen", "Clean Silver Slurry"), or null. */
    public static Object findByLocalizedName(String name) {

        if (name == null || name.isEmpty() || !init()) {
            return null;
        }

        Object cached = BY_NAME.get(name);

        if (cached == null) {
            cached = NOT_FOUND;

            try {
                for (Object gas : (List<?>) ReflectUtil.invoke(registeredGases, null)) {
                    if (name.equals(strip(localizedNameOf(gas)))) {
                        cached = gas;
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}

            BY_NAME.put(name, cached);
        }

        return cached == NOT_FOUND ? null : cached;
    }

    public static String nameOf(Object gas) {
        try {
            return String.valueOf(ReflectUtil.invoke(gasGetName, gas));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return String.valueOf(gas);
        }
    }

    public static String localizedNameOf(Object gas) {
        try {
            return String.valueOf(ReflectUtil.invoke(gasGetLocalizedName, gas));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Tint of the gas (slurries are tinted ore colours); white when it has none. */
    public static int tintOf(Object gas) {
        try {
            if (gasGetTint != null) {
                final int tint = ((Number) ReflectUtil.invoke(gasGetTint, gas)).intValue() & 0xFFFFFF;
                return tint != 0 ? tint : 0xFFFFFF;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}

        return 0xFFFFFF;
    }

    /** The sprite the gas is drawn with, or null. */
    public static TextureAtlasSprite spriteOf(Object gas) {
        final TextureMap map = Minecraft.getMinecraft()
            .getTextureMapBlocks();

        try {
            if (gasGetSprite != null) {
                final Object sprite = ReflectUtil.invoke(gasGetSprite, gas);

                if (sprite instanceof TextureAtlasSprite && sprite != map.getMissingSprite()) {
                    return (TextureAtlasSprite) sprite;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}

        try {
            if (gasGetIcon != null) {
                final Object icon = ReflectUtil.invoke(gasGetIcon, gas);

                if (icon instanceof ResourceLocation) {
                    final TextureAtlasSprite sprite = map.getAtlasSprite(icon.toString());
                    return sprite != map.getMissingSprite() ? sprite : null;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}

        return null;
    }

    private static String strip(String text) {
        final String plain = text != null ? TextFormatting.getTextWithoutFormattingCodes(text) : null;
        return plain != null ? plain.trim() : "";
    }

}
