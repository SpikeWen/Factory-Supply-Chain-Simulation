package edu.duke.ece651.factorysim.model;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Order;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionDefinitionTest {
    @Test
    void test_getters() {
        Recipe recipe = new Recipe("iron", Map.of(), 1);
        FactoryType factoryType = new FactoryType("IronFactory", List.of("iron"));
        BuildingDefinition building = new BuildingDefinition("M", null, "iron", List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe), List.of(factoryType), List.of(building));

        assertEquals(List.of(recipe), definition.getRecipes());
        assertEquals(List.of(factoryType), definition.getFactoryTypes());
        assertEquals(List.of(building), definition.getBuildings());
    }

    @Test
    void test_equals() {
        Recipe recipe1 = new Recipe("iron", Map.of(), 1);
        Recipe recipe2 = new Recipe("iron", Map.of(), 1);
        FactoryType type1 = new FactoryType("IronFactory", List.of("iron"));
        FactoryType type2 = new FactoryType("IronFactory", List.of("iron"));
        BuildingDefinition building1 = new BuildingDefinition("M", null, "iron", List.of());
        BuildingDefinition building2 = new BuildingDefinition("M", null, "iron", List.of());

        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe1), List.of(type1), List.of(building1));
        ProductionDefinition sameDefinition = new ProductionDefinition(
                List.of(recipe2), List.of(type2), List.of(building2));
        ProductionDefinition differentRecipes = new ProductionDefinition(
                List.of(new Recipe("wood", Map.of(), 1)), List.of(type1), List.of(building1));
        ProductionDefinition differentTypes = new ProductionDefinition(
                List.of(recipe1), List.of(new FactoryType("WoodFactory", List.of("wood"))), List.of(building1));
        ProductionDefinition differentBuildings = new ProductionDefinition(
                List.of(recipe1), List.of(type1), List.of(new BuildingDefinition("W", null, "wood", List.of())));

        assertTrue(definition.equals(definition));
        assertFalse(definition.equals(null));
        assertFalse(definition.equals("not a definition"));
        assertTrue(definition.equals(sameDefinition));
        assertTrue(sameDefinition.equals(definition));
        assertFalse(definition.equals(differentRecipes));
        assertFalse(definition.equals(differentTypes));
        assertFalse(definition.equals(differentBuildings));
    }

    @Test
    void test_hashCode() {
        ProductionDefinition left = new ProductionDefinition(
                List.of(new Recipe("iron", Map.of(), 1)),
                List.of(new FactoryType("IronFactory", List.of("iron"))),
                List.of(new BuildingDefinition("M", null, "iron", List.of())));
        ProductionDefinition right = new ProductionDefinition(
                List.of(new Recipe("iron", Map.of(), 1)),
                List.of(new FactoryType("IronFactory", List.of("iron"))),
                List.of(new BuildingDefinition("M", null, "iron", List.of())));

        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void test_toString() {
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("iron", Map.of(), 1)),
                List.of(new FactoryType("IronFactory", List.of("iron"))),
                List.of(new BuildingDefinition("M", null, "iron", List.of())));

        String text = definition.toString();

        assertTrue(text.contains("recipes="));
        assertTrue(text.contains("factoryTypes="));
        assertTrue(text.contains("buildings="));
    }
}
