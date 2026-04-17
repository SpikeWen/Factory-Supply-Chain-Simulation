package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class BuildableBuildingTypeTest {
    @Test
    void testFactoryTypeGettersDefensiveCopiesAndHelpers() {
        List<String> recipes = new ArrayList<>(List.of("gear"));
        List<CostItem> cost = new ArrayList<>(List.of(new CostItem("wood", 1)));
        BuildableBuildingType type = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.FACTORY, recipes,
                null, null, null, null, cost);

        recipes.add("mutated");
        cost.add(new CostItem("iron", 1));

        assertEquals("gearFactory", type.getName());
        assertEquals(BuildableBuildingType.FACTORY, type.getKind());
        assertEquals(List.of("gear"), type.getRecipeNames());
        assertEquals(List.of(new CostItem("wood", 1)), type.getCost());
        assertNull(type.getMineOutput());
        assertNull(type.getStores());
        assertNull(type.getCapacity());
        assertNull(type.getPriority());
        assertTrue(type.isFactory());
        assertFalse(type.isMine());
        assertFalse(type.isStorage());

        List<String> returnedRecipes = type.getRecipeNames();
        returnedRecipes.add("changed");
        List<CostItem> returnedCost = type.getCost();
        returnedCost.add(new CostItem("changed", 1));

        assertEquals(List.of("gear"), type.getRecipeNames());
        assertEquals(List.of(new CostItem("wood", 1)), type.getCost());
    }

    @Test
    void testMineAndStorageHelpers() {
        BuildableBuildingType mine = new BuildableBuildingType(
                "ironMine", BuildableBuildingType.MINE, List.of(),
                "iron", null, null, null, List.of());
        BuildableBuildingType storage = new BuildableBuildingType(
                "gearStorage", BuildableBuildingType.STORAGE, List.of(),
                null, "gear", 5, 1.5, List.of());

        assertTrue(mine.isMine());
        assertFalse(mine.isFactory());
        assertEquals("iron", mine.getMineOutput());

        assertTrue(storage.isStorage());
        assertFalse(storage.isFactory());
        assertEquals("gear", storage.getStores());
        assertEquals(5, storage.getCapacity());
        assertEquals(1.5, storage.getPriority());
    }

    @Test
    void testEqualsHashCodeAndToString() {
        BuildableBuildingType type = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.FACTORY, List.of("gear"),
                null, null, null, null, List.of(new CostItem("wood", 1)));
        BuildableBuildingType same = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.FACTORY, List.of("gear"),
                null, null, null, null, List.of(new CostItem("wood", 1)));
        BuildableBuildingType differentName = new BuildableBuildingType(
                "other", BuildableBuildingType.FACTORY, List.of("gear"),
                null, null, null, null, List.of(new CostItem("wood", 1)));
        BuildableBuildingType differentKind = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.MINE, List.of("gear"),
                "gear", null, null, null, List.of(new CostItem("wood", 1)));
        BuildableBuildingType differentRecipes = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.FACTORY, List.of("bolt"),
                null, null, null, null, List.of(new CostItem("wood", 1)));
        BuildableBuildingType differentCost = new BuildableBuildingType(
                "gearFactory", BuildableBuildingType.FACTORY, List.of("gear"),
                null, null, null, null, List.of(new CostItem("iron", 1)));

        assertEquals(type, type);
        assertEquals(type, same);
        assertEquals(type.hashCode(), same.hashCode());
        assertNotEquals(type, differentName);
        assertNotEquals(type, differentKind);
        assertNotEquals(type, differentRecipes);
        assertNotEquals(type, differentCost);
        assertNotEquals(type, null);
        assertNotEquals(type, "gearFactory");
        assertTrue(type.toString().contains("gearFactory"));
        assertTrue(type.toString().contains("gear"));
        assertTrue(type.toString().contains("wood"));
    }
}
