package com.cafechain.approval.config;

import com.cafechain.approval.domain.Level;

import java.math.BigDecimal;

/**
 * Every number of the business policy lives here, so changing a threshold never means touching
 * the workflow code.
 *
 * @param smallLevelLimit       amounts below this are SMALL
 * @param mediumLevelLimit      amounts below this (and not SMALL) are MEDIUM, the rest LARGE
 * @param hardAmountLimit       food, tableware and maintenance amounts above this are rejected
 * @param foodMaxQuantityPerItem       max quantity (kg / pieces) of one food item
 * @param tablewareMonthlyLimitPerCafe max tableware pieces one cafe can request per calendar month
 * @param maintenancePerEquipmentPerMonth max maintenance requests for the same equipment per month
 * @param campaignMaxDiscountPercent   campaigns above this discount are rejected automatically
 * @param campaignSmallDiscountLimit   discounts up to this are SMALL
 * @param campaignMediumDiscountLimit  discounts up to this are MEDIUM, above it LARGE
 * @param leaveSmallDayLimit    leaves up to this many days are SMALL
 * @param leaveMediumDayLimit   leaves up to this many days are MEDIUM, longer ones LARGE
 * @param salaryRejectRatio     offered salary above reference x this ratio is rejected
 * @param salaryRaiseRatio      offered salary above reference x this ratio raises the level
 * @param specialRequestMonthlyQuota special requests a cafe manager may open per calendar month
 */
public record PolicyConfig(
        BigDecimal smallLevelLimit,
        BigDecimal mediumLevelLimit,
        BigDecimal hardAmountLimit,
        int foodMaxQuantityPerItem,
        int tablewareMonthlyLimitPerCafe,
        int maintenancePerEquipmentPerMonth,
        int campaignMaxDiscountPercent,
        int campaignSmallDiscountLimit,
        int campaignMediumDiscountLimit,
        int leaveSmallDayLimit,
        int leaveMediumDayLimit,
        double salaryRejectRatio,
        double salaryRaiseRatio,
        int specialRequestMonthlyQuota) {

    /** The policy agreed for the project. */
    public static PolicyConfig defaults() {
        return new PolicyConfig(
                new BigDecimal("5000"),
                new BigDecimal("25000"),
                new BigDecimal("100000"),
                50,
                200,
                1,
                40,
                10,
                25,
                2,
                7,
                3.0,
                1.5,
                3);
    }

    public Level levelForAmount(BigDecimal amount) {
        if (amount.compareTo(smallLevelLimit) < 0) {
            return Level.SMALL;
        }
        if (amount.compareTo(mediumLevelLimit) < 0) {
            return Level.MEDIUM;
        }
        return Level.LARGE;
    }

    public Level levelForLeaveDays(long days) {
        if (days <= leaveSmallDayLimit) {
            return Level.SMALL;
        }
        if (days <= leaveMediumDayLimit) {
            return Level.MEDIUM;
        }
        return Level.LARGE;
    }

    public Level levelForDiscount(int discountPercent) {
        if (discountPercent <= campaignSmallDiscountLimit) {
            return Level.SMALL;
        }
        if (discountPercent <= campaignMediumDiscountLimit) {
            return Level.MEDIUM;
        }
        return Level.LARGE;
    }
}
