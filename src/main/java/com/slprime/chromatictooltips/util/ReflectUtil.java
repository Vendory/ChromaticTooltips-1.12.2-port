package com.slprime.chromatictooltips.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.slprime.chromatictooltips.ChromaticTooltips;

/**
 * Reflection helper that tries several names (development mappings and SRG names), so no access
 * transformers are needed.
 */
public final class ReflectUtil {

    private ReflectUtil() {}

    public static Field findField(Class<?> clazz, String... names) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            for (String name : names) {
                try {
                    final Field field = c.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException ignored) {}
            }
        }

        ChromaticTooltips.LOG.warn("Unable to find field {} in {}", String.join("/", names), clazz.getName());
        return null;
    }

    public static Method findMethod(Class<?> clazz, Class<?>[] params, String... names) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            for (String name : names) {
                try {
                    final Method method = c.getDeclaredMethod(name, params);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {}
            }
        }

        ChromaticTooltips.LOG.warn("Unable to find method {} in {}", String.join("/", names), clazz.getName());
        return null;
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Field field, Object instance, T fallback) {
        if (field == null) return fallback;

        try {
            final Object value = field.get(instance);
            return value != null ? (T) value : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

}
