package me.rexsystems.rexShop.price;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Price math, kept free of Bukkit so it can be tested.
 *
 * <p>Every item has a "pressure": the net number of items players bought (positive) or sold (negative)
 * recently. The price multiplier is {@code 1 + pressure * percentPerItem / 100}, kept between the min and max
 * multiplier. Pressure fades toward 0 with a half-life, so prices drift back to their base over time.</p>
 *
 * <p>A batch is priced one item at a time. Buying item k of a batch uses the pressure after k earlier items,
 * selling item k uses the pressure after that item is sold. Buying a batch and selling it straight back
 * therefore walks over the same pressure values, so a player can't make money from the price moving,
 * as long as the sell price is not above the buy price.</p>
 */
public final class DynamicPricing {

    private static final int SCALE = 2;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private DynamicPricing() {
    }

    public static double multiplier(double pressure, PriceRules rules) {
        if (rules == null || !rules.dynamic()) {
            return 1.0;
        }
        double value = 1.0 + pressure * rules.percentPerItem() / 100.0;
        return Math.max(rules.minMultiplier(), Math.min(rules.maxMultiplier(), value));
    }

    /**
     * @return the pressure left after {@code elapsedMillis}, halving once per half-life.
     */
    public static double decay(double pressure, long elapsedMillis, long halfLifeMillis) {
        if (pressure == 0 || elapsedMillis <= 0 || halfLifeMillis <= 0) {
            return pressure;
        }
        double left = pressure * Math.pow(0.5, (double) elapsedMillis / (double) halfLifeMillis);
        return Math.abs(left) < 0.0001 ? 0.0 : left;
    }

    /**
     * Total cost of buying {@code units}, rounded up to cents.
     */
    public static BigDecimal buyTotal(BigDecimal base, double pressure, int units, PriceRules rules) {
        if (base == null || base.signum() <= 0 || units <= 0) {
            return zero();
        }
        if (rules == null || !rules.dynamic()) {
            return base.multiply(BigDecimal.valueOf(units)).setScale(SCALE, RoundingMode.UP);
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (int k = 0; k < units; k++) {
            sum = sum.add(unit(base, pressure + k, rules));
        }
        return sum.setScale(SCALE, RoundingMode.UP);
    }

    /**
     * Total paid for selling {@code units}, rounded down to cents.
     */
    public static BigDecimal sellTotal(BigDecimal base, double pressure, int units, PriceRules rules) {
        if (base == null || base.signum() <= 0 || units <= 0) {
            return zero();
        }
        if (rules == null || !rules.dynamic()) {
            return base.multiply(BigDecimal.valueOf(units)).setScale(SCALE, RoundingMode.DOWN);
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (int k = 0; k < units; k++) {
            sum = sum.add(unit(base, pressure - k - 1, rules));
        }
        return sum.setScale(SCALE, RoundingMode.DOWN);
    }

    /**
     * The most units, up to {@code limit}, whose total buy price fits in {@code balance}.
     */
    public static int affordable(BigDecimal base, double pressure, int limit, BigDecimal balance, PriceRules rules) {
        if (limit <= 0 || balance == null || balance.signum() < 0) {
            return 0;
        }
        if (base == null || base.signum() <= 0) {
            return limit;
        }
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        while (count < limit) {
            BigDecimal next = sum.add(rules == null || !rules.dynamic() ? base : unit(base, pressure + count, rules));
            if (next.setScale(SCALE, RoundingMode.UP).compareTo(balance) > 0) {
                break;
            }
            sum = next;
            count++;
        }
        return count;
    }

    /**
     * How far the price sits from its base, in whole percent. +12 means 12% above base.
     */
    public static int percentChange(double pressure, PriceRules rules) {
        return (int) Math.round((multiplier(pressure, rules) - 1.0) * 100.0);
    }

    /**
     * A sell price above the buy price would let players buy and sell back for profit, so it is capped.
     */
    public static BigDecimal safeSellPrice(BigDecimal buy, BigDecimal sell) {
        if (sell == null || sell.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        if (buy == null || buy.signum() <= 0) {
            return sell;
        }
        return sell.min(buy);
    }

    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return amount.multiply(percent).divide(HUNDRED, SCALE, RoundingMode.DOWN);
    }

    private static BigDecimal unit(BigDecimal base, double pressure, PriceRules rules) {
        return base.multiply(BigDecimal.valueOf(multiplier(pressure, rules)));
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE, RoundingMode.DOWN);
    }
}
