package com.slprime.chromatictooltips;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.inventory.Slot;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipRequest;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.compat.hei.HeiCompat;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;
import com.slprime.chromatictooltips.util.ForgeTooltipBridge;

/**
 * Replaces the vanilla / Forge tooltip drawing. In 1.12.2 every tooltip goes through
 * {@code GuiUtils.drawHoveringText}, which posts a cancellable {@link RenderTooltipEvent.Pre}.
 * Cancelling it is enough, so no mixins are required.
 */
public class TooltipEventHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderTooltipPre(RenderTooltipEvent.Pre event) {
        final ItemStack stack = event.getStack();
        final List<String> lines = event.getLines();

        ForgeTooltipBridge.remember(stack, lines, event.getFontRenderer());

        if (drawHeiIngredientTooltip(stack, lines, new java.awt.Point(event.getX(), event.getY()))) {
            // HEI ingredient (fluid, or item with the extra lines of a recipe slot)
        } else if (drawRecordedStackTooltip(stack, lines)) {
            // lines that were built by ItemStack.getTooltip a moment ago (BetterQuesting and similar GUIs)
        } else if (drawHoveredSlotTooltip(stack, lines)) {
            // mods that call drawHoveringText(List) without a stack (AE2 terminals)
        } else if (drawFluidByLines(stack, lines)) {
            // tank tooltips of CoFH/Thermal GUIs: "Water", "1,000 / 10,000 mB"
        } else if (stack != null && !stack.isEmpty()) {
            TooltipHandler.drawHoveringText(stack, getContextLines(stack));
        } else if (lines != null && !lines.isEmpty()) {
            TooltipHandler.drawHoveringText(lines);
        }

