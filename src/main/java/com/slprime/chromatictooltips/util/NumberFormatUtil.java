package com.slprime.chromatictooltips.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Small replacement for the number formatting helpers that were provided by GTNHLib.
 */
public final class NumberFormatUtil {

    private static final String[] SUFFIXES = { "", "k", "M", "G", "T", "P", "E" };

    public static final class CompactOptions {

        private long compactThreshold = 10_000L;

        public CompactOptions setCompactThreshold(long threshold) {
            this.compactThreshold = Math.max(1L, threshold);
            return this;
        }

        public long getCompactThreshold() {
            return this.compactThreshold;
        }
    }

    private static final CompactOptions DEFAULT_OPTIONS = new CompactOptions();

    private NumberFormatUtil() {}

    public static String formatNumber(long value) {
        return NumberFormat.getIntegerInstance()
            .format(value);
    }

    public static String formatNumber(double value) {
        final DecimalFormat format = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance());
        return format.format(value);
    }

    public static String formatNumberCompact(long value) {
        return formatNumberCompact(value, DEFAULT_OPTIONS);
    }

    public static String formatNumberCompact(long value, CompactOptions options) {
        if (Math.abs(value) < options.compactThreshold) {
            return NumberFormat.getIntegerInstance()
                .format(value);
        }

        return compact(value);
    }

    /** Fluid amounts are given in mB, the result carries the "L" unit. */
    public static String formatFluidCompact(long milliBuckets, CompactOptions options) {
        if (Math.abs(milliBuckets) < options.compactThreshold) {
            return NumberFormat.getIntegerInstance()
                .format(milliBuckets) + " L";
        }

        return compact(milliBuckets) + "L";
    }

    private static String compact(long value) {
        double scaled = Math.abs((double) value);
        int index = 0;

        while (scaled >= 1000d && index < SUFFIXES.length - 1) {
            scaled /= 1000d;
            index++;
        }

        final DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
        return (value < 0 ? "-" : "") + format.format(scaled) + SUFFIXES[index];
    }

}
