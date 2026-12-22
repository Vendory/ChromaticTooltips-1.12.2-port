package com.slprime.chromatictooltips.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.slprime.chromatictooltips.api.ITooltipComponent;

class TextPaginationTest {

    private final List<String> lines = Arrays.asList("a", "b", "c", "d", "e");

    @Test
    void splitsByHeightEvenWhenNoLineNeedsWrapping() {
        TextComponent component = new TextComponent(lines);
        ITooltipComponent[] pages = component.splitLines(lines, 2);
        assertEquals(lines.subList(0, 2), ((TextComponent) pages[0]).getLines());
        assertEquals(lines.subList(2, 5), ((TextComponent) pages[1]).getLines());
    }

    @Test
    void dynamicRemainderAdvancesAndToleratesShorterContent() {
        DyncamicTextComponent component = new DyncamicTextComponent(() -> String.join("\n", lines));
        for (int start = 0; start < lines.size(); start += 2) {
            ITooltipComponent[] pages = component.splitLines(component.pageLines(lines).size(), 2, 80);
            DyncamicTextComponent page = (DyncamicTextComponent) pages[0];
            assertEquals(lines.subList(start, Math.min(start + 2, lines.size())), page.pageLines(lines));
            assertTrue(page.pageLines(Collections.emptyList()).isEmpty());
            assertEquals(start == 4 ? 1 : 2, pages.length);
            if (pages.length == 2) component = (DyncamicTextComponent) pages[1];
        }
    }
}
