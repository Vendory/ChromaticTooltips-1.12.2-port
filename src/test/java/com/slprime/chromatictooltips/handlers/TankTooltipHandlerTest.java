package com.slprime.chromatictooltips.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

class TankTooltipHandlerTest {

    @Test
    void inlineTankKeepsNameAndCapacity() {
        TankTooltipHandler.Tank tank = TankTooltipHandler.parse(Arrays.asList("§bWater [1,000 / 10,000 mB]", "extra"));
        assertEquals("Water", tank.name);
        assertEquals(1000, tank.amount);
        assertEquals(Long.valueOf(10000), tank.capacity);
        assertEquals(1, tank.extrasFrom);
    }

    @Test
    void recognizesTwoLinesAndLocalizedSeparators() {
        TankTooltipHandler.Tank tank = TankTooltipHandler.parse(Arrays.asList("Жидкий азот", "§71\u00a0234 mB"));
        assertEquals("Жидкий азот", tank.name);
        assertEquals(1234, tank.amount);
        assertNull(tank.capacity);
        assertEquals(2, tank.extrasFrom);
    }

    @Test
    void unrelatedTextAndOverflowFallBackToPlainTooltip() {
        assertNull(TankTooltipHandler.parse(Collections.singletonList("Water: 2147483648 mB")));
        assertNull(TankTooltipHandler.parse(Arrays.asList("Battery", "100 / 200 FE")));
        assertNull(TankTooltipHandler.parse(Arrays.asList("Water", null)));
    }
}
