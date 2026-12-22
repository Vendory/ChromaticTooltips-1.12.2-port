package com.slprime.chromatictooltips.util.color;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResource;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;

public final class ItemColorExtractor {

    static final class Tones {

        final float h1, s1, v1, h2, s2, v2;
        final boolean neutral;

        private Tones(float h1, float s1, float v1, float h2, float s2, float v2) {
            this.h1 = h1;
            this.s1 = s1;
            this.v1 = v1;
            this.h2 = h2;
            this.s2 = s2;
            this.v2 = v2;
            this.neutral = TooltipPalette.isNeutral(s1, v1, s2, v2);
        }

        static Tones single(float h, float s, float v) {
            return new Tones(h, s, v, wrapHue(h + 0.085f), s, Math.max(0.25f, v * 0.85f));
        }

        static Tones twoTone(float h1, float s1, float v1, float h2, float s2, float v2) {
            return new Tones(h1, s1, v1, h2, s2, v2);
        }

        static Tones lerp(Tones a, Tones b, float t) {
            if (t <= 0.002f) return a;
            if (t >= 0.998f) return b;
            return new Tones(
                lerpHue(a.h1, b.h1, t),
                a.s1 + (b.s1 - a.s1) * t,
                a.v1 + (b.v1 - a.v1) * t,
                lerpHue(a.h2, b.h2, t),
                a.s2 + (b.s2 - a.s2) * t,
                a.v2 + (b.v2 - a.v2) * t);
        }

        TooltipPalette toPalette() {
            return TooltipPalette.fromTones(h1, s1, v1, h2, s2, v2);
        }
    }

    private static class PaletteEntry implements Supplier<TooltipPalette> {

        private static final long PERIOD_MS = 5500L;

        final Tones primary;
        final Tones secondary;
        private final TooltipPalette fixedPalette;

        PaletteEntry(Tones single) {
            this.primary = single;
            this.secondary = null;
            this.fixedPalette = single.toPalette();
        }

        PaletteEntry(List<Tones> frames) {
            final Tones first = frames.get(0);
            Tones mostDifferent = first;
            float maxDist = 0f;

            for (int i = 1; i < frames.size(); i++) {
                final Tones candidate = frames.get(i);
                if (candidate.neutral != first.neutral) continue;

                float dh = Math.abs(candidate.h1 - first.h1);
                if (dh > 0.5f) dh = 1.0f - dh;
                final float dist = dh * 2.0f + Math.abs(candidate.s1 - first.s1) * 0.4f
                    + Math.abs(candidate.v1 - first.v1) * 0.3f;

                if (dist > maxDist) {
                    maxDist = dist;
                    mostDifferent = candidate;
                }
            }

            if (maxDist < 0.10f) {
                Tones best = first;
                float bestScore = best.s1 * best.v1;

                for (Tones frame : frames) {
                    final float score = frame.s1 * frame.v1;
                    if (score > bestScore) {
                        bestScore = score;
                        best = frame;
                    }
                }

                this.primary = best;
                this.secondary = null;
                this.fixedPalette = best.toPalette();
            } else {
                this.fixedPalette = null;
                this.primary = first;
                this.secondary = Tones.lerp(first, mostDifferent, Math.min(1.0f, 0.38f / maxDist));
            }
        }

        @Override
        public TooltipPalette get() {
            if (this.fixedPalette != null) {
                return this.fixedPalette;
            }

            final double phase = (System.currentTimeMillis() % PERIOD_MS) / (double) PERIOD_MS;
            final float wave = (float) (0.5 - 0.5 * Math.cos(phase * 2.0 * Math.PI));
            return Tones.lerp(this.primary, this.secondary, wave)
                .toPalette();
        }
    }

    /**
     * End-game items (Avaritia's cosmic items, Draconic Evolution ...) animate themselves: the palette follows what
     * the item really looks like now (sampled a few times a second) and swings smoothly around it.
     */
    private static final class LiveEntry extends PaletteEntry {

