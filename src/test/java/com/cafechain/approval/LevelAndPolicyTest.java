package com.cafechain.approval;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelAndPolicyTest {

    private final PolicyConfig config = PolicyConfig.defaults();

    @Test
    void levelGoesUpOneStepAndStopsAtLarge() {
        assertEquals(Level.MEDIUM, Level.SMALL.next());
        assertEquals(Level.LARGE, Level.MEDIUM.next());
        assertEquals(Level.LARGE, Level.LARGE.next());
        assertTrue(Level.LARGE.isMax());
    }

    @Test
    void amountThresholdsDecideTheLevel() {
        assertEquals(Level.SMALL, config.levelForAmount(new BigDecimal("4999.99")));
        assertEquals(Level.MEDIUM, config.levelForAmount(new BigDecimal("5000")));
        assertEquals(Level.MEDIUM, config.levelForAmount(new BigDecimal("24999")));
        assertEquals(Level.LARGE, config.levelForAmount(new BigDecimal("25000")));
    }

    @Test
    void leaveDaysAndDiscountDecideTheLevel() {
        assertEquals(Level.SMALL, config.levelForLeaveDays(2));
        assertEquals(Level.MEDIUM, config.levelForLeaveDays(7));
        assertEquals(Level.LARGE, config.levelForLeaveDays(8));
        assertEquals(Level.SMALL, config.levelForDiscount(10));
        assertEquals(Level.MEDIUM, config.levelForDiscount(25));
        assertEquals(Level.LARGE, config.levelForDiscount(26));
    }
}
