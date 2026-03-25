package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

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

  @Test
  public void testBuildRecipeRegistryAndBuildings() {
    Recipe r1 = new Recipe("iron", new HashMap<>(), 1);
    Recipe r2 = new Recipe("gear", Map.of("iron", 1), 2);
    List<Recipe> recipes = List.of(r1, r2);
    FactoryType ft = new FactoryType("factory", List.of("gear"));
    List<FactoryType> types = List.of(ft);
    BuildingDefinition mineDef =
        new BuildingDefinition("M", null, "iron", List.of());
    BuildingDefinition factoryDef =
        new BuildingDefinition("F", "factory", null, List.of("M"));
    List<BuildingDefinition> bds = List.of(mineDef, factoryDef);
    ProductionDefinition def =
        new ProductionDefinition(recipes, types, bds);
    Map<String, Recipe> registry = def.buildRecipeRegistry();
    assertEquals(2, registry.size());
    assertTrue(registry.containsKey("iron"));
    assertTrue(registry.containsKey("gear"));
    List<Building> buildings = def.buildBuildings(registry);
    assertEquals(2, buildings.size());
    Building factory = null;
    for (Building b : buildings) {
      if (b.getName().equals("F")) {
        factory = b;
      }
    }
    assertNotNull(factory);
    assertEquals(1, factory.getSources().size());
    assertEquals("M", factory.getSources().get(0).getName());
  }

  @Test
public void testFactoryTypeNotFound() {
    Recipe r = new Recipe("iron", new HashMap<>(), 1);

    BuildingDefinition bd =
        new BuildingDefinition("F", "not_exist", null, List.of());

    ProductionDefinition def =
        new ProductionDefinition(
            List.of(r),
            List.of(),   
            List.of(bd)
        );

    assertThrows(IllegalArgumentException.class, () -> {
        def.buildBuildings(def.buildRecipeRegistry());
    });
}

  @Test
public void testMineRecipeNotFound() {
    BuildingDefinition bd =
        new BuildingDefinition("M", null, "iron", List.of());

    ProductionDefinition def =
        new ProductionDefinition(
            List.of(),   
            List.of(),
            List.of(bd)
        );

    assertThrows(IllegalArgumentException.class, () -> {
        def.buildBuildings(new HashMap<>());
    });
}

  @Test
public void testInvalidBuildingDefinition() {
    BuildingDefinition bd =
        new BuildingDefinition("X", null, null, List.of());

    ProductionDefinition def =
        new ProductionDefinition(
            List.of(),
            List.of(),
            List.of(bd)
        );

    assertThrows(IllegalArgumentException.class, () -> {
        def.buildBuildings(new HashMap<>());
    });
}

  @Test
public void testUnknownSource() {
    Recipe r = new Recipe("iron", new HashMap<>(), 1);

    BuildingDefinition mine =
        new BuildingDefinition("M", null, "iron", List.of());

    BuildingDefinition factory =
        new BuildingDefinition("F", "factory", null, List.of("NOT_EXIST"));

    FactoryType ft = new FactoryType("factory", List.of("iron"));

    ProductionDefinition def =
        new ProductionDefinition(
            List.of(r),
            List.of(ft),
            List.of(mine, factory)
        );

    assertThrows(IllegalArgumentException.class, () -> {
        def.buildBuildings(def.buildRecipeRegistry());
    });
}

  @Test
public void testFactoryTypeLoopMultipleCandidates() {
    Recipe r = new Recipe("iron", new HashMap<>(), 1);
    FactoryType ft1 = new FactoryType("wrong", List.of("iron"));
    FactoryType ft2 = new FactoryType("correct", List.of("iron"));

    BuildingDefinition bd =
        new BuildingDefinition("F", "correct", null, List.of());

    ProductionDefinition def =
        new ProductionDefinition(
            List.of(r),
            List.of(ft1, ft2),
            List.of(bd)
        );

    Map<String, Recipe> registry = def.buildRecipeRegistry();
    List<Building> buildings = def.buildBuildings(registry);

    assertEquals(1, buildings.size());
}
}
