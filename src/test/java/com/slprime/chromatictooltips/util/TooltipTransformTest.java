package com.slprime.chromatictooltips.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TooltipTransformTest {

    private static TooltipTransform transform(String options) {
        String json = "{\"style\":{\"keyframes\":[{\"progress\":0,\"translateX\":16}]," + options + "}}";
        return new TooltipTransform(new Parser().parse(json).get(0));
    }

    @Test
    void evenCyclesReturnToStartOnlyForPingPong() {
        TooltipTransform forward = transform("\"iterationCount\":2");
        TooltipTransform alternating = transform("\"iterationCount\":2,\"pingPong\":true");
        assertEquals(0f, forward.frameAt(2000).translateX);
        assertEquals(16f, alternating.frameAt(2000).translateX);
        assertEquals(4f, alternating.frameAt(1250).translateX);
    }

    @Test
    void easeIsDistinctFromLinearAndEaseIn() {
        assertEquals(13.5f, transform("\"function\":\"ease\"").frameAt(250).translateX);
        assertEquals(15.75f, transform("\"function\":\"easeIn\"").frameAt(250).translateX);
    }

    @Test
    void zeroDurationUsesIdentityTransform() {
        assertEquals(0f, transform("\"duration\":0").frameAt(0).translateX);
    }
}
