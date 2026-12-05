package com.slprime.chromatictooltips.compat.hei;

import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.client.renderer.GlStateManager;

import org.lwjgl.opengl.GL11;

import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IRecipesGui;
import mezz.jei.gui.ingredients.GuiIngredient;
import mezz.jei.gui.ingredients.IngredientListPreview;
import mezz.jei.gui.recipes.PinnedIngredientTooltip;
import mezz.jei.gui.recipes.RecipeLayout;
import mezz.jei.gui.recipes.RecipesGui;
import mezz.jei.input.MouseHelper;
import mezz.jei.render.IngredientListBatchRenderer;
import mezz.jei.render.IngredientListSlot;
import mezz.jei.render.IngredientRenderer;

import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;

/**
 * HEI's grid of every ingredient a recipe slot accepts (oredict and the like), drawn inside the tooltip. HEI draws
 * it itself only in its own tooltip, which this mod replaces. Only HEI ever loads this class (see {@link HeiPlugin}).
 */
public class HeiPreviewComponent implements ITooltipComponent {

    private static Field layoutsField;
    private static Field pinnedField;
    private static boolean fieldsResolved = false;

    private final IngredientListPreview preview;

    private HeiPreviewComponent(IngredientListPreview preview) {
        this.preview = preview;
    }

    /** The grid of the recipe slot under the mouse (or the one pinned with Shift), or null. */
    @SuppressWarnings("unchecked")
    static boolean isRecipeSlotHovered(IJeiRuntime runtime) {

        try {
            final IRecipesGui gui = runtime.getRecipesGui();

            if (!(gui instanceof RecipesGui) || !resolveFields()) {
                return false;
            }

            if (pinnedField.get(gui) != null) {
                return true;
            }

            final int mouseX = MouseHelper.getX();
            final int mouseY = MouseHelper.getY();

            for (RecipeLayout layout : (List<RecipeLayout>) layoutsField.get(gui)) {

                if (layout.getGuiIngredientUnderMouse(mouseX, mouseY) != null) {
                    return true;
                }
            }

            return false;
        } catch (Throwable e) {
            return false;
        }
    }

    static ITooltipComponent forHovered(IJeiRuntime runtime) {

        try {
            final IRecipesGui gui = runtime.getRecipesGui();

            if (!(gui instanceof RecipesGui) || !resolveFields()) {
                return null;
            }

            final int mouseX = MouseHelper.getX();
            final int mouseY = MouseHelper.getY();
            final PinnedIngredientTooltip pinned = (PinnedIngredientTooltip) pinnedField.get(gui);
            GuiIngredient<?> slot = null;

            if (pinned != null) {
                // the mouse is over a cell of the pinned grid: this tooltip is the one of that cell
                if (pinned.getIngredientUnderMouse(mouseX, mouseY) != null) {
                    return null;
                }

                slot = pinned.getSlot();
            } else {
                for (RecipeLayout layout : (List<RecipeLayout>) layoutsField.get(gui)) {
                    slot = layout.getGuiIngredientUnderMouse(mouseX, mouseY);

                    if (slot != null) {
                        break;
                    }
                }
            }

            if (slot == null) {
                return null;
            }

            return previewOf(slot);
        } catch (Throwable e) {
            warn("forHovered failed: " + e);
            return null;
        }
    }

    private static ITooltipComponent previewOf(GuiIngredient<?> slot) {
        final IngredientListPreview preview = slot.getIngredientPreview();

        if (preview != null) {
            final HeiPreviewComponent component = new HeiPreviewComponent(preview);

            if (component.getWidth() > 0 && component.getHeight() > 0) {
                return component;
            }
        }

        // HEI gave no usable grid for this slot: a plain grid (no clicks) of everything the slot accepts
        return VariantGridComponent.of(allIngredientsOf(slot));
    }

