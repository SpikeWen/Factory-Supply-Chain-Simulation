package edu.duke.ece651.factorysim.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingDefinitionTest {
    @Test
    void test_getters() {
        List<String> sources = List.of("W", "Hi", "Ha");
        BuildingDefinition building = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, sources);

        assertEquals("S1", building.getName());
        assertEquals(null, building.getTypeName());
        assertEquals(null, building.getMineOutput());
        assertEquals("bolt", building.getStores());
        assertEquals(100, building.getCapacity());
        assertEquals(1.7, building.getPriority());
        assertEquals(4, building.getX());
        assertEquals(3, building.getY());
        assertEquals(sources, building.getSources());
    }

    @Test
    void test_isFactory() {
        BuildingDefinition factory = new BuildingDefinition(
                "D", "door", null, null, null, null, 10, 8, List.of("W"));
        BuildingDefinition mine = new BuildingDefinition(
                "W", null, "wood", null, null, null, null, null, List.of());

        assertTrue(factory.isFactory());
        assertFalse(mine.isFactory());
    }

    @Test
    void test_isMine() {
        BuildingDefinition factory = new BuildingDefinition(
                "D", "door", null, null, null, null, 10, 8, List.of("W"));
        BuildingDefinition mine = new BuildingDefinition(
                "W", null, "wood", null, null, null, null, null, List.of());

        assertFalse(factory.isMine());
        assertTrue(mine.isMine());
    }

    @Test
    void test_isStorage() {
        BuildingDefinition storage = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1"));
        BuildingDefinition factory = new BuildingDefinition(
                "D", "door", null, null, null, null, 10, 8, List.of("W"));

        assertTrue(storage.isStorage());
        assertFalse(factory.isStorage());
    }

    @Test
    void test_hasLocation() {
        BuildingDefinition withLocation = new BuildingDefinition(
                "D", "door", null, null, null, null, 10, 8, List.of("W"));
        BuildingDefinition withoutLocation = new BuildingDefinition(
                "W", null, "wood", null, null, null, null, null, List.of());

        assertTrue(withLocation.hasLocation());
        assertFalse(withoutLocation.hasLocation());
    }

    @Test
    void test_equals() {
        BuildingDefinition building = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition sameBuilding = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition differentName = new BuildingDefinition(
                "S2", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition differentStores = new BuildingDefinition(
                "S1", null, null, "screw", 100, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition differentCapacity = new BuildingDefinition(
                "S1", null, null, "bolt", 80, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition differentPriority = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 2.0, 4, 3, List.of("B1", "B2"));
        BuildingDefinition differentLocation = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 5, 3, List.of("B1", "B2"));
        BuildingDefinition differentSources = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1"));

        assertTrue(building.equals(building));
        assertFalse(building.equals(null));
        assertFalse(building.equals("not a building"));
        assertTrue(building.equals(sameBuilding));
        assertTrue(sameBuilding.equals(building));
        assertFalse(building.equals(differentName));
        assertFalse(building.equals(differentStores));
        assertFalse(building.equals(differentCapacity));
        assertFalse(building.equals(differentPriority));
        assertFalse(building.equals(differentLocation));
        assertFalse(building.equals(differentSources));
    }

    @Test
    void test_hashCode() {
        BuildingDefinition left = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));
        BuildingDefinition right = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));

        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void test_toString() {
        BuildingDefinition building = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, 4, 3, List.of("B1", "B2"));

        String text = building.toString();

        assertTrue(text.contains("name='S1'"));
        assertTrue(text.contains("stores='bolt'"));
        assertTrue(text.contains("capacity=100"));
        assertTrue(text.contains("priority=1.7"));
        assertTrue(text.contains("x=4"));
        assertTrue(text.contains("y=3"));
        assertTrue(text.contains("sources="));
    }
}
