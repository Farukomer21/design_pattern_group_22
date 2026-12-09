package com.cafechain.approval.domain;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formatting helper for Turkish lira amounts. */
public final class Money {

    private static final DecimalFormatSymbols SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);

    private Money() {
    }

    /** Reads Turkish or English lira notation, with at most two fractional digits. */
    public static BigDecimal parse(String value) {
        String text = value.trim();
        if (text.matches("[+-]?[0-9]+([.,][0-9]{1,2})?")) {
            return new BigDecimal(text.replace(',', '.'));
        }
        if (text.matches("[+-]?[0-9]{1,3}(,[0-9]{3})+(\\.[0-9]{1,2})?")) {
            return new BigDecimal(text.replace(",", ""));
        }
        if (text.matches("[+-]?[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            return new BigDecimal(text.replace(".", "").replace(',', '.'));
        }
        throw new IllegalArgumentException("Enter a TL amount such as 125.50 or 125,50");
    }

    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "-";
        }
        return new DecimalFormat("#,##0.##", SYMBOLS).format(amount) + " TL";
    }
}
