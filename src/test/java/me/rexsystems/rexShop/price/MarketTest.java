package me.rexsystems.rexShop.price;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketTest {

    private static final long HOUR = 60L * 60L * 1000L;

    @Test
    void recordsAndDecays() {
        Market market = new Market();
        market.record("diamond", 64, HOUR, 0);
        assertEquals(64.0, market.pressure("diamond", HOUR, 0), 1e-9);
        assertEquals(32.0, market.pressure("diamond", HOUR, HOUR), 1e-9);
        // A sale an hour later starts from the decayed value.
        market.record("diamond", -40, HOUR, HOUR);
        assertEquals(-8.0, market.pressure("diamond", HOUR, HOUR), 1e-9);
    }

    @Test
    void unknownItemsHaveNoPressure() {
        assertEquals(0.0, new Market().pressure("stone", HOUR, 123), 1e-9);
    }

    @Test
    void snapshotClearsDirtyFlag() {
        Market market = new Market();
        assertFalse(market.dirty());
        market.record("stone", 5, HOUR, 10);
        assertTrue(market.dirty());
        Map<String, double[]> snapshot = market.snapshot();
        assertEquals(5.0, snapshot.get("stone")[0], 1e-9);
        assertEquals(10.0, snapshot.get("stone")[1], 1e-9);
        assertFalse(market.dirty());
    }

    @Test
    void resetRemovesPressure() {
        Market market = new Market();
        market.restore("a", 3, 0);
        market.restore("b", -2, 0);
        assertTrue(market.reset("a"));
        assertFalse(market.reset("a"));
        assertEquals(1, market.resetAll());
        assertEquals(0.0, market.pressure("b", HOUR, 0), 1e-9);
    }
}
