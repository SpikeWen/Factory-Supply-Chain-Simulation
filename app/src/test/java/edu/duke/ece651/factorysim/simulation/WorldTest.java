package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Road;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;

class WorldTest {

    private World world;

    @BeforeEach
    void setUp() {
        world = new World();
    }

    @Test
    void testGetBuildingPositionUnknownReturnsNull() {
        assertNull(world.getBuildingPosition("X"));
    }

    @Test
    void testGetBuildingPositionKnown() {
        world.placeBuilding(3, 7, "A");
        int[] pos = world.getBuildingPosition("A");
        assertNotNull(pos);
        assertEquals(3, pos[0]);
        assertEquals(7, pos[1]);
    }

    @Test
    void testAdjacentBuildingsHaveZeroLatency() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 1, "B");
        assertEquals(0, world.addConnection(0, 0, 0, 1));
    }

    @Test
    void testOneCellGapHasLatencyOne() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 2, "B");
        assertEquals(1, world.addConnection(0, 0, 0, 2));
    }

    @Test
    void testLongerPathHasCorrectLatency() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 4, "B");
        assertEquals(3, world.addConnection(0, 0, 0, 4));
    }

    @Test
    void testMultipleConnectionsDoNotThrow() {
        // A at (0,0), B at (0,2), C at (0,5) — collinear, no blocking
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 2, "B");
        world.placeBuilding(0, 5, "C");
        int latencyAB = world.addConnection(0, 0, 0, 2);
        int latencyAC = world.addConnection(0, 0, 0, 5);
        assertTrue(latencyAB >= 0);
        assertTrue(latencyAC >= latencyAB);
    }

    @Test
    void testSamePositionBuildingsHaveZeroLatency() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 0, "B");
        assertEquals(0, world.addConnection(0, 0, 0, 0));
    }

    @Test
    void testImpossiblePathThrowsException() {
        // Surround dst on all 4 sides so it is unreachable.
        world.placeBuilding(0, 0, "src");
        world.placeBuilding(4, 0, "dst");
        world.placeBuilding(3, 0, "wallW");
        world.placeBuilding(5, 0, "wallE");
        world.placeBuilding(4, 1, "wallN");
        world.placeBuilding(4, -1, "wallS");

        assertThrows(IllegalStateException.class,
                () -> world.addConnection(0, 0, 4, 0));
    }

    @Test
    void testGetRoadsReturnsPlacedRoadTiles() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 3, "B");

        int latency = world.addConnection(0, 0, 0, 3);
        Collection<Road> roads = world.getRoads();

        assertEquals(2, latency);
        assertEquals(2, roads.size());
        assertTrue(roads.stream().anyMatch(r -> r.getX() == 0 && r.getY() == 1));
        assertTrue(roads.stream().anyMatch(r -> r.getX() == 0 && r.getY() == 2));
    }
}
