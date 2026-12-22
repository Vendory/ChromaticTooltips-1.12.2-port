package com.slprime.chromatictooltips.compat.hwyla;

import java.lang.reflect.Field;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Items;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.TooltipHandler;
import com.slprime.chromatictooltips.api.ITooltipRenderer;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipRequest;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.util.ReflectUtil;
import com.slprime.chromatictooltips.util.SectionBox;
import com.slprime.chromatictooltips.util.TooltipRenderUtils;
import com.slprime.chromatictooltips.util.TooltipSpacing;
import com.slprime.chromatictooltips.util.TooltipUtils;

import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.event.WailaRenderEvent;
import mcp.mobius.waila.config.OverlayConfig;
import mcp.mobius.waila.overlay.Tooltip;
import mcp.mobius.waila.overlay.WailaTickHandler;

/**
 * Hwyla / Waila: replaces the frame of the HUD tooltip with the frame of the current theme. Hwyla still draws the text,
 * the icon and its own renderables, we only draw the frame under them and make Hwyla's own frame transparent until
 * {@link WailaRenderEvent.Post}. Hwyla's modid is "waila".
 */
public class HwylaCompat {

    public static final String MOD_ID = "waila";

    // Resolve only when drawing a fluid. This class is queried even without Hwyla installed.
    private static final class IconAccess {
        static final Field STACK = ReflectUtil.findField(Tooltip.class, "stack");
    }

    private static boolean overridden = false;
    private static int savedBg;
    private static int savedGradient1;
    private static int savedGradient2;

    private static String cachedKey = null;
    private static TooltipContext cachedContext = null;
    private static FluidStack cachedFluid = null;
    private static Tooltip hiddenIconTooltip = null;
    private static ItemStack hiddenIconStack = null;
    private static SectionBox cachedBox = null;

    public static boolean isLoaded() {
        return Loader.isModLoaded(MOD_ID);
    }

    public static void clearCache() {
        cachedKey = null;
        cachedContext = null;
        cachedBox = null;
        cachedFluid = null;
    }

    public static void register() {
        TooltipUtils.registerEventListener(new HwylaCompat());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onWailaRenderPre(WailaRenderEvent.Pre event) {
        if (event.isCanceled()) return;

        try {
            if (!prepare(event.getAccessor())) return;

            final TooltipSpacing margin = cachedBox.getMargin();
            final TooltipSpacing padding = cachedBox.getPadding();
            final int width = event.getWidth();
            final int height = event.getHeight();

            // the box draws its decorators at (x + margin) with the width of getWidth() - margin, so the content is
            // sized to make that rectangle exactly the Hwyla one
            cachedBox.setContentSize(width - padding.getInline(), height - padding.getBlock());
            cachedContext.updatePalette();
            cachedBox.draw(
                event.getX() - margin.getLeft(),
                event.getY() - margin.getTop(),
                cachedBox.getWidth(),
                cachedContext);

            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();

            hideHwylaFrame();
            hideHwylaIcon();
        } catch (RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.warn("Hwyla frame replacement failed", e);
            restoreHwylaFrame();
        }
    }

    @SubscribeEvent
    public void onWailaRenderPost(WailaRenderEvent.Post event) {

        if (hiddenIconTooltip != null && cachedFluid != null) {
            try {
                GlStateManager.disableLighting();
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(event.getX() + 5, event.getY() + event.getHeight() / 2 - 8, 0);
                    TooltipRenderUtils.drawFluidStack(cachedFluid, 0);
                } finally {
                    GlStateManager.popMatrix();
                    GlStateManager.color(1f, 1f, 1f, 1f);
                }
            } catch (RuntimeException | LinkageError e) {
                ChromaticTooltips.LOG.warn("Hwyla fluid icon failed", e);
            }
        }

        restoreHwylaIcon();
        restoreHwylaFrame();
    }

