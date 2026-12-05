package com.slprime.chromatictooltips.util;

import java.awt.Rectangle;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.slprime.chromatictooltips.util.NumberFormatUtil;
import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;

public class TooltipRenderUtils {

    private static final Rectangle ICON_RECTANGLE = new Rectangle(0, 0, 16, 16);

    public enum Alignment {

        TopLeft(-1, -1),
        TopCenter(0, -1),
        TopRight(1, -1),
        CenterLeft(-1, 0),
        Center(0, 0),
        CenterRight(1, 0),
        BottomLeft(-1, 1),
        BottomCenter(0, 1),
        BottomRight(1, 1);

        public final int x, y;

        private Alignment(int x, int y) {
            this.x = x;
            this.y = y;
        }

        public float getX(float parentWidth, float childWidth) {
            final float x = (this.x + 1) / 2f;
            return parentWidth * x - childWidth * x;
        }

        public float getY(float parentHeight, float childHeight) {
            final float y = (this.y + 1) / 2f;
            return parentHeight * y - childHeight * y;
        }
    }

    private TooltipRenderUtils() {}

    public static void gl2DRenderContext(Runnable callback) {
        boolean isLighting = GL11.glGetBoolean(GL11.GL_LIGHTING);
        boolean isDepthTest = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
        boolean isAlphaTest = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);
        GlStateManager.disableLighting();
        GlStateManager.enableAlpha();
        GlStateManager.disableDepth();

        callback.run();