        private static final long SAMPLE_INTERVAL_MS = 400L;
        private static final long PERIOD_MS = 4800L;

        private final ItemStack stack;
        private Tones target;
        private long nextSample = 0L;

        LiveEntry(ItemStack stack, Tones initial) {
            super(initial.neutral ? Tones.single(0.76f, 0.55f, 0.95f) : initial);
            this.stack = stack;
            this.target = this.primary;
        }

        @Override
        public TooltipPalette get() {
            final long now = System.currentTimeMillis();

            if (now >= this.nextSample) {
                this.nextSample = now + SAMPLE_INTERVAL_MS;

                final int[] pixels = captureRenderedPixels(this.stack);
                final Tones sampled = pixels != null ? analyzePixelBuffer(pixels, 0xFFFFFF) : null;

                if (sampled != null && !sampled.neutral) {
                    this.target = sampled;
                }
            }

            final double phase = (now % PERIOD_MS) / (double) PERIOD_MS * 2.0 * Math.PI;
            final float shift = 0.14f * (float) Math.sin(phase);
            final float pulse = 0.06f * (float) Math.sin(phase * 2.0);

            return Tones
                .twoTone(
                    wrapHue(this.target.h1 + shift),
                    this.target.s1,
                    Math.max(0f, Math.min(1f, this.target.v1 + pulse)),
                    wrapHue(this.target.h2 - shift),
                    this.target.s2,
                    Math.max(0f, Math.min(1f, this.target.v2 - pulse)))
                .toPalette();
        }
    }

    private static final java.util.Set<String> LIVE_MODS = new java.util.HashSet<>(
        java.util.Arrays.asList("avaritia", "avaritiaddons", "draconicevolution"));

    private static boolean isLiveItem(ItemStack stack) {
        final Item item = stack.getItem();
        final ResourceLocation name = item.getRegistryName();

        if (name != null && LIVE_MODS.contains(name.getNamespace())) {
            return true;
        }

        for (Class<?> type = item.getClass(); type != null; type = type.getSuperclass()) {
            for (Class<?> iface : type.getInterfaces()) {
                if (iface.getSimpleName()
                    .contains("Cosmic")) {
                    return true;
                }
            }
        }

        return false;
    }

