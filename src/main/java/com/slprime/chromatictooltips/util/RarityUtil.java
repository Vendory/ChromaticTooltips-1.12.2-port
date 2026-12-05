package com.slprime.chromatictooltips.util;

import java.lang.reflect.Field;

import net.minecraft.item.EnumRarity;
import net.minecraft.util.text.TextFormatting;

/** Field names of EnumRarity differ between mappings, so they are looked up by type. */
public final class RarityUtil {

    private static final Field COLOR = findFieldByType(TextFormatting.class);
    private static final Field NAME = findFieldByType(String.class);

    private RarityUtil() {}

    private static Field findFieldByType(Class<?> type) {
        for (Field field : EnumRarity.class.getDeclaredFields()) {
            if (field.getType() == type && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                return field;
            }
        }

        return null;
    }

    public static TextFormatting getColor(EnumRarity rarity) {
        final TextFormatting color = ReflectUtil.get(COLOR, rarity, null);

        if (color != null) return color;

        switch (rarity.name()) {
            case "UNCOMMON":
                return TextFormatting.YELLOW;
            case "RARE":
                return TextFormatting.AQUA;
            case "EPIC":
                return TextFormatting.LIGHT_PURPLE;
            default:
                return TextFormatting.WHITE;
        }
    }

    public static String getName(EnumRarity rarity) {
        return ReflectUtil.get(NAME, rarity, rarity.name().toLowerCase());
    }

}