        if (isLighting) GlStateManager.enableLighting();
        if (isDepthTest) GlStateManager.enableDepth();
        if (!isAlphaTest) GlStateManager.disableAlpha();
    }

    public static void drawOverlayText(String text, Rectangle rect, float scale, int color, boolean shadow,
        Alignment alignment) {
        final float screenScale = TooltipUtils.getScaledResolution()
            .getScaleFactor();
        final double smallTextScale = Math.max(
            screenScale,
            (Math.max(scale, 1f) * (TooltipFontContext.getFontRenderer()
                .getUnicodeFlag() ? 3F / 4F : 1F / 2F)));

        gl2DRenderContext(() -> {
            final int width = TooltipFontContext.getStringWidth(text);
            final float partW = rect.width / 2f;
            final float partH = rect.height / 2f;
            final double offsetX = Math
                .ceil(rect.x + partW + partW * alignment.x - (width / 2f * (alignment.x + 1)) * smallTextScale);
            final double offsetY = Math.ceil(
                rect.y + partH
                    + partH * alignment.y
                    - (TooltipFontContext.getFontRenderer().FONT_HEIGHT / 2f * (alignment.y + 1)) * smallTextScale);

            GlStateManager.translate(offsetX, offsetY, 0);
            GlStateManager.scale(smallTextScale, smallTextScale, 1);

            TooltipFontContext.drawString(text, 0, 0, color, shadow);

            GlStateManager.scale(1 / smallTextScale, 1 / smallTextScale, 1);
            GlStateManager.translate(-1 * offsetX, -1 * offsetY, 0);
        });
    }

    public static void drawItemStack(ItemStack stack, long stackAmount, boolean showOverlayInfo) {
        final FontRenderer font = TooltipFontContext.getFontRenderer();
        final RenderItem itemRender = TooltipUtils.getItemRenderer();

        drawIcon(() -> {
            itemRender.zLevel += 100.0F;
            itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);

            if (showOverlayInfo) {
                itemRender.renderItemOverlayIntoGUI(font, stack, 0, 0, "");
            }

            itemRender.zLevel -= 100.0F;
        }, stackAmount, false);
    }

    /** Mekanism gas / slurry: the gas sprite tinted like HEI draws it. */
    public static void drawGas(Object gas) {
        final TextureAtlasSprite sprite = GasCompat.spriteOf(gas);

        if (sprite != null) {
            drawSpriteIcon(sprite, 0xFF000000 | GasCompat.tintOf(gas), 0);
        }
    }

    private static void drawSpriteIcon(TextureAtlasSprite sprite, int fluidColor, long stackAmount) {
        drawIcon(() -> {
            GlStateManager.enableBlend();
            GlStateManager.enableAlpha();
            TooltipUtils.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

            float a = (fluidColor >> 24 & 255) / 255F;
            final float r = (fluidColor >> 16 & 255) / 255F;
            final float g = (fluidColor >> 8 & 255) / 255F;
            final float b = (fluidColor & 255) / 255F;
            a = a == 0f ? 1f : a;

            GlStateManager.color(r, g, b, a);

            final Tessellator tessellator = Tessellator.getInstance();
            final BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(0, 16, 0)
                .tex(sprite.getMinU(), sprite.getMaxV())
                .endVertex();
            buffer.pos(16, 16, 0)
                .tex(sprite.getMaxU(), sprite.getMaxV())
                .endVertex();
            buffer.pos(16, 0, 0)
                .tex(sprite.getMaxU(), sprite.getMinV())
                .endVertex();
            buffer.pos(0, 0, 0)
                .tex(sprite.getMinU(), sprite.getMinV())
                .endVertex();
            tessellator.draw();

            GlStateManager.color(1f, 1f, 1f, 1f);

        }, stackAmount, true);
    }

    public static void drawFluidStack(FluidStack stack, long stackAmount) {
        final Fluid fluid = stack.getFluid();
        final int fluidColor = fluid.getColor(stack);
        ResourceLocation stillLocation = fluid.getStill(stack);

        if (stillLocation == null) {
            stillLocation = fluid.getStill();
        }

        if (stillLocation == null) {
            return;
        }

        final TextureMap blocksMap = TooltipUtils.mc()
            .getTextureMapBlocks();
        final TextureAtlasSprite sprite = blocksMap.getAtlasSprite(stillLocation.toString());

        if (sprite == null) {
            return;
        }

        drawSpriteIcon(sprite, fluidColor, stackAmount);

    }

    protected static void drawIcon(Runnable drawIcon, long stackAmount, boolean fluid) {
        final boolean lightingWasEnabled = GL11.glGetBoolean(GL11.GL_LIGHTING);
        final boolean depthTestWasEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
        final boolean blendWasEnabled = GL11.glGetBoolean(GL11.GL_BLEND);
        final boolean alphaWasEnabled = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);

        RenderHelper.enableGUIStandardItemLighting();

        GlStateManager.enableRescaleNormal();
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();

        try {
            drawIcon.run();
        } catch (Exception e) {
            ChromaticTooltips.LOG.error("renderStack Item/Fluid Stack Error", e);
        }

        GlStateManager.color(1f, 1f, 1f, 1f);
        RenderHelper.disableStandardItemLighting();

        if (stackAmount > 1) {
            drawStackSize(stackAmount, fluid);
        }

        if (lightingWasEnabled) GlStateManager.enableLighting();
        else GlStateManager.disableLighting();

        if (depthTestWasEnabled) GlStateManager.enableDepth();
        else GlStateManager.disableDepth();

        if (blendWasEnabled) GlStateManager.enableBlend();
        else GlStateManager.disableBlend();

        if (alphaWasEnabled) GlStateManager.enableAlpha();
        else GlStateManager.disableAlpha();
    }

    protected static void drawStackSize(long stackAmount, boolean isFluid) {
        String amountString = "";

        if (stackAmount < 10_000) {
            amountString = String.valueOf(stackAmount);
        } else {
            amountString = NumberFormatUtil.formatNumberCompact(stackAmount);
        }

        if (isFluid) {
            amountString += "L";
        }

        drawOverlayText(
            amountString,
            ICON_RECTANGLE,
            1f,
            0xFFFFFF,
            true,
            isFluid ? Alignment.BottomLeft : Alignment.BottomRight);
    }

}