    private static final int ITEM_CACHE_SIZE = 2048;
    private static final Map<Long, PaletteEntry> ITEM_CACHE = new LinkedHashMap<Long, PaletteEntry>(256, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, PaletteEntry> eldest) {
            return size() > ITEM_CACHE_SIZE;
        }
    };
    private static final Map<String, PaletteEntry> FLUID_CACHE = new HashMap<>();
    private static final Map<String, PaletteEntry> GAS_CACHE = new HashMap<>();
    private static final EnumFacing[] FACINGS = EnumFacing.values();

    public static void clearCache() {
        ITEM_CACHE.clear();

        if (captureBuffer != null) {
            captureBuffer.deleteFramebuffer();
            captureBuffer = null;
        }

        FLUID_CACHE.clear();
        GAS_CACHE.clear();
    }

    /** Identity that stays the same while the target's own colors change, used to ease between palettes. */
    public static long getSmoothKey(TooltipTarget target) {
        final Fluid fluid = getFluid(target);

        if (target != null && target.isGas()) {
            return 0x4000000000000000L | ((long) target.getGasName()
                .hashCode() & 0xFFFFFFFFL);
        } else if (fluid != null) {
            return 0x8000000000000000L | ((long) fluid.getName()
                .hashCode() & 0xFFFFFFFFL);
        } else if (target != null && target.isItem()) {
            final ItemStack stack = target.getItem();
            return (((long) Item.getIdFromItem(stack.getItem()) & 0xFFFFL) << 48)
                | (((long) getNormalizedMeta(stack.getItem(), stack) & 0xFFFFL) << 32);
        }

        return 0L;
    }

    /** Returns the live palette of the target, or null when it cannot be resolved right now. */
    public static Supplier<TooltipPalette> getSource(TooltipTarget target) {
        final Minecraft mc = Minecraft.getMinecraft();

        if (target == null || mc == null || !mc.isCallingFromMinecraftThread()) {
            return null;
        }

        PaletteEntry entry = null;

        if (target.isGas()) {
            entry = getGasEntry(target);
        } else if (target.isFluid()) {
            entry = getFluidEntry(target.getFluid());
        } else if (target.isFluidContainer()) {
            entry = getFluidEntry(new FluidStack(target.getContainedFluid(), 1000));
        } else if (target.isItem()) {
            entry = getItemEntry(target.getItem());
        }

        return entry;
    }

    private static Fluid getFluid(TooltipTarget target) {
        if (target == null) return null;
        if (target.isFluid()) return target.getFluid() != null ? target.getFluid()
            .getFluid() : null;
        if (target.isFluidContainer()) return target.getContainedFluid();
        return null;
    }

    private static PaletteEntry getFluidEntry(FluidStack stack) {
        if (stack == null || stack.getFluid() == null) {
            return null;
        }

        final Fluid fluid = stack.getFluid();
        PaletteEntry entry = FLUID_CACHE.get(fluid.getName());

        if (entry == null) {
            int fluidColor = 0xFFFFFF;
            TextureAtlasSprite sprite = null;

            try {
                fluidColor = fluid.getColor(stack) & 0xFFFFFF;
            } catch (RuntimeException | LinkageError ignored) {}

            try {
                ResourceLocation still = fluid.getStill(stack);

                if (still == null) {
                    still = fluid.getStill();
                }

                if (still != null) {
                    sprite = getBlockSprite(still);
                }
            } catch (RuntimeException | LinkageError ignored) {}

            entry = computeSpriteEntry(sprite, fluidColor);
            FLUID_CACHE.put(fluid.getName(), entry);
        }

        return entry;
    }

    private static PaletteEntry getGasEntry(TooltipTarget target) {
        PaletteEntry entry = GAS_CACHE.get(target.getGasName());

        if (entry == null) {
            entry = computeSpriteEntry(GasCompat.spriteOf(target.getGas()), GasCompat.tintOf(target.getGas()));
            GAS_CACHE.put(target.getGasName(), entry);
        }

        return entry;
    }

    private static TextureAtlasSprite getBlockSprite(ResourceLocation location) {
        final TextureMap map = Minecraft.getMinecraft()
            .getTextureMapBlocks();
        final TextureAtlasSprite sprite = map.getAtlasSprite(location.toString());
        return sprite == map.getMissingSprite() ? null : sprite;
    }

    private static PaletteEntry getItemEntry(ItemStack stack) {
        if (stack.getItem() == null) {
            return null;
        }

        IBakedModel model = null;
        try {
            model = getModel(stack);
        } catch (RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.debug("Cannot resolve item model for {}", stack, e);
        }
        final int tint = extractItemTint(stack, 0);
        final long key = computeItemKey(stack, model, tint);
        PaletteEntry entry = ITEM_CACHE.get(key);

        if (entry == null) {
            entry = computeItemEntry(stack, model, tint);

            if (isLiveItem(stack) && entry.primary != null) {
                final ItemStack single = stack.copy();
                single.setCount(1);
                entry = new LiveEntry(single, entry.primary);
            }

            ITEM_CACHE.put(key, entry);
        }

        return entry;
    }

    private static int getNormalizedMeta(Item item, ItemStack stack) {
        try {
            if (item.isDamageable() && !item.getHasSubtypes()) {
                return 0;
            }
            return stack.getItemDamage();
        } catch (RuntimeException | LinkageError ignored) {
            return 0;
        }
    }

    private static IBakedModel getModel(ItemStack stack) {
        final Minecraft mc = Minecraft.getMinecraft();
        return mc.getRenderItem()
            .getItemModelWithOverrides(stack, mc.world, mc.player);
    }

    private static long computeItemKey(ItemStack stack, IBakedModel model, int tint) {
        final Item item = stack.getItem();
        final NBTTagCompound tag = stack.getTagCompound();
        int stateHash = tag != null ? tag.hashCode() : 0;

        stateHash = stateHash * 31 + tint;

        try {
            final TextureAtlasSprite particle = model != null ? model.getParticleTexture() : null;

            if (particle != null && particle.getIconName() != null) {
                stateHash = stateHash * 31 + particle.getIconName()
                    .hashCode();
            }
        } catch (RuntimeException | LinkageError ignored) {}

        return (((long) Item.getIdFromItem(item) & 0xFFFFL) << 48)
            | (((long) getNormalizedMeta(item, stack) & 0xFFFFL) << 32)
            | ((long) stateHash & 0xFFFFFFFFL);
    }

    private static PaletteEntry computeItemEntry(ItemStack stack, IBakedModel model, int tint) {
        try {
            if (model != null) {
                // unique (sprite, tint) pairs of everything the model draws
                final Map<TextureAtlasSprite, Integer> layers = new LinkedHashMap<>();
                collectQuads(layers, model.getQuads(null, null, 0L), stack, tint);

                for (EnumFacing facing : FACINGS) {
                    collectQuads(layers, model.getQuads(null, facing, 0L), stack, tint);
                }

                // items that draw themselves (Mekanism cubes, chests ...) have no usable quads: look at the rendered picture
                if (layers.isEmpty() || model.isBuiltInRenderer()) {
                    final int[] rendered = captureRenderedPixels(stack);
                    final Tones renderedTones = rendered != null ? analyzePixelBuffer(rendered, 0xFFFFFF) : null;

                    if (renderedTones != null) {
                        return new PaletteEntry(renderedTones);
                    }
                }

                if (layers.isEmpty() && model.getParticleTexture() != null) {
                    layers.put(model.getParticleTexture(), tint);
                }

                if (layers.size() == 1) {
                    final Map.Entry<TextureAtlasSprite, Integer> only = layers.entrySet()
                        .iterator()
                        .next();
                    return computeSpriteEntry(only.getKey(), only.getValue());
                } else if (!layers.isEmpty()) {
                    final PixelAccumulator colors = new PixelAccumulator();
                    for (Map.Entry<TextureAtlasSprite, Integer> layer : layers.entrySet()) {
                        final int[] pixels = getSpritePixels(layer.getKey(), 0);
                        if (pixels != null) colors.add(pixels, layer.getValue(), false);
                    }
                    final Tones tones = colors.finish();
                    if (tones != null) return new PaletteEntry(tones);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.debug("Failed to sample colors of {}", stack, e);
        }

        final float[] hsv = rgbToHsv(tint);
        return new PaletteEntry(Tones.single(hsv[0], hsv[1], hsv[2]));
    }

    private static final int CAPTURE_SIZE = 32;
    private static Framebuffer captureBuffer = null;

    // Allocate only for the first 3D item. Both callers consume the pixels synchronously on the render thread.
    private static final class CaptureStorage {
        static final ByteBuffer BYTES = BufferUtils.createByteBuffer(CAPTURE_SIZE * CAPTURE_SIZE * 4);
        static final int[] PIXELS = new int[CAPTURE_SIZE * CAPTURE_SIZE];
    }

    /** Renders the item like in a slot into a small off-screen buffer; null when that is not possible. */
    private static int[] captureRenderedPixels(ItemStack stack) {
        final Minecraft mc = Minecraft.getMinecraft();

        if (!OpenGlHelper.isFramebufferEnabled()) {
            return null;
        }

        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);

        Framebuffer buffer = null;
        boolean pushed = false;

        try {
            if (captureBuffer == null || captureBuffer.framebufferObject < 0) {
                captureBuffer = new Framebuffer(CAPTURE_SIZE, CAPTURE_SIZE, true);
            }

            buffer = captureBuffer;
            buffer.setFramebufferColor(0f, 0f, 0f, 0f);
            buffer.framebufferClear();
            buffer.bindFramebuffer(true);

            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.ortho(0.0D, 16.0D, 16.0D, 0.0D, 1000.0D, 3000.0D);
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.translate(0.0F, 0.0F, -2000.0F);
            pushed = true;

            GlStateManager.enableDepth();
            GlStateManager.enableTexture2D();
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem()
                .renderItemIntoGUI(stack, 0, 0);
            RenderHelper.disableStandardItemLighting();

            final ByteBuffer bytes = CaptureStorage.BYTES;
            bytes.clear();
            GL11.glReadPixels(0, 0, CAPTURE_SIZE, CAPTURE_SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bytes);

            final int[] pixels = CaptureStorage.PIXELS;

            for (int i = 0; i < pixels.length; i++) {
                final int r = bytes.get(i * 4) & 0xFF;
                final int g = bytes.get(i * 4 + 1) & 0xFF;
                final int b = bytes.get(i * 4 + 2) & 0xFF;
                final int a = bytes.get(i * 4 + 3) & 0xFF;
                pixels[i] = (a << 24) | (r << 16) | (g << 8) | b;
            }

            return pixels;
        } catch (RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.debug("Failed to render {} for color sampling", stack, e);
            return null;
        } finally {
            if (pushed) {
                GlStateManager.matrixMode(GL11.GL_PROJECTION);
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(GL11.GL_MODELVIEW);
                GlStateManager.popMatrix();
            }

            mc.getFramebuffer()
                .bindFramebuffer(true);

            setEnabled(blend, 0);
            setEnabled(depth, 1);
            setEnabled(alpha, 2);
            setEnabled(lighting, 3);
            setEnabled(cull, 4);
            setEnabled(texture, 5);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void setEnabled(boolean on, int what) {
        switch (what) {
            case 0:
                if (on) GlStateManager.enableBlend();
                else GlStateManager.disableBlend();
                break;
            case 1:
                if (on) GlStateManager.enableDepth();
                else GlStateManager.disableDepth();
                break;
            case 2:
                if (on) GlStateManager.enableAlpha();
                else GlStateManager.disableAlpha();
                break;
            case 3:
                if (on) GlStateManager.enableLighting();
                else GlStateManager.disableLighting();
                break;
            case 4:
                if (on) GlStateManager.enableCull();
                else GlStateManager.disableCull();
                break;
            default:
                if (on) GlStateManager.enableTexture2D();
                else GlStateManager.disableTexture2D();
                break;
        }
    }

    private static void collectQuads(Map<TextureAtlasSprite, Integer> layers, List<BakedQuad> quads,
        ItemStack stack, int baseTint) {
        if (quads == null) return;

        for (BakedQuad quad : quads) {
            final TextureAtlasSprite sprite = quad.getSprite();

            if (sprite != null && !layers.containsKey(sprite)) {
                final int index = quad.getTintIndex();
                layers.put(sprite, !quad.hasTintIndex() ? 0xFFFFFF : index == 0 ? baseTint : extractItemTint(stack, index));
            }
        }
    }

    private static int extractItemTint(ItemStack stack, int tintIndex) {
        try {
            final int tint = Minecraft.getMinecraft()
                .getItemColors()
                .colorMultiplier(stack, tintIndex) & 0xFFFFFF;

            if (tint != 0x000000) {
                return tint;
            }
        } catch (RuntimeException | LinkageError ignored) {}

        return 0xFFFFFF;
    }

    /** Pixels (ARGB) of one frame of a sprite, either from the loaded atlas data or from the texture file. */
    private static int[] getSpritePixels(TextureAtlasSprite sprite, int frame) {
        try {
            if (sprite.getFrameCount() > frame) {
                final int[][] frameData = sprite.getFrameTextureData(frame);

                if (frameData != null && frameData.length > 0 && frameData[0] != null) {
                    return frameData[0];
                }
            }
        } catch (RuntimeException | LinkageError ignored) {}

        try {
            final BufferedImage img = readSpriteImage(sprite);

            if (img != null) {
                final int width = img.getWidth();
                final int frameHeight = Math.min(width, img.getHeight());
                final int frames = frameHeight > 0 ? img.getHeight() / frameHeight : 1;
                final int index = Math.max(0, Math.min(frame, frames - 1));
                return img.getRGB(0, index * frameHeight, width, frameHeight, null, 0, width);
            }
        } catch (IOException | RuntimeException | LinkageError ignored) {}

        return null;
    }

    private static BufferedImage readSpriteImage(TextureAtlasSprite sprite) throws IOException {
        if (sprite.getIconName() == null) return null;

        try (IResource resource = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(getIconResourceLocation(sprite.getIconName()))) {
            return ImageIO.read(resource.getInputStream());
        }
    }

    private static PaletteEntry computeSpriteEntry(TextureAtlasSprite sprite, int tint) {
        if (sprite == null || sprite.getIconName() == null) {
            final float[] hsv = rgbToHsv(tint);
            return new PaletteEntry(Tones.single(hsv[0], hsv[1], hsv[2]));
        }

        try {
            int frameCount = 1;

            try {
                frameCount = Math.max(1, sprite.getFrameCount());
            } catch (RuntimeException | LinkageError ignored) {}

            final int step = Math.max(1, frameCount / 12);
            final List<Tones> frames = new ArrayList<>();

            for (int f = 0; f < frameCount; f += step) {
                final int[] pixels = getSpritePixels(sprite, f);

                if (pixels != null) {
                    final Tones tones = analyzePixelBuffer(pixels, tint);
                    if (tones != null) frames.add(tones);
                }
            }

            if (!frames.isEmpty()) {
                return frames.size() == 1 ? new PaletteEntry(frames.get(0)) : new PaletteEntry(frames);
            }
        } catch (RuntimeException | LinkageError ignored) {}

        final float[] hsv = rgbToHsv(tint);
        return new PaletteEntry(Tones.single(hsv[0], hsv[1], hsv[2]));
    }

    private static Tones analyzePixelBuffer(int[] pixels, int tint) {
        final PixelAccumulator colors = new PixelAccumulator();
        colors.add(pixels, tint, true);
        return colors.finish();
    }

    /** Accumulate all model layers directly without copying or concatenating their pixel arrays. */
    static final class PixelAccumulator {

        private final double[] binWeight = new double[12];
        private final double[] binR = new double[12];
        private final double[] binG = new double[12];
        private final double[] binB = new double[12];

        private double totalR = 0, totalG = 0, totalB = 0, totalWeight = 0, chromaticWeight = 0;
        private int opaqueCount = 0;
        private int chromaticCount = 0;
        private final float[] hsv = new float[3];

        void add(int[] pixels, int tint, boolean round) {
            // Single sprites historically round to nearest, while layered models truncate.
            final int bias = round ? 127 : 0;
            final int tintR = (tint >> 16) & 255;
            final int tintG = (tint >> 8) & 255;
            final int tintB = tint & 255;
            final boolean white = (tint & 0xFFFFFF) == 0xFFFFFF;

            for (int argb : pixels) {
                final int alpha = argb >>> 24;
                if (alpha < 36) continue;

                int ri = (argb >> 16) & 255;
                int gi = (argb >> 8) & 255;
                int bi = argb & 255;
                if (!white) {
                    ri = (ri * tintR + bias) / 255;
                    gi = (gi * tintG + bias) / 255;
                    bi = (bi * tintB + bias) / 255;
                }

                Color.RGBtoHSB(ri, gi, bi, hsv);
                final float h = hsv[0];
                final float s = hsv[1];
                final float v = hsv[2];
                final float chroma = s * v;

                if (v < 0.08f) continue;
                opaqueCount++;

                float weight = (alpha / 255.0f) * (0.35f + chroma * 1.15f) * (0.40f + v * 0.60f);
                if (v > 0.94f && s < 0.08f) {
                    weight *= 0.20f;
                }

                totalR += ri * weight;
                totalG += gi * weight;
                totalB += bi * weight;
                totalWeight += weight;

                if (chroma >= 0.060f && s >= 0.09f) {
                    chromaticCount++;
                    chromaticWeight += weight;
                    final int bin = Math.min(11, (int) (h * 12.0f));
                    binWeight[bin] += weight;
                    binR[bin] += ri * weight;
                    binG[bin] += gi * weight;
                    binB[bin] += bi * weight;
                }
            }
        }

        Tones finish() {
            if (totalWeight <= 0.001 || opaqueCount == 0) {
                return null;
            }

            int bestBin = -1;
            double bestClusterScore = 0;

            for (int i = 0; i < 12; i++) {
                if (binWeight[i] <= 0) continue;
                final double cluster = binWeight[(i + 11) % 12] * 0.5 + binWeight[i] + binWeight[(i + 1) % 12] * 0.5;
                if (bestBin == -1 || cluster > bestClusterScore) {
                    bestBin = i;
                    bestClusterScore = cluster;
                }
            }

            final float areaCoverage = chromaticCount / (float) opaqueCount;

            if (bestBin != -1 && areaCoverage >= 0.08f && chromaticWeight >= totalWeight * 0.10) {
                double w1 = 0, r1 = 0, g1 = 0, b1 = 0;

                for (int d = -1; d <= 1; d++) {
                    final int idx = (bestBin + d + 12) % 12;
                    w1 += binWeight[idx];
                    r1 += binR[idx];
                    g1 += binG[idx];
                    b1 += binB[idx];
                }

                if (w1 > 0.001) {
                    final float[] hsv1 = Color.RGBtoHSB(clamp255(r1 / w1), clamp255(g1 / w1), clamp255(b1 / w1), null);
                    final float coverageScale = Math.min(1.0f, areaCoverage / 0.22f);
                    final float finalS1 = hsv1[1] * (0.45f + 0.55f * coverageScale);

                    int secondBin = -1;

                    for (int i = 0; i < 12; i++) {
                        int dist = Math.abs(i - bestBin);
                        if (dist > 6) dist = 12 - dist;
                        if (dist >= 2 && binWeight[i] > 0 && (secondBin == -1 || binWeight[i] > binWeight[secondBin])) {
                            secondBin = i;
                        }
                    }

                    if (secondBin != -1 && binWeight[secondBin] >= binWeight[bestBin] * 0.22) {
                        final double w2 = binWeight[secondBin];
                        final float[] hsv2 = Color.RGBtoHSB(
                            clamp255(binR[secondBin] / w2),
                            clamp255(binG[secondBin] / w2),
                            clamp255(binB[secondBin] / w2),
                            null);
                        return Tones.twoTone(
                            hsv1[0],
                            finalS1,
                            hsv1[2],
                            hsv2[0],
                            hsv2[1] * (0.45f + 0.55f * coverageScale),
                            hsv2[2]);
                    }

                    return Tones.single(hsv1[0], finalS1, hsv1[2]);
                }
            }

            Color.RGBtoHSB(
                clamp255(totalR / totalWeight),
                clamp255(totalG / totalWeight),
                clamp255(totalB / totalWeight),
                hsv);
            return Tones.single(0.60f, 0.0f, hsv[2]);
        }
    }

    private static int clamp255(double value) {
        return Math.min(255, Math.max(0, (int) Math.round(value)));
    }

    private static ResourceLocation getIconResourceLocation(String iconName) {
        String domain = "minecraft";
        String path = iconName;
        final int colonIdx = iconName.indexOf(':');

        if (colonIdx >= 0) {
            domain = iconName.substring(0, colonIdx);
            path = iconName.substring(colonIdx + 1);
        }

        return new ResourceLocation(domain, "textures/" + path + ".png");
    }

    private static float[] rgbToHsv(int rgb) {
        return Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
    }

    private static float wrapHue(float h) {
        return h - (float) Math.floor(h);
    }

    private static float lerpHue(float h1, float h2, float t) {
        float diff = h2 - h1;
        if (diff > 0.5f) diff -= 1.0f;
        if (diff < -0.5f) diff += 1.0f;
        return wrapHue(h1 + diff * t);
    }

}
