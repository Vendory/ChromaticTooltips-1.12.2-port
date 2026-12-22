package com.slprime.chromatictooltips.util;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

class ReflectUtilTest {

    public static void fail(boolean fatal) {
        if (fatal) throw new AssertionError("test error");
        throw new IllegalArgumentException("test exception");
    }

    @Test
    void reflectionDoesNotHideErrorsInsideInvocationExceptions() throws Exception {
        Method method = ReflectUtilTest.class.getMethod("fail", boolean.class);
        assertThrows(AssertionError.class, () -> ReflectUtil.invoke(method, null, true));
        assertThrows(InvocationTargetException.class, () -> ReflectUtil.invoke(method, null, false));
    }
}
