package com.slprime.chromatictooltips.util;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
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
                } catch (NoSuchFieldException ignored) {
                    // Try another mapping or the superclass.
                } catch (RuntimeException | LinkageError e) {
                    ChromaticTooltips.LOG.warn("Cannot access field {} in {}", name, c.getName(), e);
                    return null;
                }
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

    /** Keep fatal errors from optional mods visible even when reflection wraps them. */
    public static Object invoke(Method method, Object receiver, Object... args) throws ReflectiveOperationException {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) throw error;
            throw e;
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Field field, Object instance, T fallback) {
        if (field == null) return fallback;

        try {
            final Object value = field.get(instance);
            return value != null ? (T) value : fallback;
        } catch (IllegalAccessException | RuntimeException e) {
            return fallback;
        }
    }

}