    /**
     * The tooltip HEI pinned with Shift, when {@code eventMouse} is the point it was pinned at. HEI redraws it every
     * frame at that point, however far the mouse has moved since, so the slot is taken from the pin, not from the mouse.
     */
    static HeiCompat.Pinned forPinned(IJeiRuntime runtime, java.awt.Point eventMouse) {

        try {
            final IRecipesGui gui = runtime.getRecipesGui();

            if (!(gui instanceof RecipesGui) || !resolveFields()) {
                return null;
            }

            final PinnedIngredientTooltip pinned = (PinnedIngredientTooltip) pinnedField.get(gui);

            if (pinned == null) {
                return null;
            }

            if (pinned.getScreenMouseX() != eventMouse.x || pinned.getScreenMouseY() != eventMouse.y) {
                return new HeiCompat.Pinned(null, null, false);
            }

            final GuiIngredient<?> slot = pinned.getSlot();
            return new HeiCompat.Pinned(slot.getDisplayedIngredient(), previewOf(slot), true);
        } catch (Throwable e) {
            warn("forPinned failed: " + e);
            return null;
        }
    }

    private static List<?> allIngredientsOf(GuiIngredient<?> slot) {

        try {
            final Object result = slot.getClass()
                .getMethod("getAllIngredients")
                .invoke(slot);
            return result instanceof List ? (List<?>) result : null;
        } catch (Throwable e) {
            return null;
        }
    }

    static void warn(String message) {
        HeiCompat.warn(message);
    }

    private static boolean resolveFields() {

        if (!fieldsResolved) {
            fieldsResolved = true;

            try {
                layoutsField = RecipesGui.class.getDeclaredField("recipeLayouts");
                layoutsField.setAccessible(true);
                pinnedField = RecipesGui.class.getDeclaredField("pinnedTooltip");
                pinnedField.setAccessible(true);
            } catch (Throwable e) {
                layoutsField = null;
                pinnedField = null;
            }
        }

        return layoutsField != null && pinnedField != null;
    }

    @Override
    public int getWidth() {
        final IngredientListBatchRenderer renderer = this.preview.getRenderer();
        renderer.moveSlotsToFit(Integer.MAX_VALUE);
        return renderer.getWidth();
    }

    @Override
    public int getHeight() {
        final IngredientListBatchRenderer renderer = this.preview.getRenderer();
        renderer.moveSlotsToFit(Integer.MAX_VALUE);
        return renderer.getHeight();
    }

    @Override
    public int getSpacing() {
        return 4;
    }

    @Override
    public void draw(int x, int y, int availableWidth, TooltipContext context) {
        final boolean lighting = GL11.glGetBoolean(GL11.GL_LIGHTING);
        final boolean depth = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
        final boolean blend = GL11.glGetBoolean(GL11.GL_BLEND);
        final boolean alpha = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);
        final IngredientListBatchRenderer renderer = this.preview.getRenderer();

