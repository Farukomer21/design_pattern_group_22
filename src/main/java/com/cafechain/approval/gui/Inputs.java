package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Money;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Parsing of form inputs. Errors surface as IllegalArgumentException / DateTimeParseException. */
final class Inputs {

    private Inputs() {
    }

    static int integer(String label, String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a whole number");
        }
    }

    static BigDecimal money(String label, String value) {
        try {
            return Money.parse(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(label + ": " + e.getMessage(), e);
        }
    }

    static BigDecimal optionalMoney(String label, String value) {
        return value == null || value.isBlank() ? null : money(label, value);
    }

    /** Accepts yyyy-mm-dd, "today" or "+N" (N days from today). */
    static LocalDate date(String value, LocalDate today) {
        String v = value.trim();
        if (v.isEmpty() || v.equalsIgnoreCase("today")) {
            return today;
        }
        if (v.startsWith("+")) {
            return today.plusDays(integer("Days", v.substring(1)));
        }
        return LocalDate.parse(v);
    }
}
