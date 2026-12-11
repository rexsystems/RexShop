package me.rexsystems.rexShop.price;

import java.util.HashMap;
import java.util.Map;

/**
 * Pressure for every item, shared by all regions. Methods are synchronized because Folia runs
 * players on different threads. Decay is worked out when a value is read, so nothing has to tick.
 */
public final class Market {

    private final Map<String, Entry> entries = new HashMap<>();
    private boolean dirty;

    public synchronized double pressure(String itemId, long halfLifeMillis, long now) {
        Entry entry = entries.get(itemId);
        if (entry == null) {
            return 0.0;
        }
        return DynamicPricing.decay(entry.pressure, now - entry.updated, halfLifeMillis);
    }

    /**
     * Adds bought (positive) or sold (negative) units on top of the decayed pressure.
     */
    public synchronized void record(String itemId, double delta, long halfLifeMillis, long now) {
        double current = pressure(itemId, halfLifeMillis, now);
        double next = current + delta;
        if (Math.abs(next) < 0.0001) {
            entries.remove(itemId);
        } else {
            entries.put(itemId, new Entry(next, now));
        }
        dirty = true;
    }

    public synchronized void restore(String itemId, double pressure, long updated) {
        if (itemId == null || pressure == 0 || Double.isNaN(pressure) || Double.isInfinite(pressure)) {
            return;
        }
        entries.put(itemId, new Entry(pressure, updated));
    }

    public synchronized boolean reset(String itemId) {
        boolean removed = entries.remove(itemId) != null;
        dirty |= removed;
        return removed;
    }

    public synchronized int resetAll() {
        int count = entries.size();
        entries.clear();
        dirty |= count > 0;
        return count;
    }

    /**
     * @return a copy of the raw values for saving, and clears the dirty flag.
     */
    public synchronized Map<String, double[]> snapshot() {
        Map<String, double[]> copy = new HashMap<>();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            copy.put(e.getKey(), new double[]{e.getValue().pressure, e.getValue().updated});
        }
        dirty = false;
        return copy;
    }

    public synchronized boolean dirty() {
        return dirty;
    }

    private record Entry(double pressure, long updated) {
    }
}
