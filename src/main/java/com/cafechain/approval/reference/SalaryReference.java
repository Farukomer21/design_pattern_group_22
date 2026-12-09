package com.cafechain.approval.reference;

import java.math.BigDecimal;

/**
 * Query to the company's salary table (kept by HR, outside this system).
 * The workflow only needs this one lookup.
 */
public interface SalaryReference {

    /** Average monthly salary for the position and years of experience. */
    BigDecimal getSalary(String position, int yearsOfExperience);
}
