package com.slprime.chromatictooltips.component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.util.text.TextFormatting;

import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.util.TooltipFontContext;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class DyncamicTextComponent implements ITooltipComponent {

    protected final Supplier<String> handler;
    protected int maxWidth = Integer.MAX_VALUE;
    private final int endIndex;
    protected int lineIndex = 0;
    protected int spacing = 2;

    protected DyncamicTextComponent(Supplier<String> handler, int lineIndex, int maxWidth, int spacing) {
        this(handler, lineIndex, Integer.MAX_VALUE, maxWidth, spacing);
    }

    private DyncamicTextComponent(Supplier<String> handler, int lineIndex, int endIndex, int maxWidth, int spacing) {
        this.endIndex = endIndex;
        this.handler = handler;
        this.maxWidth = maxWidth;
        this.lineIndex = lineIndex;
        this.spacing = spacing;
    }

    public DyncamicTextComponent(Supplier<String> handler, int spacing) {
        this(handler, 0, Integer.MAX_VALUE, spacing);
    }

    public DyncamicTextComponent(Supplier<String> handler) {
        this(handler, TooltipFontContext.DEFAULT_SPACING);
    }

    @Override
    public int getWidth() {
        int width = 0;

        for (String line : generateLines(this.maxWidth)) {
            width = Math.max(width, TooltipFontContext.getStringWidth(line));
        }

        return width;
    }

    @Override
    public int getHeight() {
        return Math.max(0, generateLines(this.maxWidth).size() * TooltipFontContext.getFontHeight() - this.spacing);
    }

    @Override
    public int getSpacing() {
        return this.spacing;
    }

    public Supplier<String> getHandler() {
        return this.handler;
    }

    protected List<String> generateLines(int maxWidth) {
        final List<String> lines = new ArrayList<>();

        for (String line : this.handler.get()
            .split("\n")) {
            lines.addAll(TooltipFontContext.listFormattedStringToWidth(line, maxWidth));
        }

        return pageLines(lines);
    }

    List<String> pageLines(List<String> lines) {
        // The supplier can shrink between pagination and drawing.
        return lines.subList(Math.min(lineIndex, lines.size()), Math.min(endIndex, lines.size()));
    }

    @Override
    public ITooltipComponent[] paginate(TooltipContext context, int maxWidth, int maxHeight) {
        final int linesPerPage = Math.max(1, maxHeight / TooltipFontContext.getFontHeight());
        return splitLines(generateLines(maxWidth).size(), linesPerPage, maxWidth);
    }

    ITooltipComponent[] splitLines(int remaining, int linesPerPage, int maxWidth) {
        if (linesPerPage >= remaining) {
            return new ITooltipComponent[] {
                new DyncamicTextComponent(handler, lineIndex, endIndex, maxWidth, spacing) };
        }

        final int split = lineIndex + linesPerPage;
        return new ITooltipComponent[] {
            new DyncamicTextComponent(handler, lineIndex, split, maxWidth, spacing),
            new DyncamicTextComponent(handler, split, endIndex, maxWidth, spacing) };
    }

    @Override
    public void draw(int x, int y, int availableWidth, TooltipContext context) {
        final int lineHeight = TooltipFontContext.getFontHeight();
        final List<String> lines = generateLines(this.maxWidth);

        for (String line : lines) {
            TooltipFontContext
                .drawString(TooltipUtils.applyBaseColorIfAbsent(line, TooltipLines.BASE_COLOR), x, y);
            y += lineHeight;
        }

    }

    @Override
    public int hashCode() {
        return TextFormatting.getTextWithoutFormattingCodes(this.handler.get())
            .hashCode();
    }

    @Override
    public boolean equals(Object obj) {

        if (obj instanceof DyncamicTextComponent other) {
            return TextFormatting.getTextWithoutFormattingCodes(this.handler.get())
                .equals(TextFormatting.getTextWithoutFormattingCodes(other.handler.get()));
        }

        return false;
    }

}