    /**
     * For a fluid block Hwyla shows the bucket. The bucket is removed from the tooltip until Post, where the fluid
     * texture is drawn in its place (the space for the icon is already reserved).
     */
    private static void hideHwylaIcon() {

        if (cachedFluid == null || IconAccess.STACK == null) {
            return;
        }

        try {
            final Tooltip tooltip = WailaTickHandler.instance().tooltip;

            if (tooltip == null) {
                return;
            }

            hiddenIconStack = (ItemStack) IconAccess.STACK.get(tooltip);
            IconAccess.STACK.set(tooltip, ItemStack.EMPTY);
            hiddenIconTooltip = tooltip;
        } catch (ReflectiveOperationException | RuntimeException e) {
            hiddenIconTooltip = null;
            hiddenIconStack = null;
        }
    }

    private static void restoreHwylaIcon() {

        if (hiddenIconTooltip == null) {
            return;
        }

        try {
            IconAccess.STACK.set(hiddenIconTooltip, hiddenIconStack);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // nothing to restore
        }

        hiddenIconTooltip = null;
        hiddenIconStack = null;
    }

    /**
     * The palette comes from the target: the spawn egg for a mob, the fluid itself for a fluid block, otherwise the
     * stack Hwyla shows.
     */
    private static boolean prepare(IWailaCommonAccessor accessor) {
        TooltipTarget target = null;
        String key = null;

        final Entity entity = accessor.getEntity();
        final ItemStack egg = entity != null ? getSpawnEgg(entity) : null;

        if (egg != null) {
            target = TooltipTarget.ofItem(egg);
            key = "entity:" + EntityList.getKey(entity);
        } else if (entity == null && accessor.getBlock() != null) {
            final Fluid fluid = FluidRegistry.lookupFluidForBlock(accessor.getBlock());

            if (fluid != null) {
                target = TooltipTarget.ofFluid(new FluidStack(fluid, 1000));
                key = "fluid:" + fluid.getName();
            }
        }

        if (target == null) {
            final ItemStack stack = accessor.getStack();

            if (stack != null && !stack.isEmpty()) {
                target = TooltipTarget.ofItem(stack);
                key = "item:" + stack.getItem()
                    .getRegistryName() + ":" + stack.getMetadata() + ":" + stack.getTagCompound();
            } else {
                target = TooltipTarget.ofItem(null);
                key = "none";
            }
        }

        if (cachedContext != null && cachedBox != null && key.equals(cachedKey)) {
            return true;
        }

        cachedFluid = target.isFluid() ? target.getFluid() : null;

        final TooltipRequest request = new TooltipRequest(null, target, new TooltipLines(), null);
        final ITooltipRenderer renderer = TooltipHandler.getRendererFor(request);

        if (renderer == null) {
            clearCache();
            return false;
        }

        cachedKey = key;
        cachedContext = new TooltipContext(request, renderer);
        cachedBox = new SectionBox(renderer.getStyle());
        return true;
    }

    private static ItemStack getSpawnEgg(Entity entity) {
        final ResourceLocation id = EntityList.getKey(entity);

        if (id == null || !EntityList.ENTITY_EGGS.containsKey(id)) {
            return null;
        }

        final ItemStack egg = new ItemStack(Items.SPAWN_EGG);
        ItemMonsterPlacer.applyEntityIdToItemStack(egg, id);
        return egg;
    }

    private static void hideHwylaFrame() {
        if (!overridden) {
            savedBg = OverlayConfig.bgcolor;
            savedGradient1 = OverlayConfig.gradient1;
            savedGradient2 = OverlayConfig.gradient2;
            overridden = true;
        }

        OverlayConfig.bgcolor = 0;
        OverlayConfig.gradient1 = 0;
        OverlayConfig.gradient2 = 0;
    }

    private static void restoreHwylaFrame() {
        if (!overridden) return;

        OverlayConfig.bgcolor = savedBg;
        OverlayConfig.gradient1 = savedGradient1;
        OverlayConfig.gradient2 = savedGradient2;
        overridden = false;
    }

}
