package me.rexsystems.rexShop.price;

/**
 * How one item's price reacts to trading.
 *
 * @param enabled          false keeps the price fixed at its base
 * @param percentPerItem   how much one bought item raises the price, in percent (one sold item lowers it the same)
 * @param minMultiplier    the lowest the price can fall, as a share of the base price
 * @param maxMultiplier    the highest the price can climb, as a share of the base price
 * @param halfLifeMillis   time for half of the change to wear off. 0 means it never recovers
 */
public record PriceRules(boolean enabled, double percentPerItem, double minMultiplier, double maxMultiplier,
                         long halfLifeMillis) {

    public static final PriceRules FIXED = new PriceRules(false, 0, 1, 1, 0);

    public PriceRules {
        if (Double.isNaN(percentPerItem) || percentPerItem < 0) {
            percentPerItem = 0;
        }
        if (Double.isNaN(minMultiplier) || minMultiplier <= 0) {
            minMultiplier = 0.01;
        }
        if (Double.isNaN(maxMultiplier) || maxMultiplier < minMultiplier) {
            maxMultiplier = Math.max(minMultiplier, 1);
        }
        if (minMultiplier > 1) {
            minMultiplier = 1;
        }
        if (maxMultiplier < 1) {
            maxMultiplier = 1;
        }
        if (halfLifeMillis < 0) {
            halfLifeMillis = 0;
        }
    }

    public boolean dynamic() {
        return enabled && percentPerItem > 0;
    }
}
