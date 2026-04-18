package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Road;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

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

    /** Builds a single-element list containing one [src, dst] String pair. */
    private List<String[]> pairList(String src, String dst) {
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{src, dst});
        return list;
    }

//remove from building from the grid
    @Test
    void testRemoveBuildingFromGridClearsPosition() {
        world.placeBuilding(5, 5, "X");
        assertNotNull(world.getBuildingPosition("X"));

        world.removeBuildingFromGrid("X");

        assertNull(world.getBuildingPosition("X"));
        // Cell is now free, so placing a building there should succeed
        world.placeBuilding(5, 5, "Y");
        assertNotNull(world.getBuildingPosition("Y"));
    }

    @Test
    void testRemoveBuildingFromGridUnknownNameNoOp() {
        assertDoesNotThrow(() -> world.removeBuildingFromGrid("nonexistent"));
    }

//clean used roads
    @Test
    void testCleanupRemovesRoadNotNeededByAnyConnection() {
        // A──(0,1)──(0,2)──B   and   A──(0,1)──(0,2)──(0,3)──(0,4)──C
        // After removing connection A→C, only (0,1)and (0,2) should remain.
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 3, "B");
        world.placeBuilding(0, 6, "C");
        world.addConnection(0, 0, 0, 3); // A→B, creates (0,1),(0,2)
        world.addConnection(0, 0, 0, 6); // A→C, reuses (0,1),(0,2), adds (0,3),(0,4),(0,5)

        // Remaining: only A→B
        Map<String, Integer> latencies =
                world.cleanupUnusedRoads(pairList("A", "B"));

        Collection<Road> roads = world.getRoads();
        assertEquals(2, roads.size());
        assertTrue(roads.stream().anyMatch(r -> r.getX() == 0 && r.getY() == 1));
        assertTrue(roads.stream().anyMatch(r -> r.getX() == 0 && r.getY() == 2));
        assertEquals(2, latencies.get("A->B"));
    }

    @Test
    void testCleanupKeepsAllRoadsWhenAllConnectionsRemain() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 3, "B");
        world.addConnection(0, 0, 0, 3);

        int roadsBefore = world.getRoads().size();
        world.cleanupUnusedRoads(pairList("A", "B"));

        assertEquals(roadsBefore, world.getRoads().size());
    }

    @Test
    void testCleanupRemovesAllRoadsWhenNoConnectionsRemain() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 3, "B");
        world.addConnection(0, 0, 0, 3);

        world.cleanupUnusedRoads(List.of());

        assertTrue(world.getRoads().isEmpty());
    }

    @Test
    void testCleanupReturnsCorrectLatencyForRemainingConnection() {
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(0, 5, "B");
        world.addConnection(0, 0, 0, 5); // latency = 4

        Map<String, Integer> result =
                world.cleanupUnusedRoads(pairList("A", "B"));

        assertEquals(4, result.get("A->B"));
    }

//for coverage
    @Test
    void testCleanupWithUnknownBuildingNameSkipsPair() {
        // Line 262: sp == null → continue (building not in grid)
        world.placeBuilding(0, 0, "A");
        // "Ghost" was never placed in the world
        Map<String, Integer> latencies = world.cleanupUnusedRoads(pairList("A", "Ghost"));
        assertFalse(latencies.containsKey("A->Ghost"));
    }

    @Test
    void testCleanupNonAdjacentBuildingsWithNoRoadsReturnsNoLatency() {
        // Lines 265 (path==null), 307 (while loop entered), 344 (return null)
        world.placeBuilding(0, 0, "A");
        world.placeBuilding(5, 5, "B");
        // No addConnection → no road tiles between A and B
        Map<String, Integer> latencies = world.cleanupUnusedRoads(pairList("A", "B"));
        assertFalse(latencies.containsKey("A->B"));
        assertTrue(world.getRoads().isEmpty());
    }

    @Test
    void testCleanupSamePositionPairReturnsZeroLatency() {
        // Lines 294-297: startKey.equals(endKey) early return in findPathOnExistingRoads
        world.placeBuilding(2, 3, "A");
        world.placeBuilding(2, 3, "B"); // same cell
        Map<String, Integer> latencies = world.cleanupUnusedRoads(pairList("A", "B"));
        assertEquals(0, latencies.get("A->B"));
    }
}