        event.setCanceled(true);
    }

    /**
     * Tooltips of the HEI ingredient list, bookmarks and recipe screen. The event alone cannot say which ingredient it
     * is for (fluids arrive as a filled bucket or as plain lines), so the ingredient under the mouse is asked from HEI.
     *
     * @return true when the tooltip was handed to the tooltip handler
     */
    protected static boolean drawHeiIngredientTooltip(ItemStack stack, List<String> lines, java.awt.Point mouse) {

        if (lines == null || lines.isEmpty() || !HeiCompat.isLoaded()) {
            return false;
        }

        // Shift: HEI pins the recipe slot's tooltip and redraws it every frame at the pinned point, wherever the mouse
        // is; that tooltip is recognised by its position and takes its ingredient and grid from the pin
        final HeiCompat.Pinned pinned = HeiCompat.getPinned(mouse);

        if (pinned != null && !pinned.own) {
            // HEI also draws the tooltip of the grid cell under the mouse; the handler keeps one tooltip and the last
            // call wins its position, so it would drag the pinned tooltip after the mouse. Not drawn while pinned.
            return true;
        }

        final Object ingredient = pinned != null ? pinned.ingredient : HeiCompat.getHoveredIngredient();
        final ITooltipComponent preview = pinned != null ? pinned.preview
            : (ingredient != null ? HeiCompat.getHoveredPreview() : null);

        final boolean recipeSlot = ingredient != null && (pinned != null || HeiCompat.isRecipeSlotHovered());

        if (ingredient instanceof FluidStack fluid) {

            if (HeiCompat.isTooltipOfFluid(fluid, stack, lines)) {
                TooltipHandler.drawHoveringText(
                    new TooltipRequest(
                        null,
                        TooltipTarget.ofFluid(fluid),
                        new TooltipLines(withPreview(HeiCompat.extraLinesForFluid(fluid, stack, lines), preview))
                            .recipeSlot(recipeSlot),
                        preview != null ? mouse : null));
                return true;
            }

        } else if (drawGasTooltip(GasCompat.gasOf(ingredient), GasCompat.amountOf(ingredient), lines, preview, mouse, recipeSlot)) {
            return true;
        } else if (ingredient instanceof ItemStack hovered && stack != null
            && !stack.isEmpty()
            && (preview != null || ItemStack.areItemsEqual(hovered, stack))) {
                TooltipHandler.drawHoveringText(
                    new TooltipRequest(
                        null,
                        TooltipTarget.ofItem(stack),
                        new TooltipLines(withPreview(HeiCompat.extraLinesForItem(stack, lines), preview))
                            .recipeSlot(recipeSlot),
                        preview != null ? mouse : null));
                return true;
            }

        return false;
    }

    private static List<Object> withPreview(List<String> extras, ITooltipComponent preview) {
        final List<Object> result = new ArrayList<>(extras);

        if (preview != null) {
            // a gap between the last line ("Accepts any ...") and the grid
            result.add(new com.slprime.chromatictooltips.component.SpaceComponent(4));
            result.add(preview);
        }

        return result;
    }

    /** Mekanism gas / slurry: the lines are kept, the colours are those of the gas. */
    protected static boolean drawGasTooltip(Object gas, long amount, List<String> lines, ITooltipComponent preview,
        java.awt.Point mouse, boolean recipeSlot) {

        if (gas == null || lines == null || lines.isEmpty()) {
            return false;
        }

        final String title = TextFormatting.getTextWithoutFormattingCodes(lines.get(0));
        final String expected = TextFormatting.getTextWithoutFormattingCodes(String.valueOf(GasCompat.localizedNameOf(gas)));

        if (title == null || expected == null || !title.trim().equals(expected.trim())) {
            return false;
        }

        TooltipHandler.drawHoveringText(
            new TooltipRequest(
                null,
                TooltipTarget.ofGas(gas, GasCompat.nameOf(gas), amount),
                new TooltipLines(withPreview(HeiCompat.extraLinesForGas(lines), preview)).recipeSlot(recipeSlot),
                preview != null ? mouse : null));
        return true;
    }

    private static final int RECORD_LIMIT = 16;
    private static final long RECORD_MAX_AGE_MS = 250;
    private static final Deque<ItemTooltipRecord> RECORDS = new ArrayDeque<>();

    private static final class ItemTooltipRecord {

        final ItemStack stack;
        final List<String> lines;
        final long time = System.currentTimeMillis();

        ItemTooltipRecord(ItemStack stack, List<String> lines) {
            this.stack = stack;
            this.lines = lines;
        }
    }

    /**
     * Remembers which stack the tooltip lines were built for. GUIs that keep only the lines (BetterQuesting panels)
     * call {@code drawHoveringText(List)} right after {@code ItemStack.getTooltip}, so the stack can be found again.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemTooltip(ItemTooltipEvent event) {
        final ItemStack stack = event.getItemStack();

        if (stack == null || stack.isEmpty()) {
            return;
        }

        synchronized (RECORDS) {
            RECORDS.addFirst(new ItemTooltipRecord(stack, event.getToolTip()));

            while (RECORDS.size() > RECORD_LIMIT) {
                RECORDS.removeLast();
            }
        }
    }

    protected static boolean drawRecordedStackTooltip(ItemStack stack, List<String> lines) {

        if ((stack != null && !stack.isEmpty()) || lines == null || lines.isEmpty()) {
            return false;
        }

        final long now = System.currentTimeMillis();
        ItemStack found = null;

        synchronized (RECORDS) {
            for (ItemTooltipRecord record : RECORDS) {

                if (now - record.time > RECORD_MAX_AGE_MS) {
                    break;
                }

                if (record.lines == lines || record.lines.equals(lines)) {
                    found = record.stack;
                    break;
                }
            }
        }

        if (found == null) {
            return false;
        }

        try {
            TooltipHandler.drawHoveringText(found, HeiCompat.extraLinesForItem(found, lines));
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * Some mods (AE2 terminals) build the tooltip lines themselves and call {@code drawHoveringText(List, ...)}, so the
     * event carries no stack. When the first line is the name of the item in the hovered slot, the tooltip is drawn as
     * that item, and the lines the mod added are kept.
     */
    protected static boolean drawHoveredSlotTooltip(ItemStack stack, List<String> lines) {

        if ((stack != null && !stack.isEmpty()) || lines == null || lines.isEmpty()) {
            return false;
        }

        final Minecraft mc = Minecraft.getMinecraft();

        if (!(mc.currentScreen instanceof GuiContainer)) {
            return false;
        }

        try {
            final Slot slot = ((GuiContainer) mc.currentScreen).getSlotUnderMouse();
            final ItemStack hovered = slot != null ? slot.getStack() : ItemStack.EMPTY;

            if (hovered.isEmpty()) {
                return false;
            }

            // advanced tooltips (F3+H) append " (#0326)" to the name line
            final String first = TextFormatting.getTextWithoutFormattingCodes(lines.get(0));
            final String name = TextFormatting.getTextWithoutFormattingCodes(hovered.getDisplayName());

            if (first == null || name == null || name.isEmpty() || !first.startsWith(name)) {
                return false;
            }

            TooltipHandler.drawHoveringText(hovered, HeiCompat.extraLinesForItem(hovered, lines));
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static final String MB = "\\s*mB\\s*\\]?\\)?\\s*$";
    private static final String NUMBER = "([0-9][0-9,.\\s]*?)";
    // "1,000 / 10,000 mB" or "1000 mB" on a line of its own
    private static final Pattern AMOUNT_LINE = Pattern.compile("^\\s*" + NUMBER + "(?:/\\s*([0-9][0-9,.\\s]*?))?" + MB);
    // "Water: 10000 mB", "Water [16000 / 16000 mB]" - the name and the amount on the first line
    private static final Pattern NAME_AMOUNT_LINE = Pattern
        .compile("^\\s*(.+?)\\s*[:\\[(]\\s*" + NUMBER + "(?:/\\s*([0-9][0-9,.\\s]*?))?" + MB);

    /**
     * Tank tooltips that arrive as plain lines: the fluid name and the amount in mB, either on one line (Mekanism,
     * NuclearCraft) or on the next one (CoFH, Thermal). The fluid is found by its localized name so that the tooltip
     * gets the colours and the layout of a fluid. The capacity, when the mod shows it, is kept as an extra line.
     */
    protected static boolean drawFluidByLines(ItemStack stack, List<String> lines) {

        if ((stack != null && !stack.isEmpty()) || lines == null || lines.isEmpty()) {
            return false;
        }

        try {
            final String first = TextFormatting.getTextWithoutFormattingCodes(lines.get(0));

            if (first == null || first.isEmpty()) {
                return false;
            }

            String name = null;
            Matcher amount = null;
            int extrasFrom = 1;
            final Matcher inline = NAME_AMOUNT_LINE.matcher(first.replace('\u00A0', ' '));

            if (inline.matches()) {
                name = inline.group(1)
                    .trim();
                amount = inline;
            } else if (lines.size() >= 2) {
                final Matcher next = AMOUNT_LINE.matcher(
                    TextFormatting.getTextWithoutFormattingCodes(lines.get(1))
                        .replace('\u00A0', ' '));

                if (next.matches()) {
                    name = first.trim();
                    amount = next;
                    extrasFrom = 2;
                }
            }

            if (name == null || name.isEmpty()) {
                return false;
            }

            final int mb = Integer.parseInt(
                amount.group(amount == inline ? 2 : 1)
                    .replaceAll("[^0-9]", ""));
            final String capacity = amount.group(amount == inline ? 3 : 2);
            final List<String> extras = new ArrayList<>();

            if (capacity != null && !capacity.trim()
                .isEmpty()) {
                extras.add(
                    TextFormatting.GRAY + String.format("%,d / %,d mB", mb, Long.parseLong(capacity.replaceAll("[^0-9]", ""))));
            }

            extras.addAll(lines.subList(Math.min(extrasFrom, lines.size()), lines.size()));

            for (Fluid fluid : FluidRegistry.getRegisteredFluids()
                .values()) {
                final FluidStack probe = new FluidStack(fluid, 1);

                if (name.equals(TextFormatting.getTextWithoutFormattingCodes(fluid.getLocalizedName(probe)))) {
                    TooltipHandler.drawHoveringText(new FluidStack(fluid, mb), extras);
                    return true;
                }
            }

            // Mekanism gases and slurries are not fluids
            final Object gas = GasCompat.findByLocalizedName(name);

            if (gas != null) {
                TooltipHandler.drawHoveringText(
                    new TooltipRequest(
                        null,
                        TooltipTarget.ofGas(gas, GasCompat.nameOf(gas), mb),
                        new TooltipLines(extras),
                        null));
                return true;
            }
        } catch (RuntimeException | LinkageError e) {
            // draw as plain lines
        }

        return false;
    }

    /**
     * Creative "search" tab shows the creative tab the item belongs to.
     */
    protected static List<String> getContextLines(ItemStack stack) {
        final Minecraft mc = Minecraft.getMinecraft();

        if (!(mc.currentScreen instanceof GuiContainerCreative)) {
            return Collections.emptyList();
        }

        final int tabIndex = ((GuiContainerCreative) mc.currentScreen).getSelectedTabIndex();

        if (tabIndex < 0 || tabIndex >= CreativeTabs.CREATIVE_TAB_ARRAY.length
            || CreativeTabs.CREATIVE_TAB_ARRAY[tabIndex] != CreativeTabs.SEARCH) {
            return Collections.emptyList();
        }

        final List<String> textLines = new ArrayList<>();
        CreativeTabs creativetabs = stack.getItem()
            .getCreativeTab();

        if (creativetabs == null && stack.getItem() == Items.ENCHANTED_BOOK) {
            final Map<Enchantment, Integer> map = EnchantmentHelper.getEnchantments(stack);

            if (map.size() == 1) {
                final Enchantment enchantment = map.keySet()
                    .iterator()
                    .next();

                for (CreativeTabs tab : CreativeTabs.CREATIVE_TAB_ARRAY) {
                    if (tab.hasRelevantEnchantmentType(enchantment.type)) {
                        creativetabs = tab;
                        break;
                    }
                }
            }
        }

        if (creativetabs != null) {
            textLines
                .add("" + TextFormatting.BOLD + TextFormatting.BLUE + I18n.format("itemGroup." + creativetabs.getTabLabel()));
        }

        return textLines;
    }

}
