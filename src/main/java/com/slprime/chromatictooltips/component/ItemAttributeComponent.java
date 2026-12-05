package com.slprime.chromatictooltips.component;

import java.util.Objects;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.util.TooltipFontContext;
import com.slprime.chromatictooltips.util.TooltipUtils;

public class ItemAttributeComponent implements ITooltipComponent {

    private final static int ICON_SIZE = 8;
    private final static int SPACE = 3;

    private final ResourceLocation resourceLocation;
    private final int marginLeft = ICON_SIZE + SPACE;
    private final String title;

    public ItemAttributeComponent(String path, String title) {
        this(new ResourceLocation(path.contains(":") ? path : ChromaticTooltips.MODID + ":" + path), title);
    }

    protected ItemAttributeComponent(ResourceLocation resourceLocation, String title) {
        this.resourceLocation = resourceLocation;
        this.title = title;
    }

    @Override
    public int getWidth() {
        return TooltipFontContext.getStringWidth(this.title) + this.marginLeft;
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
        drawIcon(x, y - 16f / 20f);
        TooltipFontContext.drawString(this.title, x + this.marginLeft, y);
    }

    private void drawIcon(double x, double y) {
        final boolean hasBlend = GL11.glGetBoolean(GL11.GL_BLEND);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1, 1, 1, 1);
        TooltipUtils.bindTexture(this.resourceLocation);

        drawQuad(x, y, ICON_SIZE, ICON_SIZE);

        if (!hasBlend) {
            GlStateManager.disableBlend();
        }
    }

    protected void drawQuad(double x, double y, double width, double height) {
        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y, 0)
            .tex(0, 0)
            .endVertex();
        buffer.pos(x, y + height, 0)
            .tex(0, 1)
            .endVertex();
        buffer.pos(x + width, y + height, 0)
            .tex(1, 1)
            .endVertex();
        buffer.pos(x + width, y, 0)
            .tex(1, 0)
            .endVertex();
        tessellator.draw();
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.title, this.resourceLocation.getPath());
    }

    @Override
    public boolean equals(Object obj) {

        if (obj instanceof ItemAttributeComponent other) {
            return this.title.equals(other.title) && this.resourceLocation.getPath()
                .equals(other.resourceLocation.getPath());
        }

        return false;
    }

}
