package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.BuildingDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyBuildingPlacerTest {
    private final LegacyBuildingPlacer placer = new LegacyBuildingPlacer();

    static class EmptyCandidatePlacer extends LegacyBuildingPlacer {
        @Override
        List<int[]> generateCandidateLocations(List<BuildingDefinition> placedBuildings) {
            return List.of();
        }
    }

    @Test
    void test_applyRejectsNullInputs() {
        IllegalArgumentException nullBuildings = assertThrows(
                IllegalArgumentException.class,
                () -> placer.apply(null));
        assertEquals("Missing required field: buildings", nullBuildings.getMessage());

        List<BuildingDefinition> buildingsWithNull = new ArrayList<>();
        buildingsWithNull.add(null);
        IllegalArgumentException nullBuilding = assertThrows(
                IllegalArgumentException.class,
                () -> placer.apply(buildingsWithNull));
        assertEquals("Missing required field: building", nullBuilding.getMessage());
    }

    @Test
    void test_applyAllOmittedStartsAtOrigin() {
        List<BuildingDefinition> placed = placer.apply(List.of(
                mine("W", null, null),
                mine("M", null, null)));

        assertEquals(0, placed.get(0).getX());
        assertEquals(0, placed.get(0).getY());
        assertTrue(placed.get(1).hasLocation());
        assertTrue(Math.abs(placed.get(1).getX() - placed.get(0).getX()) >= 5);
        assertTrue(Math.abs(placed.get(1).getY() - placed.get(0).getY()) >= 5);
        assertTrue(Math.abs(placed.get(1).getX() - placed.get(0).getX()) <= 10);
        assertTrue(Math.abs(placed.get(1).getY() - placed.get(0).getY()) <= 10);
    }

    @Test
    void test_applyRespectsExplicitCoordinates() {
        List<BuildingDefinition> placed = placer.apply(List.of(
                mine("W", 10, 10),
                mine("M", null, null)));

        assertEquals(10, placed.get(0).getX());
        assertEquals(10, placed.get(0).getY());
        assertTrue(placed.get(1).hasLocation());
        assertTrue(Math.abs(placed.get(1).getX() - 10) >= 5);
        assertTrue(Math.abs(placed.get(1).getY() - 10) >= 5);
        assertTrue(Math.abs(placed.get(1).getX() - 10) <= 10);
        assertTrue(Math.abs(placed.get(1).getY() - 10) <= 10);
    }

    @Test
    void test_findLegacyLocationFallsBackToTopRight() {
        EmptyCandidatePlacer emptyCandidatePlacer = new EmptyCandidatePlacer();
        List<BuildingDefinition> placedBuildings = List.of(
                mine("A", 4, 3),
                mine("B", 10, 8));

        int[] location = emptyCandidatePlacer.findLegacyLocation(placedBuildings);

        assertEquals(20, location[0]);
        assertEquals(18, location[1]);
    }

    private BuildingDefinition mine(String name, Integer x, Integer y) {
        return new BuildingDefinition(name, null, name.toLowerCase(), null, null, null, x, y, List.of());
    }
}
