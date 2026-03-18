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
}
