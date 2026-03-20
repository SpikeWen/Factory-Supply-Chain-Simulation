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
        BuildingDefinition building = new BuildingDefinition("D", "door", null, sources);

        assertEquals("D", building.getName());
        assertEquals("door", building.getTypeName());
        assertEquals(null, building.getMineOutput());
        assertEquals(sources, building.getSources());
    }

    @Test
    void test_isFactory() {
        BuildingDefinition factory = new BuildingDefinition("D", "door", null, List.of("W"));
        BuildingDefinition mine = new BuildingDefinition("W", null, "wood", List.of());

        assertTrue(factory.isFactory());
        assertFalse(mine.isFactory());
    }

    @Test
    void test_isMine() {
        BuildingDefinition factory = new BuildingDefinition("D", "door", null, List.of("W"));
        BuildingDefinition mine = new BuildingDefinition("W", null, "wood", List.of());

        assertFalse(factory.isMine());
        assertTrue(mine.isMine());
    }

    @Test
    void test_equals() {
        BuildingDefinition building = new BuildingDefinition("D", "door", null, List.of("W", "Hi", "Ha"));
        BuildingDefinition sameBuilding = new BuildingDefinition("D", "door", null, List.of("W", "Hi", "Ha"));
        BuildingDefinition differentName = new BuildingDefinition("W", "door", null, List.of("W", "Hi", "Ha"));
        BuildingDefinition differentType = new BuildingDefinition("D", "handle", null, List.of("W", "Hi", "Ha"));
        BuildingDefinition differentMineOutput = new BuildingDefinition("D", null, "wood", List.of("W", "Hi", "Ha"));
        BuildingDefinition differentSources = new BuildingDefinition("D", "door", null, List.of("W"));

        assertTrue(building.equals(building));
        assertFalse(building.equals(null));
        assertFalse(building.equals("not a building"));
        assertTrue(building.equals(sameBuilding));
        assertTrue(sameBuilding.equals(building));
        assertFalse(building.equals(differentName));
        assertFalse(building.equals(differentType));
        assertFalse(building.equals(differentMineOutput));
        assertFalse(building.equals(differentSources));
    }

    @Test
    void test_hashCode() {
        BuildingDefinition left = new BuildingDefinition("D", "door", null, List.of("W", "Hi", "Ha"));
        BuildingDefinition right = new BuildingDefinition("D", "door", null, List.of("W", "Hi", "Ha"));

        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void test_toString() {
        BuildingDefinition building = new BuildingDefinition("D", "door", null, List.of("W", "Hi", "Ha"));

        String text = building.toString();

        assertTrue(text.contains("name='D'"));
        assertTrue(text.contains("typeName='door'"));
        assertTrue(text.contains("sources="));
    }
}
