package com.slprime.chromatictooltips.enricher;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import com.slprime.chromatictooltips.api.EnricherPlace;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.ITooltipEnricher;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.event.ContextInfoEnricherEvent;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class ContextInfoEnricher implements ITooltipEnricher {

    @Override
    public String sectionId() {
        return "contextInfo";
    }

    @Override
    public EnricherPlace place() {
        return EnricherPlace.BODY;
    }

    @Override
    public EnumSet<TooltipModifier> mode() {
        // Shift too: the HEI grid of recipe slot variants is drawn only while Shift is held, and a section of another
        // mode would drop out as soon as some other section has content under Shift
        return EnumSet.of(TooltipModifier.NONE, TooltipModifier.SHIFT);
    }

    @Override
    public TooltipLines build(TooltipContext context) {
        final List<ITooltipComponent> lines = new ArrayList<>(context.getContextTooltip());

        if (context.getItem() == null && context.getFluid() == null && !context.getTarget().isGas() && !lines.isEmpty()) {
            lines.remove(0);
        }

        // under a modifier this section is only for the HEI variants grid; otherwise it stays a NONE-only section
        if (context.getActiveModifier() != TooltipModifier.NONE && !hasHeiComponent(lines)) {
            return null;
        }

        final ContextInfoEnricherEvent event = new ContextInfoEnricherEvent(context.getTarget(), lines);
        TooltipUtils.postEvent(event);

        return new TooltipLines(event.tooltip);
    }

    private static boolean hasHeiComponent(List<ITooltipComponent> lines) {

        for (ITooltipComponent line : lines) {
            if (line.getClass()
                .getName()
                .startsWith("com.slprime.chromatictooltips.compat.hei.")) {
                return true;
            }
        }

        return false;
    }

}
