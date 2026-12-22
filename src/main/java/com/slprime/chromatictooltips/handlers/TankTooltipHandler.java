package com.slprime.chromatictooltips.handlers;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.slprime.chromatictooltips.TooltipHandler;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipRequest;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;

/** Recognizes fluid and gas tooltips from tank GUIs. */
public final class TankTooltipHandler {

    private TankTooltipHandler() {}

    private static final String NUMBER = "[0-9][0-9,.\\s]*?";
    private static final String AMOUNT = "(?<amount>" + NUMBER + ")(?:/\\s*(?<capacity>" + NUMBER
        + "))?\\s*mB\\s*\\]?\\)?\\s*$";
    private static final Pattern AMOUNT_LINE = Pattern.compile("^\\s*" + AMOUNT);
    private static final Pattern NAME_AMOUNT_LINE = Pattern.compile("^\\s*(?<name>.+?)\\s*[:\\[(]\\s*" + AMOUNT);
    private static final Pattern SEPARATORS = Pattern.compile("[^0-9]");

    static final class Tank {
        final String name;
        final int amount;
        final Long capacity;
        final int extrasFrom;

        Tank(String name, Matcher match, int extrasFrom) {
            this.name = name;
            this.amount = Integer.parseInt(SEPARATORS.matcher(match.group("amount")).replaceAll(""));
            final String capacity = match.group("capacity");
            this.capacity = capacity == null ? null : Long.valueOf(SEPARATORS.matcher(capacity).replaceAll(""));
            this.extrasFrom = extrasFrom;
        }
    }

    private static String plain(String line) {
        final String text = TextFormatting.getTextWithoutFormattingCodes(line);
        return text == null ? "" : text.replace('\u00A0', ' ').trim();
    }

    static Tank parse(List<String> lines) {
        if (lines == null || lines.isEmpty()) return null;
        final String first = plain(lines.get(0));
        if (first.isEmpty()) return null;

        try {
            final Matcher inline = NAME_AMOUNT_LINE.matcher(first);
            if (inline.matches()) return new Tank(inline.group("name").trim(), inline, 1);
            if (lines.size() < 2) return null;
            final Matcher next = AMOUNT_LINE.matcher(plain(lines.get(1)));
            return next.matches() ? new Tank(first, next, 2) : null;
        } catch (NumberFormatException ignored) {
            // Amount is outside the range supported by FluidStack.
            return null;
        }
    }

    /**
     * Tank tooltips that arrive as plain lines: the fluid name and the amount in mB, either on one line (Mekanism,
     * NuclearCraft) or on the next one (CoFH, Thermal). The fluid is found by its localized name so that the tooltip
     * gets the colours and the layout of a fluid. The capacity, when the mod shows it, is kept as an extra line.
     */
    public static boolean draw(ItemStack stack, List<String> lines) {

        if (stack != null && !stack.isEmpty()) return false;
        final Tank tank = parse(lines);
        if (tank == null) return false;

        try {
            final List<String> extras = new ArrayList<>();
            if (tank.capacity != null) {
                extras.add(TextFormatting.GRAY + String.format("%,d / %,d mB", tank.amount, tank.capacity));
            }
            extras.addAll(lines.subList(tank.extrasFrom, lines.size()));

            for (Fluid fluid : FluidRegistry.getRegisteredFluids()
                .values()) {
                final FluidStack probe = new FluidStack(fluid, 1);

                if (tank.name.equals(plain(fluid.getLocalizedName(probe)))) {
                    TooltipHandler.drawHoveringText(new FluidStack(fluid, tank.amount), extras);
                    return true;
                }
            }

            // Mekanism gases and slurries are not fluids
            final Object gas = GasCompat.findByLocalizedName(tank.name);

            if (gas != null) {
                TooltipHandler.drawHoveringText(
                    new TooltipRequest(
                        null,
                        TooltipTarget.ofGas(gas, GasCompat.nameOf(gas), tank.amount),
                        new TooltipLines(extras),
                        null));
                return true;
            }
        } catch (RuntimeException | LinkageError e) {
            // draw as plain lines
        }

        return false;
    }
}
