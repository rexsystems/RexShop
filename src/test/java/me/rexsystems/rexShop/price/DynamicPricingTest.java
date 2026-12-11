package me.rexsystems.rexShop.price;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DynamicPricingTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final PriceRules RULES = new PriceRules(true, 1.0, 0.5, 2.0, HOUR);

    @Test
    void multiplierFollowsPressureAndStaysInBounds() {
        assertEquals(1.0, DynamicPricing.multiplier(0, RULES), 1e-9);
        assertEquals(1.10, DynamicPricing.multiplier(10, RULES), 1e-9);
        assertEquals(0.90, DynamicPricing.multiplier(-10, RULES), 1e-9);
        assertEquals(2.0, DynamicPricing.multiplier(1_000, RULES), 1e-9);
        assertEquals(0.5, DynamicPricing.multiplier(-1_000, RULES), 1e-9);
    }

    @Test
    void fixedRulesNeverMove() {
        assertEquals(1.0, DynamicPricing.multiplier(500, PriceRules.FIXED), 1e-9);
        assertEquals(new BigDecimal("50.00"), DynamicPricing.buyTotal(new BigDecimal("5"), 500, 10, PriceRules.FIXED));
        assertEquals(new BigDecimal("25.00"), DynamicPricing.sellTotal(new BigDecimal("2.5"), -500, 10, PriceRules.FIXED));
    }

    @Test
    void pressureHalvesEveryHalfLife() {
        assertEquals(50.0, DynamicPricing.decay(100, HOUR, HOUR), 1e-9);
        assertEquals(25.0, DynamicPricing.decay(100, 2 * HOUR, HOUR), 1e-9);
        assertEquals(-50.0, DynamicPricing.decay(-100, HOUR, HOUR), 1e-9);
        assertEquals(100.0, DynamicPricing.decay(100, HOUR, 0), 1e-9);
        assertEquals(0.0, DynamicPricing.decay(1, 100 * HOUR, HOUR), 1e-9);
    }

    @Test
    void batchBuyIsPricedItemByItem() {
        // 1% per item from base 100: 100 + 101 + 102 = 303
        assertEquals(new BigDecimal("303.00"), DynamicPricing.buyTotal(new BigDecimal("100"), 0, 3, RULES));
        // Selling walks down: 99 + 98 + 97 = 294
        assertEquals(new BigDecimal("294.00"), DynamicPricing.sellTotal(new BigDecimal("100"), 0, 3, RULES));
    }

    @Test
    void buyingThenSellingBackNeverMakesMoney() {
        BigDecimal buyBase = new BigDecimal("10");
        BigDecimal sellBase = new BigDecimal("10");
        double pressure = -37.5;
        for (int units : new int[]{1, 7, 64, 500}) {
            BigDecimal cost = DynamicPricing.buyTotal(buyBase, pressure, units, RULES);
            BigDecimal back = DynamicPricing.sellTotal(sellBase, pressure + units, units, RULES);
            assertTrue(back.compareTo(cost) <= 0, "selling " + units + " back paid " + back + " for cost " + cost);
        }
    }

    @Test
    void roundingFavoursTheShop() {
        PriceRules small = new PriceRules(true, 0.333, 0.1, 10, 0);
        assertEquals(new BigDecimal("0.34"), DynamicPricing.buyTotal(new BigDecimal("0.333"), 0, 1, small));
        assertEquals(new BigDecimal("0.33"), DynamicPricing.sellTotal(new BigDecimal("0.333"), 1, 1, small));
    }

    @Test
    void affordableMatchesBuyTotal() {
        BigDecimal base = new BigDecimal("100");
        BigDecimal balance = new BigDecimal("303");
        assertEquals(3, DynamicPricing.affordable(base, 0, 64, balance, RULES));
        assertEquals(2, DynamicPricing.affordable(base, 0, 64, new BigDecimal("302.99"), RULES));
        assertEquals(2, DynamicPricing.affordable(base, 0, 2, balance, RULES));
        assertEquals(0, DynamicPricing.affordable(base, 0, 64, new BigDecimal("99"), RULES));
        assertEquals(30, DynamicPricing.affordable(new BigDecimal("10"), 0, 64, new BigDecimal("300"), PriceRules.FIXED));
    }

    @Test
    void sellPriceIsCappedAtBuyPrice() {
        assertEquals(new BigDecimal("5"), DynamicPricing.safeSellPrice(new BigDecimal("5"), new BigDecimal("8")));
        assertEquals(new BigDecimal("3"), DynamicPricing.safeSellPrice(new BigDecimal("5"), new BigDecimal("3")));
        assertEquals(new BigDecimal("8"), DynamicPricing.safeSellPrice(BigDecimal.ZERO, new BigDecimal("8")));
    }

    @Test
    void percentChangeIsRounded() {
        assertEquals(12, DynamicPricing.percentChange(12, RULES));
        assertEquals(-50, DynamicPricing.percentChange(-300, RULES));
        assertEquals(0, DynamicPricing.percentChange(0.2, RULES));
    }

    @Test
    void badRulesAreClamped() {
        PriceRules odd = new PriceRules(true, -5, 3, 0.2, -1);
        assertEquals(0, odd.percentPerItem(), 1e-9);
        assertEquals(1.0, odd.minMultiplier(), 1e-9);
        assertTrue(odd.maxMultiplier() >= 1.0);
        assertEquals(0, odd.halfLifeMillis());
    }
}
