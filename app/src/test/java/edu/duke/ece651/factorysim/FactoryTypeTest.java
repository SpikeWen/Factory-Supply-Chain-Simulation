package edu.duke.ece651.factorysim.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactoryTypeTest {
    @Test
    void test_getters() {
        List<String> recipeNames = List.of("door", "handle");
        FactoryType factoryType = new FactoryType("DoorFactory", recipeNames);

        assertEquals("DoorFactory", factoryType.getName());
        assertEquals(recipeNames, factoryType.getRecipeNames());
    }
}
