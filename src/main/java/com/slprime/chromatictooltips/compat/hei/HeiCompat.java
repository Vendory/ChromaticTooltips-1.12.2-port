package com.slprime.chromatictooltips.compat.hei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;
import com.slprime.chromatictooltips.config.StackAmountConfig;

/**
 * Glue between ChromaticTooltips and HEI (Had Enough Items, the Cleanroom JEI fork, modid "jei").
 * <p>
 * This class must not import anything from {@code mezz.jei}: it is loaded even when HEI is absent. The HEI-facing
 * part lives in {@link HeiPlugin}, which only HEI ever loads.
 * <p>
 * HEI draws its tooltips through {@code GuiUtils.drawHoveringText}, so the {@code RenderTooltipEvent.Pre} hook already
 * catches them. What the event does not tell us is the ingredient behind the tooltip:
 * <ul>
 * <li>fluids in the ingredient list: HEI passes the filled bucket as the stack, so a bucket tooltip would be drawn;</li>
 * <li>fluids in recipes: HEI passes no stack at all, so only plain text lines would be drawn;</li>
 * <li>recipe slots: the extra lines HEI adds (recipe callbacks, "accepts any") would be lost.</li>
 * </ul>
 * The ingredient under the mouse is available from HEI's runtime and resolves all three.
 */
public final class HeiCompat {

    public static final String HEI_MOD_ID = "jei";

    private static final String PIN_HINT_KEY = "hei.tooltip.recipe.ingredient_pin";
    private static final String AMOUNT_KEY = "jei.tooltip.liquid.amount";

    private static Supplier<Object> hoveredIngredient = null;
    private static Supplier<ITooltipComponent> previewSupplier = null;

    private static java.util.function.Function<java.awt.Point, Pinned> pinnedSupplier = null;
    private static java.util.function.BooleanSupplier recipeSlotSupplier = null;

    static void setRecipeSlotSupplier(java.util.function.BooleanSupplier supplier) {
        recipeSlotSupplier = supplier;
    }

    /** True when the mouse is over a slot of the HEI recipe screen (or HEI has such a slot's tooltip pinned). */
    public static boolean isRecipeSlotHovered() {
        final java.util.function.BooleanSupplier supplier = recipeSlotSupplier;

        try {
            return supplier != null && supplier.getAsBoolean();
        } catch (RuntimeException | LinkageError e) {
            warn("recipe slot supplier failed: " + e);
            return false;
        }
    }

    /** The slot HEI pinned with Shift: its displayed ingredient and its grid. */
    public static final class Pinned {

        public final Object ingredient;
        public final ITooltipComponent preview;
        /** True when the event is the pinned slot's own tooltip; false for any other tooltip drawn while pinned. */
        public final boolean own;

        Pinned(Object ingredient, ITooltipComponent preview, boolean own) {
            this.ingredient = ingredient;
            this.preview = preview;
            this.own = own;
        }
    }

    static void setPinnedSupplier(java.util.function.Function<java.awt.Point, Pinned> supplier) {
        pinnedSupplier = supplier;
    }

    /**
     * Non-null while HEI has a tooltip pinned. {@code own} tells whether {@code eventMouse} is the point where it was
     * pinned, i.e. the event is the pinned slot's own tooltip (HEI draws it every frame at the frozen position,
     * wherever the mouse is now).
     */
    public static Pinned getPinned(java.awt.Point eventMouse) {
        final java.util.function.Function<java.awt.Point, Pinned> supplier = pinnedSupplier;

        if (supplier == null) {
            return null;
        }

        try {
            return supplier.apply(eventMouse);
        } catch (RuntimeException | LinkageError e) {
            warn("pinned supplier failed: " + e);
            return null;
        }
    }

    private HeiCompat() {}

    public static boolean isLoaded() {
        return Loader.isModLoaded(HEI_MOD_ID);
    }

    static void setPreviewSupplier(Supplier<ITooltipComponent> supplier) {
        previewSupplier = supplier;
    }

