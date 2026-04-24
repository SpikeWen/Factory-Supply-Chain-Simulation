package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link ConnectionManager}. */
class ConnectionManagerTest {

    private World world;
    private ConnectionManager cm;
    private Mine mine;
    private Factory factory;

    @BeforeEach
    void setUp() {
        Recipe ironRecipe = new Recipe("iron", new HashMap<>(), 1);
        Map<String, Recipe> registry = new HashMap<>();
        registry.put("iron", ironRecipe);

        mine = new Mine("M", ironRecipe);
        mine.setLocation(0, 0);

        FactoryType ht = new FactoryType("HType", List.of());
        factory = new Factory("F", ht, List.of(), registry);
        factory.setLocation(0, 3);

        world = new World();
        world.placeBuilding(0, 0, "M");
        world.placeBuilding(0, 3, "F");

        cm = new ConnectionManager(world);
    }

    // -----------------------------------------------------------------------
    // placeRoads / getTransitLatency
    // -----------------------------------------------------------------------

    @Test
    void testPlaceRoadsCreatesLatencyEntry() {
        cm.placeRoads("M", "F");
        assertTrue(cm.getTransitLatency("M", "F") > 0);
    }

    @Test
    void testGetTransitLatencyReturnsZeroForUnknownPair() {
        assertEquals(0, cm.getTransitLatency("M", "F"));
    }

    @Test
    void testPlaceRoadsIsIdempotent() {
        cm.placeRoads("M", "F");
        int first = cm.getTransitLatency("M", "F");
        cm.placeRoads("M", "F");
        int second = cm.getTransitLatency("M", "F");
        assertEquals(first, second);
    }

    // -----------------------------------------------------------------------
    // hasConnection
    // -----------------------------------------------------------------------

    @Test
    void testHasConnectionFalseBeforePlacement() {
        assertFalse(cm.hasConnection("M", "F"));
    }

    @Test
    void testHasConnectionTrueAfterPlacement() {
        cm.placeRoads("M", "F");
        assertTrue(cm.hasConnection("M", "F"));
    }

    @Test
    void testHasConnectionDirectionSpecific() {
        cm.placeRoads("M", "F");
        assertFalse(cm.hasConnection("F", "M"));
    }

    // -----------------------------------------------------------------------
    // activateConnection
    // -----------------------------------------------------------------------

    @Test
    void testActivateConnectionAddsSourceToTarget() {
        cm.activateConnection(mine, factory);
        assertTrue(factory.getSources().contains(mine));
    }

    @Test
    void testActivateConnectionReturnsLatency() {
        int latency = cm.activateConnection(mine, factory);
        assertTrue(latency >= 0);
        assertEquals(latency, cm.getTransitLatency("M", "F"));
    }

    @Test
    void testActivateConnectionNotDuplicateSource() {
        cm.activateConnection(mine, factory);
        cm.activateConnection(mine, factory);
        long count = factory.getSources().stream()
                .filter(b -> b.getName().equals("M")).count();
        assertEquals(1, count);
    }

    // -----------------------------------------------------------------------
    // removeConnection
    // -----------------------------------------------------------------------

    @Test
    void testRemoveConnectionRemovesLatencyEntry() {
        cm.placeRoads("M", "F");
        cm.removeConnection("M", "F");
        assertFalse(cm.hasConnection("M", "F"));
    }

    @Test
    void testRemoveConnectionNoopWhenAbsent() {
        assertDoesNotThrow(() -> cm.removeConnection("M", "F"));
    }

    @Test
    void testRemoveConnectionCleansUpEmptyOuterMap() {
        cm.placeRoads("M", "F");
        cm.removeConnection("M", "F");
        // After removal, getRemainingConnections should be empty
        assertTrue(cm.getRemainingConnections().isEmpty());
    }

    // -----------------------------------------------------------------------
    // removeAllConnectionsFor
    // -----------------------------------------------------------------------

    @Test
    void testRemoveAllConnectionsForAsSource() {
        cm.placeRoads("M", "F");
        cm.removeAllConnectionsFor("M");
        assertFalse(cm.hasConnection("M", "F"));
    }

    @Test
    void testRemoveAllConnectionsForAsDestination() {
        cm.placeRoads("M", "F");
        cm.removeAllConnectionsFor("F");
        assertFalse(cm.hasConnection("M", "F"));
    }

    @Test
    void testRemoveAllConnectionsForNoopWhenAbsent() {
        assertDoesNotThrow(() -> cm.removeAllConnectionsFor("NoSuch"));
    }

    // -----------------------------------------------------------------------
    // getRemainingConnections
    // -----------------------------------------------------------------------

    @Test
    void testGetRemainingConnectionsEmptyInitially() {
        assertTrue(cm.getRemainingConnections().isEmpty());
    }

    @Test
    void testGetRemainingConnectionsContainsAddedPairs() {
        cm.placeRoads("M", "F");
        List<String[]> pairs = cm.getRemainingConnections();
        assertEquals(1, pairs.size());
        assertArrayEquals(new String[]{"M", "F"}, pairs.get(0));
    }

    // -----------------------------------------------------------------------
    // cleanupRoads
    // -----------------------------------------------------------------------

    @Test
    void testCleanupRoadsAfterRemoveDoesNotThrow() {
        cm.placeRoads("M", "F");
        cm.removeConnection("M", "F");
        assertDoesNotThrow(() -> cm.cleanupRoads());
    }

    @Test
    void testCleanupRoadsRetainsActiveConnection() {
        cm.placeRoads("M", "F");
        cm.cleanupRoads();
        // Connection should still be visible (latency > 0 means road was re-recorded)
        assertTrue(cm.hasConnection("M", "F"));
    }
}
