package edu.duke.ece651.factorysim.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactoryTypeTest {
    @Test
    void test_getters() {
        List<String> recipeNames = List.of("door", "handle");
        FactoryType factoryType = new FactoryType("DoorFactory", recipeNames);

        assertEquals("DoorFactory", factoryType.getName());
        assertEquals(recipeNames, factoryType.getRecipeNames());
    }

    @Test
    void test_equals() {
        FactoryType factoryType = new FactoryType("DoorFactory", List.of("door", "handle"));
        FactoryType sameFactoryType = new FactoryType("DoorFactory", List.of("door", "handle"));
        FactoryType differentName = new FactoryType("HandleFactory", List.of("door", "handle"));
        FactoryType differentRecipes = new FactoryType("DoorFactory", List.of("door"));

        assertTrue(factoryType.equals(factoryType));
        assertFalse(factoryType.equals(null));
        assertFalse(factoryType.equals("not a factory type"));
        assertTrue(factoryType.equals(sameFactoryType));
        assertTrue(sameFactoryType.equals(factoryType));
        assertFalse(factoryType.equals(differentName));
        assertFalse(factoryType.equals(differentRecipes));
    }

    @Test
    void test_hashCode() {
        FactoryType left = new FactoryType("DoorFactory", List.of("door", "handle"));
        FactoryType right = new FactoryType("DoorFactory", List.of("door", "handle"));

        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void test_toString() {
        FactoryType factoryType = new FactoryType("DoorFactory", List.of("door", "handle"));

        String text = factoryType.toString();

        assertTrue(text.contains("name='DoorFactory'"));
        assertTrue(text.contains("recipeNames="));
    }
}
