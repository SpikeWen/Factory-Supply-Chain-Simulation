package edu.duke.ece651.factorysim.simulation;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Order}.
 */
class OrderTest {

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Map<String, Integer> noIngredients() {
        return new HashMap<>();
    }

    private static Map<String, Integer> ingredients(String k1, int v1) {
        Map<String, Integer> m = new HashMap<>();
        m.put(k1, v1);
        return m;
    }

    private static Map<String, Integer> ingredients(String k1, int v1, String k2, int v2) {
        Map<String, Integer> m = new HashMap<>();
        m.put(k1, v1);
        m.put(k2, v2);
        return m;
    }

    // ------------------------------------------------------------------
    // Constructor / basic getters
    // ------------------------------------------------------------------

    @Test
    void testBasicGetters() {
        Order o = new Order(7, "door", null, noIngredients(), 10);
        assertEquals(7, o.getOrderNum());
        assertEquals("door", o.getItemName());
        assertNull(o.getRequester());
        assertTrue(o.isUserRequested());
        assertEquals(10, o.getLatency());
        assertEquals(10, o.getRemainingLatency());
        assertFalse(o.isWorking());
    }

    @Test
    void testIngredientsAreCopied() {
        Map<String, Integer> orig = ingredients("wood", 2);
        Order o = new Order(0, "table", null, orig, 5);
        orig.put("extra", 99);
        assertFalse(o.getIngredients().containsKey("extra"),
                "Order should store its own copy of ingredients");
    }

    @Test
    void testIngredientsAreImmutable() {
        Order o = new Order(0, "x", null, ingredients("a", 1), 1);
        assertThrows(UnsupportedOperationException.class,
                () -> o.getIngredients().put("b", 2));
    }

    // ------------------------------------------------------------------
    // isUserRequested
    // ------------------------------------------------------------------

    @Test
    void testIsUserRequested_true() {
        Order o = new Order(0, "iron", null, noIngredients(), 1);
        assertTrue(o.isUserRequested());
    }

    // ------------------------------------------------------------------
    // isReady
    // ------------------------------------------------------------------

    @Test
    void testIsReadyNoIngredients() {
        Order o = new Order(0, "iron", null, noIngredients(), 1);
        assertTrue(o.isReady(new HashMap<>()), "No-ingredient order should always be ready");
    }

    @Test
    void testIsReadyAllPresent() {
        Order o = new Order(1, "door", null, ingredients("wood", 1, "metal", 2), 10);
        Map<String, Integer> storage = new HashMap<>();
        storage.put("wood", 1);
        storage.put("metal", 3);
        assertTrue(o.isReady(storage));
    }

    @Test
    void testIsReadyPartiallyPresent() {
        Order o = new Order(1, "door", null, ingredients("wood", 1, "metal", 2), 10);
        Map<String, Integer> storage = new HashMap<>();
        storage.put("wood", 1);
        storage.put("metal", 1); // only 1 of 2 required
        assertFalse(o.isReady(storage));
    }

    @Test
    void testIsReadyNonePresent() {
        Order o = new Order(1, "door", null, ingredients("wood", 1), 10);
        assertFalse(o.isReady(new HashMap<>()));
    }

    // ------------------------------------------------------------------
    // getMissingIngredients
    // ------------------------------------------------------------------

    @Test
    void testGetMissingIngredientsNoneMissing() {
        Order o = new Order(0, "x", null, ingredients("a", 2, "b", 3), 1);
        Map<String, Integer> storage = new HashMap<>();
        storage.put("a", 5);
        storage.put("b", 3);
        assertTrue(o.getMissingIngredients(storage).isEmpty());
    }

    @Test
    void testGetMissingIngredientsSomeMissing() {
        Order o = new Order(0, "x", null, ingredients("a", 2, "b", 3), 1);
        Map<String, Integer> storage = new HashMap<>();
        storage.put("a", 1); // 1 short
        // "b" absent
        Map<String, Integer> missing = o.getMissingIngredients(storage);
        assertEquals(1, (int) missing.get("a"));
        assertEquals(3, (int) missing.get("b"));
    }

    @Test
    void testGetMissingIngredientsNoIngredients() {
        Order o = new Order(0, "iron", null, noIngredients(), 1);
        assertTrue(o.getMissingIngredients(new HashMap<>()).isEmpty());
    }

    // ------------------------------------------------------------------
    // tick / startWorking
    // ------------------------------------------------------------------

    @Test
    void testTickBeforeStartDoesNothing() {
        Order o = new Order(0, "x", null, noIngredients(), 3);
        assertFalse(o.tick(), "tick before startWorking should return false");
        assertEquals(3, o.getRemainingLatency(), "latency should not change");
    }

    @Test
    void testTickCountdown() {
        Order o = new Order(0, "x", null, noIngredients(), 3);
        o.startWorking();
        assertTrue(o.isWorking());
        assertFalse(o.tick()); // remaining = 2
        assertFalse(o.tick()); // remaining = 1
        assertTrue(o.tick());  // remaining = 0, done
        assertEquals(0, o.getRemainingLatency());
    }

    @Test
    void testTickLatencyOne() {
        Order o = new Order(0, "iron", null, noIngredients(), 1);
        o.startWorking();
        assertTrue(o.tick(), "Latency-1 order should complete on first tick");
    }
}
