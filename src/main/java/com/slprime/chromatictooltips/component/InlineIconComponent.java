package com.slprime.chromatictooltips.component;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.util.TooltipFontContext;
import com.slprime.chromatictooltips.util.TooltipUtils;

/**
 * A small icon that sits in a line of text (used inside {@link InlineComponent}).
 */
public class InlineIconComponent implements ITooltipComponent {

    private static final int ICON_SIZE = 8;

    private final ResourceLocation texture;

    public InlineIconComponent(String path) {
        this.texture = new ResourceLocation(path.contains(":") ? path : ChromaticTooltips.MODID + ":" + path);
    }

    @Override
    public int getWidth() {
        return ICON_SIZE;
    }

    @Override
    public int getHeight() {
        return TooltipFontContext.getFontHeight() - getSpacing();
    }

    @Override
    public int getSpacing() {
        return TooltipFontContext.DEFAULT_SPACING;
    }

    @Override
    public void draw(int x, int y, int availableWidth, TooltipContext context) {
        final boolean hasBlend = GL11.glGetBoolean(GL11.GL_BLEND);
        final double top = y - 16d / 20d;

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1, 1, 1, 1);
        TooltipUtils.bindTexture(this.texture);

        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, top, 0)
            .tex(0, 0)
            .endVertex();
        buffer.pos(x, top + ICON_SIZE, 0)
            .tex(0, 1)
            .endVertex();
        buffer.pos(x + ICON_SIZE, top + ICON_SIZE, 0)
            .tex(1, 1)
            .endVertex();
        buffer.pos(x + ICON_SIZE, top, 0)
            .tex(1, 0)
            .endVertex();
        tessellator.draw();

        if (!hasBlend) {
            GlStateManager.disableBlend();
        }
    }

    @Override
    public int hashCode() {
        return this.texture.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof InlineIconComponent other && this.texture.equals(other.texture);
    }

}
