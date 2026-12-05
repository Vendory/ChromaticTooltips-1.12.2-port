package com.slprime.chromatictooltips.util;

import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventBus;
import net.minecraftforge.fml.common.eventhandler.IEventListener;

import com.slprime.chromatictooltips.ChromaticTooltips;

/**
 * ChromaticTooltips cancels Forge's {@link RenderTooltipEvent.Pre}, so Forge never posts {@code PostText}. Mods that
 * draw extras there (AppleSkin food bars, Quark shulker / map / food previews, ...) would draw nothing. This bridge
 * remembers the vanilla stack and lines of the cancelled event and posts {@code PostText} once our tooltip is drawn.
 * <p>
 * Mods place their extras by the vanilla layout (text line positions), so the result is only approximate.
 */
public final class ForgeTooltipBridge {

    private static ItemStack stack;
    private static List<String> lines;
    private static FontRenderer font;

    /**
     * Handlers that duplicate what this mod already draws itself (food values, armor / attack icons). They are skipped
     * when PostText is dispatched, otherwise they draw a second box / stray icons on top of our tooltip.
     */
    private static final String[] SKIPPED_LISTENERS = { "squeek.appleskin.client.TooltipOverlayHandler",
        "vazkii.quark.client.feature.VisualStatDisplay", "vazkii.quark.client.feature.FoodTooltip" };

    private ForgeTooltipBridge() {}

    private static boolean isSkipped(IEventListener listener) {
        final String name = String.valueOf(listener);

        for (String skipped : SKIPPED_LISTENERS) {
            if (name.contains(skipped)) return true;
        }

        return false;
    }

    private static void dispatch(RenderTooltipEvent.PostText event) throws ReflectiveOperationException {
        final Field busField = EventBus.class.getDeclaredField("busID");
        busField.setAccessible(true);
        final int busId = busField.getInt(MinecraftForge.EVENT_BUS);

        for (IEventListener listener : event.getListenerList()
            .getListeners(busId)) {
            if (isSkipped(listener)) continue;

            try {
                listener.invoke(event);
            } catch (RuntimeException | LinkageError e) {
                ChromaticTooltips.LOG.warn("PostText listener failed: {}", listener, e);
            }
        }
    }

    public static void remember(ItemStack s, List<String> l, FontRenderer f) {
        if (s == null || s.isEmpty()) {
            stack = null;
            lines = null;
            font = null;
            return;
        }

        stack = s;
        lines = l != null ? new ArrayList<>(l) : new ArrayList<>();
        font = f;
    }

    public static void postText(ItemStack current, Rectangle area) {
        final ItemStack s = stack;
        final List<String> l = lines;
        final FontRenderer f = font;

        if (s == null || current == null || current.isEmpty() || !ItemStack.areItemStacksEqual(s, current)) {
            return;
        }

        stack = null;
        lines = null;
        font = null;

        // No extra Z translate: mods already offset themselves (Quark draws at z 700), and the GUI projection
        // clips at z 1000, so an extra offset hides the items of the shulker preview.
        final RenderTooltipEvent.PostText event = new RenderTooltipEvent.PostText(s, l, area.x, area.y, f, area.width, area.height);

        GlStateManager.pushMatrix();
        try {
            try {
                dispatch(event);
            } catch (ReflectiveOperationException | RuntimeException e) {
                // cannot filter the listeners: fall back to a plain post
                MinecraftForge.EVENT_BUS.post(event);
            }
        } catch (RuntimeException | LinkageError e) {
            ChromaticTooltips.LOG.warn("PostText bridge failed", e);
        } finally {
            GlStateManager.popMatrix();
        }
    }

}
