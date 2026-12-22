package com.slprime.chromatictooltips.util.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.slprime.chromatictooltips.util.color.ItemColorExtractor.PixelAccumulator;
import com.slprime.chromatictooltips.util.color.ItemColorExtractor.Tones;

class PixelAccumulatorTest {

    @Test
    void transparentAndVeryDarkPixelsDoNotContribute() {
        PixelAccumulator colors = new PixelAccumulator();
        colors.add(new int[] { 0x00FFFFFF, 0x23FFFFFF, 0xFF020202 }, 0xFFFFFF, true);
        assertNull(colors.finish());
    }

    @Test
    void layersMatchASingleBufferOfTintedPixels() {
        PixelAccumulator layers = new PixelAccumulator();
        layers.add(new int[] { 0xFFFFFFFF, 0xFF909090 }, 0xFF8000, false);
        layers.add(new int[] { 0xFFFFFFFF }, 0x0077FF, false);
        PixelAccumulator combined = new PixelAccumulator();
        combined.add(new int[] { 0xFFFF8000, 0xFF904800, 0xFF0077FF }, 0xFFFFFF, true);
        Tones a = combined.finish();
        Tones b = layers.finish();
        assertEquals(a.h1, b.h1);
        assertEquals(a.s1, b.s1);
        assertEquals(a.v1, b.v1);
        assertEquals(a.h2, b.h2);
        assertEquals(a.s2, b.s2);
        assertEquals(a.v2, b.v2);
    }

    @Test
    void singleSpritesRoundWhereLayersTruncate() {
        PixelAccumulator sprite = new PixelAccumulator();
        PixelAccumulator layer = new PixelAccumulator();
        int[] pixels = { 0xFF810000 };
        sprite.add(pixels, 0x800000, true);
        layer.add(pixels, 0x800000, false);
        assertEquals(65 / 255f, sprite.finish().v1);
        assertEquals(64 / 255f, layer.finish().v1);
    }
}
