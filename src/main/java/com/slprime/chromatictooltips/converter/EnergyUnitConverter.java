package com.slprime.chromatictooltips.converter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.TextFormatting;

import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.ITooltipLineConverter;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.component.InlineComponent;
import com.slprime.chromatictooltips.component.InlineIconComponent;
import com.slprime.chromatictooltips.component.TextComponent;
import com.slprime.chromatictooltips.config.EnricherConfig;
import com.slprime.chromatictooltips.util.TooltipUtils;

/**
 * Puts an energy icon before every number with the unit RF / FE ("800.0 kRF", "25,000/50,000 RF/t"); the unit stays
 * as text. Other energy units (AE, EU ...) are not touched. Only short lines are handled, so wrapping of long descriptions is not affected.
 */
public class EnergyUnitConverter implements ITooltipLineConverter {

    public static final Pattern PATTERN = Pattern.compile("^.{0,80}[0-9]\\s?[kKMGTP]?\\s?(?:RF|FE)(?![A-Za-z]).{0,40}$");

    private static final String NUM = "[0-9][0-9.,]*\\s?[kKMGTP]?";
    private static final String CODES = "(?:\u00a7[0-9a-fk-orA-FK-OR])*";
    // optional first number of a pair ("0 / 2.00M RF", "1,000/ 1,000 RF/t") + the number that has the unit
    private static final Pattern UNIT = Pattern.compile(
        "(?<a>" + NUM + "\\s?" + CODES + "\\s?/\\s?" + CODES + "\\s?)?(?<b>[0-9][0-9.,]*\\s?[kKMGTP]?\\s?(?:RF|FE)(?![A-Za-z]))");
    private static final String ICON = "attributes/energy.png";

    @Override
    public ITooltipComponent convert(Matcher matcher, TooltipContext context) {
        final String line = TooltipUtils.applyBaseColorIfAbsent(matcher.group(), TooltipLines.BASE_COLOR);

        if (!EnricherConfig.energyIcons.isEnabled()) {
            return new TextComponent(line);
        }

        final Matcher unit = UNIT.matcher(line);
        final List<ITooltipComponent> parts = new ArrayList<>();
        String format = "";
        int last = 0;

        while (unit.find()) {
            final int[] starts = unit.start("a") >= 0 ? new int[] { unit.start("a"), unit.start("b") }
                : new int[] { unit.start("b") };

            for (int number : starts) {
                int start = number;

                // "\u00a770.0 RF": the digit of the colour code must not be taken as the start of the number
                if (start > 0 && line.charAt(start - 1) == '\u00a7') {
                    start--;
                }

                // the icon goes before the number, the text "RF" stays
                addText(parts, format + line.substring(last, start));
                parts.add(new InlineIconComponent(ICON));
                last = start;
                // the colour that was active before the number continues after the icon
                format = FontRenderer.getFormatFromString(line.substring(0, last));
            }
        }

        addText(parts, format + line.substring(last));
        return new InlineComponent(Collections.singletonList(parts), 1, 0);
    }

    private static void addText(List<ITooltipComponent> parts, String text) {
        if (!TextFormatting.getTextWithoutFormattingCodes(text)
            .isEmpty()) {
            parts.add(new TextComponent(text));
        }
    }

}
