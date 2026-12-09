package com.cafechain.approval.reference;

import com.cafechain.approval.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Stand-in for the HR salary table, with demo figures: a base salary per position,
 * +5% for each year of experience, counted up to 10 years
 * (so a barista with 10 years earns 30,000 x 1.5 = 45,000 TL).
 */
public final class DemoSalaryTable implements SalaryReference {

    private static final int MAX_COUNTED_YEARS = 10;
    private static final BigDecimal YEARLY_INCREASE = new BigDecimal("0.05");

    private final Map<String, BigDecimal> baseSalaries = new LinkedHashMap<>();

    public DemoSalaryTable() {
        baseSalaries.put("barista", new BigDecimal("30000"));
        baseSalaries.put("cashier", new BigDecimal("28000"));
        baseSalaries.put("cook", new BigDecimal("35000"));
        baseSalaries.put("shift supervisor", new BigDecimal("40000"));
    }

    @Override
    public BigDecimal getSalary(String position, int yearsOfExperience) {
        BigDecimal base = baseSalaries.get(normalize(position));
        if (base == null) {
            throw new ValidationException("Unknown position '" + position + "'. Known positions: " + positions());
        }
        int counted = Math.max(0, Math.min(yearsOfExperience, MAX_COUNTED_YEARS));
        BigDecimal factor = BigDecimal.ONE.add(YEARLY_INCREASE.multiply(BigDecimal.valueOf(counted)));
        return base.multiply(factor).setScale(0, RoundingMode.HALF_UP);
    }

    public Set<String> positions() {
        return baseSalaries.keySet();
    }

    private static String normalize(String position) {
        return position == null ? "" : position.trim().toLowerCase(Locale.ROOT);
    }
}
