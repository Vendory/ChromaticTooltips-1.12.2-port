package com.slprime.chromatictooltips.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.slprime.chromatictooltips.api.TooltipStyle;

class ParserTest {

    private final Parser parser = new Parser();

    @Test
    void substitutesNestedParametersInArraysAndWholeValues() {
        String json = "{\"$base\":{\"colors\":[\"$param:edge.top\",\"$param:edge.bottom\"],\"offset\":\"$param:pos\"},"
            + "\"style\":{\"$ref\":\"$base\",\"$params\":{\"edge\":{\"top\":1,\"bottom\":2},\"pos\":[4,5]}}}";
        TooltipStyle style = parser.parse(json).get(0);
        assertEquals("[1,2]", style.get("colors").toString());
        assertEquals("[4,5]", style.get("offset").toString());
    }

    @Test
    void allowsRepeatedReferencesWithoutMutatingTemplates() {
        String json = "{\"$base\":{\"padding\":1},\"$a\":[1],\"$b\":[2],\"styles\":["
            + "{\"$ref\":\"$base\",\"padding\":3,\"$ref:values\":[\"$a\",\"$b\"]},"
            + "{\"$ref\":\"$base\",\"$ref:values\":\"$a\"}]}";
        List<TooltipStyle> styles = parser.parse(json);
        assertEquals(3, styles.get(0).getAsInt("padding", 0));
        assertEquals(1, styles.get(1).getAsInt("padding", 0));
        assertEquals("[1,2]", styles.get(0).get("values").toString());
        assertEquals("[1]", styles.get(1).get("values").toString());
    }

    @Test
    void rejectsCyclesAndRecoversForNextFile() {
        assertTrue(parser.parse("{\"style\":{\"$ref\":\"style\"}}").isEmpty());
        assertTrue(parser.parse("{\"$a\":{\"$ref:x\":\"$b\"},\"$b\":{\"$ref\":\"$a\"},"
            + "\"style\":{\"$ref\":\"$a\"}}").isEmpty());
        assertEquals(1, parser.parse("{\"$a\":{},\"style\":{\"$ref\":\"$a\"}}").size());
    }
}
