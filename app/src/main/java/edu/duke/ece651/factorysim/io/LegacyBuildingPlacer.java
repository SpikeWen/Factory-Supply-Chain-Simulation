package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.BuildingDefinition;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies legacy phase-2 building placement rules.
 */
public class LegacyBuildingPlacer {

    /**
     * Assigns coordinates to buildings that omit them.
     *
     * @param buildings parsed building definitions
     * @return definitions with locations filled in
     */
    public List<BuildingDefinition> apply(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        List<BuildingDefinition> placedBuildings = new ArrayList<>();
        List<BuildingDefinition> anchors = new ArrayList<>();

        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            if (building.hasLocation()) {
                anchors.add(building);
            }
        }

        for (BuildingDefinition building : buildings) {
            if (building.hasLocation()) {
                placedBuildings.add(building);
                continue;
            }

            int[] location = findLegacyLocation(anchors);
            BuildingDefinition placed = withLocation(building, location[0], location[1]);
            placedBuildings.add(placed);
            anchors.add(placed);
        }
        return placedBuildings;
    }

    /**
     * Finds one valid location for a legacy building.
     *
     * @param placedBuildings current buildings that already have locations
     * @return chosen x/y coordinates
     */
    int[] findLegacyLocation(List<BuildingDefinition> placedBuildings) {
        if (placedBuildings.isEmpty()) {
            return new int[] { 0, 0 };
        }

        for (int[] candidate : generateCandidateLocations(placedBuildings)) {
            if (isValidLegacyLocation(candidate[0], candidate[1], placedBuildings)) {
                return candidate;
            }
        }

        BuildingDefinition anchor = findTopRightBuilding(placedBuildings);
        return new int[] { anchor.getX() + 10, anchor.getY() + 10 };
    }

    /**
     * Generates candidate locations around already placed buildings.
     *
     * @param placedBuildings current buildings that already have locations
     * @return candidate coordinate pairs
     */
    List<int[]> generateCandidateLocations(List<BuildingDefinition> placedBuildings) {
        Set<String> seen = new LinkedHashSet<>();
        List<int[]> candidates = new ArrayList<>();

        for (BuildingDefinition anchor : placedBuildings) {
            for (int dx = 5; dx <= 10; dx++) {
                for (int dy = 5; dy <= 10; dy++) {
                    addCandidate(candidates, seen, anchor.getX() + dx, anchor.getY() + dy);
                    addCandidate(candidates, seen, anchor.getX() + dx, anchor.getY() - dy);
                    addCandidate(candidates, seen, anchor.getX() - dx, anchor.getY() + dy);
                    addCandidate(candidates, seen, anchor.getX() - dx, anchor.getY() - dy);
                }
            }
        }

        return candidates;
    }

    private void addCandidate(List<int[]> candidates, Set<String> seen, int x, int y) {
        String key = x + "," + y;
        if (seen.add(key)) {
            candidates.add(new int[] { x, y });
        }
    }

    private boolean isValidLegacyLocation(int x, int y, List<BuildingDefinition> placedBuildings) {
        boolean nearOneBuilding = false;
        for (BuildingDefinition placed : placedBuildings) {
            int dx = Math.abs(x - placed.getX());
            int dy = Math.abs(y - placed.getY());

            if (dx < 5 || dy < 5) {
                return false;
            }
            if (dx <= 10 && dy <= 10) {
                nearOneBuilding = true;
            }
        }
        return nearOneBuilding;
    }

    private BuildingDefinition findTopRightBuilding(List<BuildingDefinition> placedBuildings) {
        BuildingDefinition best = placedBuildings.get(0);
        for (BuildingDefinition building : placedBuildings) {
            if (building.getX() > best.getX()
                    || (building.getX().equals(best.getX()) && building.getY() > best.getY())) {
                best = building;
            }
        }
        return best;
    }

    private BuildingDefinition withLocation(BuildingDefinition building, int x, int y) {
        return new BuildingDefinition(
                building.getName(),
                building.getTypeName(),
                building.getMineOutput(),
                building.getStores(),
                building.getCapacity(),
                building.getPriority(),
                x,
                y,
                building.getSources());
    }

    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
    }
}