        // HEI keeps the origin of the previous frame and bakes it into the cell positions, so the grid is laid out
        // at (0, 0) and moved by the matrix, then laid out again at its real place for HEI's own hit testing (clicks)
        renderer.setRenderOrigin(0, 0);
        renderer.moveSlotsToFit(Integer.MAX_VALUE);
        final int width = renderer.getWidth();
        final int height = renderer.getHeight();

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 400);

        try {
            drawFrames(width, height);
            renderer.render(Minecraft.getMinecraft());
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1f, 1f, 1f, 1f);

            renderer.setRenderOrigin(x, y);
            renderer.moveSlotsToFit(Integer.MAX_VALUE);
            this.preview.setTooltipBounds(new Rectangle(x, y, width, height));

            // HEI draws this highlight itself, but before this deferred tooltip, so the tooltip background hides it
            try {
                this.preview.drawHighlight(MouseHelper.getX(), MouseHelper.getY());
            } catch (RuntimeException | LinkageError e) {
                warn("highlight failed: " + e);
            }

            drawHoverInfo(x, y);
            GlStateManager.color(1f, 1f, 1f, 1f);

            if (lighting) GlStateManager.enableLighting();
            else GlStateManager.disableLighting();

            if (depth) GlStateManager.enableDepth();
            else GlStateManager.disableDepth();

            if (blend) GlStateManager.enableBlend();
            else GlStateManager.disableBlend();

            if (alpha) GlStateManager.enableAlpha();
            else GlStateManager.disableAlpha();
        }
    }

    private static final int FRAME_COLOR = 0x40FFFFFF;
    private static final int CELL_COLOR = 0x30000000;
    private static final int CELL_BORDER_COLOR = 0x28FFFFFF;
    private static final int HOVER_BORDER_COLOR = 0xFFFFFFFF;

    private static void drawOutline(int l, int t, int r, int b, int color) {
        Gui.drawRect(l, t, r, t + 1, color);
        Gui.drawRect(l, b - 1, r, b, color);
        Gui.drawRect(l, t + 1, l + 1, b - 1, color);
        Gui.drawRect(r - 1, t + 1, r, b - 1, color);
    }

    /** A frame around the whole grid and a dark framed square behind every cell; the grid is at (0, 0) here. */
    private void drawFrames(int width, int height) {

        try {
            GlStateManager.disableDepth();
            GlStateManager.disableLighting();
            drawOutline(-3, -3, width + 3, height + 3, FRAME_COLOR);

            for (IngredientListSlot slot : this.preview.getSlots()) {

                if (slot.getIngredientRenderer() == null) {
                    continue;
                }

                final Rectangle a = slot.getArea();
                Gui.drawRect(a.x, a.y, a.x + a.width, a.y + a.height, CELL_COLOR);
                drawOutline(a.x, a.y, a.x + a.width, a.y + a.height, CELL_BORDER_COLOR);
            }
        } catch (RuntimeException | LinkageError e) {
            warn("frames failed: " + e);
        }
    }

    /** A bright frame around the cell under the mouse and its name next to the mouse (HEI's own cell tooltip is not drawn). */
    private void drawHoverInfo(int x, int y) {

        try {
            final int mouseX = MouseHelper.getX();
            final int mouseY = MouseHelper.getY();
            final IngredientListSlot slot = this.preview.getRenderer()
                .getSlotAtScreen(mouseX, mouseY);
            final IngredientRenderer<?> cell = slot != null ? slot.getIngredientRenderer() : null;

            if (cell == null) {
                return;
            }

            final Minecraft mc = Minecraft.getMinecraft();
            final Rectangle a = slot.getArea();

            GlStateManager.disableDepth();
            GlStateManager.disableLighting();
            drawOutline(x + a.x, y + a.y, x + a.x + a.width, y + a.y + a.height, HOVER_BORDER_COLOR);

            final String name = nameOf(cell.getElement().getIngredient());

            if (name == null || name.isEmpty()) {
                return;
            }

            final int w = mc.fontRenderer.getStringWidth(name) + 8;
            final int h = 12;
            final ScaledResolution sr = new ScaledResolution(mc);
            int lx = mouseX + 12;
            int ly = mouseY - 14;

            if (lx + w > sr.getScaledWidth() - 2) {
                lx = mouseX - w - 6;
            }

            if (ly < 2) {
                ly = mouseY + 16;
            }

            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 500);
            Gui.drawRect(lx, ly, lx + w, ly + h, 0xF0100010);
            drawOutline(lx, ly, lx + w, ly + h, 0xB0FFFFFF);
            mc.fontRenderer.drawStringWithShadow(name, lx + 4, ly + 2, 0xFFFFFF);
            GlStateManager.popMatrix();
        } catch (RuntimeException | LinkageError e) {
            warn("hover info failed: " + e);
        }
    }

    private static String nameOf(Object ingredient) {

        if (ingredient instanceof ItemStack stack) {
            return stack.getRarity().color + stack.getDisplayName();
        }

        if (ingredient instanceof FluidStack fluid) {
            return fluid.getLocalizedName();
        }

        return ingredient != null ? com.slprime.chromatictooltips.compat.mekanism.GasCompat.localizedNameOf(ingredient) : null;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this.preview);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof HeiPreviewComponent other && other.preview == this.preview;
    }

}