    /**
     * The grid of every ingredient the hovered recipe slot accepts (oredict and similar), only while Shift is held, or
     * null.
     */
    public static ITooltipComponent getHoveredPreview() {
        final Supplier<ITooltipComponent> supplier = previewSupplier;

        if (supplier == null || !com.slprime.chromatictooltips.util.TooltipUtils.isShiftKeyDown()) {
            return null;
        }

        try {
            return supplier.get();
        } catch (RuntimeException | LinkageError e) {
            warn("preview supplier failed: " + e);
            return null;
        }
    }

    /** Called by {@link HeiPlugin} once the HEI runtime exists. */
    static void setHoveredIngredientSupplier(Supplier<Object> supplier) {
        hoveredIngredient = supplier;
    }

    /**
     * The ingredient HEI currently has under the mouse (ingredient list, bookmarks or recipe screen), or null.
     * Returns {@link ItemStack}, {@link FluidStack} or another ingredient type; never throws.
     */
    public static Object getHoveredIngredient() {
        final Supplier<Object> supplier = hoveredIngredient;

        if (supplier == null) {
            return null;
        }

        try {
            return supplier.get();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /**
     * Lines HEI added after the plain item tooltip: recipe callbacks, "accepts any ..." and similar. The mod name
     * line (ChromaticTooltips draws its own) and HEI's pin hint (the pinned preview grid is not drawn) are dropped.
     */
    public static List<String> extraLinesForItem(ItemStack stack, List<String> lines) {
        final Minecraft mc = Minecraft.getMinecraft();
        final int baseSize;

        try {
            final ITooltipFlag flag = mc.gameSettings.advancedItemTooltips ? ITooltipFlag.TooltipFlags.ADVANCED
                : ITooltipFlag.TooltipFlags.NORMAL;
            baseSize = stack.getTooltip(mc.player, flag)
                .size();
        } catch (RuntimeException | LinkageError e) {
            return Collections.emptyList();
        }

        final ResourceLocation name = stack.getItem()
            .getRegistryName();
        return collectExtras(lines, baseSize, name != null ? name.getNamespace() : null, null);
    }

    /**
     * Lines HEI added after the fluid name: recipe callbacks and similar. The amount line (shown by the amount
     * enricher) and the mod name line are dropped.
     */
    public static List<String> extraLinesForFluid(FluidStack fluid, List<String> lines) {
        return collectExtras(lines, 1, FluidRegistry.getModId(fluid), fluid);
    }

    /**
     * True when the tooltip really belongs to the hovered fluid: either HEI passed a container (filled bucket) that
     * holds exactly this fluid, or the first line is the fluid's name.
     */
    public static boolean isTooltipOfFluid(FluidStack fluid, ItemStack stack, List<String> lines) {

        if (fluid == null) {
            return false;
        }

        if (stack != null && !stack.isEmpty()) {
            try {
                final ItemStack single = stack.copy();
                single.setCount(1);
                final FluidStack contained = FluidUtil.getFluidContained(single);

                if (contained != null && contained.isFluidEqual(fluid)) {
                    return true;
                }
            } catch (RuntimeException | LinkageError e) {
                // fall through to the title check
            }
        }

        return titleMatchesFluid(fluid, lines);
    }

    /**
     * Extra lines for a fluid tooltip. When HEI passed a container stack, its normal tooltip (name, ids, ...) is skipped
     * first, otherwise only the fluid name line is.
     */
    public static List<String> extraLinesForFluid(FluidStack fluid, ItemStack stack, List<String> lines) {

        if (stack == null || stack.isEmpty() || titleMatchesFluid(fluid, lines)) {
            return extraLinesForFluid(fluid, lines);
        }

        final Minecraft mc = Minecraft.getMinecraft();
        final int baseSize;

        try {
            final ITooltipFlag flag = mc.gameSettings.advancedItemTooltips ? ITooltipFlag.TooltipFlags.ADVANCED
                : ITooltipFlag.TooltipFlags.NORMAL;
            baseSize = stack.getTooltip(mc.player, flag)
                .size();
        } catch (RuntimeException | LinkageError e) {
            return Collections.emptyList();
        }

        return collectExtras(lines, baseSize, FluidRegistry.getModId(fluid), fluid);
    }

    /** True when the first line is the fluid's name, so the tooltip really belongs to the hovered fluid. */
    public static boolean titleMatchesFluid(FluidStack fluid, List<String> lines) {

        if (fluid == null || lines == null || lines.isEmpty() || lines.get(0) == null) {
            return false;
        }

        try {
            final String expected = TextFormatting.getTextWithoutFormattingCodes(fluid.getLocalizedName());
            final String actual = TextFormatting.getTextWithoutFormattingCodes(lines.get(0));
            return expected != null && expected.equals(actual);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Lines of a gas tooltip without the title and without HEI's own mod name line. */
    public static List<String> extraLinesForGas(List<String> lines) {
        return collectExtras(lines, 1, GasCompat.MOD_ID, null);
    }

    private static List<String> collectExtras(List<String> lines, int skip, String modId, FluidStack fluid) {

        if (lines == null || lines.size() <= skip) {
            return Collections.emptyList();
        }

        final String modName = getModName(modId);
        final String pinHint = strip(I18n.format(PIN_HINT_KEY));
        final String amountLine = fluid != null ? strip(I18n.format(AMOUNT_KEY, fluid.amount)) : null;
        final String amountPrefix = fluid != null ? fluid.amount + " /" : null;
        final List<String> extras = new ArrayList<>();

        // the amount enricher writes the amount (in L, split in buckets) while Shift is held; without Shift HEI's own
        // "N mB" line stays
        final boolean shift = com.slprime.chromatictooltips.util.TooltipUtils.isShiftKeyDown();

        for (int i = skip; i < lines.size(); i++) {
            final String line = lines.get(i);

            if (line == null) {
                continue;
            }

            final String plain = strip(line);

            if (plain.equals(modName) || plain.equals(modId) || plain.equals(pinHint) || isModNameLine(line, plain)) {
                continue;
            }

            if (shift && isAmountLine(plain, amountLine, amountPrefix, fluid)) {
                continue;
            }

            extras.add(line);
        }

        return extras;
    }

    private static final java.util.regex.Pattern MB_LINE = java.util.regex.Pattern
        .compile("^([0-9][0-9,.\\s]*?)\\s*mB$");

    /** HEI's amount line of a fluid or a gas, only when the amount enricher shows the amount itself. */
    private static boolean isAmountLine(String plain, String amountLine, String amountPrefix, FluidStack fluid) {
        long amount = -1;

        if (fluid != null && (plain.equals(amountLine) || plain.startsWith(amountPrefix))) {
            amount = fluid.amount;
        } else {
            final java.util.regex.Matcher m = MB_LINE.matcher(plain.replace('\u00A0', ' '));

            if (m.matches()) {
                try {
                    amount = Long.parseLong(m.group(1).replaceAll("[^0-9]", ""));
                } catch (NumberFormatException e) {
                    return false;
                }
            }
        }

        return amount >= 0 && (!StackAmountConfig.hideWhenBelowMaxStackSize || amount > 144);
    }

    private static java.util.Set<String> modNames = null;

    /** HEI's italic mod name line, also when it names another mod than the ingredient's own (Mekanism gases). */
    private static boolean isModNameLine(String line, String plain) {

        if (!line.contains(TextFormatting.ITALIC.toString())) {
            return false;
        }

        if (modNames == null) {
            final java.util.Set<String> names = new java.util.HashSet<>();

            for (ModContainer container : Loader.instance()
                .getModList()) {
                names.add(strip(container.getName()));
            }

            modNames = names;
        }

        return modNames.contains(plain);
    }

    private static String getModName(String modId) {

        if (modId == null) {
            return null;
        }

        final ModContainer container = Loader.instance()
            .getIndexedModList()
            .get(modId);

        return container != null ? strip(container.getName()) : modId;
    }

    private static String strip(String text) {
        final String plain = text != null ? TextFormatting.getTextWithoutFormattingCodes(text) : null;
        return plain != null ? plain.trim() : "";
    }

    /** Logs a failure of the HEI integration; the same message in a row is logged once. */
    public static void warn(String message) {

        if (!message.equals(lastWarning)) {
            lastWarning = message;
            ChromaticTooltips.LOG.warn("HEI compat: " + message);
        }
    }

    private static String lastWarning = "";

    static void logRuntime() {
        ChromaticTooltips.LOG.info("HEI runtime found, HEI tooltips will use the ingredient under the mouse");
    }

}
