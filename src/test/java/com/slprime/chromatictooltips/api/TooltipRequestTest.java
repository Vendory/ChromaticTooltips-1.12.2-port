package com.slprime.chromatictooltips.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;

import org.junit.jupiter.api.Test;

class TooltipRequestTest {

    @Test
    void changingAmountPreservesGasAndInvalidatesContentOnly() {
        Object gas = new Object();
        TooltipTarget original = TooltipTarget.ofGas(gas, "oxygen", 10);
        TooltipTarget changed = original.withStackAmount(50);
        assertTrue(changed.isGas());
        assertSame(gas, changed.getGas());
        assertEquals("oxygen", changed.getGasName());
        assertEquals(10, original.getStackAmount());
        assertEquals(50, changed.getStackAmount());
        TooltipRequest first = new TooltipRequest(null, original, null, null);
        TooltipRequest second = new TooltipRequest(first, changed);
        assertTrue(first.sameSubjectAs(second));
        assertFalse(first.equivalentTo(second));
    }

    @Test
    void contextSelectsThemeWhileMousePositionOnlyMovesTooltip() {
        TooltipRequest first = new TooltipRequest("inventory", null, new TooltipLines("line"), null);
        TooltipRequest moved = new TooltipRequest("inventory", TooltipTarget.EMPTY, first.tooltip, new Point(5, 6));
        TooltipRequest other = new TooltipRequest("recipe", first.target, first.tooltip, null);
        assertTrue(first.equivalentTo(moved));
        assertFalse(first.sameSubjectAs(other));
        assertFalse(first.equivalentTo(other));
    }

    @Test
    void copyKeepsRecipeFlagAndIndependentLines() {
        TooltipRequest request = new TooltipRequest(null, TooltipTarget.EMPTY,
            new TooltipLines("a").recipeSlot(true), null);
        TooltipRequest copy = request.copy();
        assertTrue(copy.tooltip.isRecipeSlot());
        assertTrue(request.equivalentTo(copy));
        request.tooltip.line("b");
        assertFalse(request.equivalentTo(copy));
    }
}
