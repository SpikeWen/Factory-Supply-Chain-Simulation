package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link BuildingFactory}. */
class BuildingFactoryTest {

    private Map<String, Recipe> recipeRegistry;
    private BuildableBuildingType mineType;
    private BuildableBuildingType factoryType;
    private BuildableBuildingType storageType;

    @BeforeEach
    void setUp() {
        recipeRegistry = new HashMap<>();
        recipeRegistry.put("iron", new Recipe("iron", new HashMap<>(), 1));
        recipeRegistry.put("handle", new Recipe("handle", Map.of("iron", 1), 3));

        mineType = new BuildableBuildingType(
                "IronMine", "mine", List.of(), "iron",
                null, null, null, List.of());

        factoryType = new BuildableBuildingType(
                "HandleFactory", "factory", List.of("handle"),
                null, null, null, null, List.of(new CostItem("iron", 2)));

        storageType = new BuildableBuildingType(
                "IronStorage", "storage", List.of(),
                null, "iron", 5, 1.5, List.of());
    }

    // -----------------------------------------------------------------------
    // Type registry
    // -----------------------------------------------------------------------

    @Test
    void testGetTypeReturnsRegisteredType() {
        BuildingFactory bf = new BuildingFactory(
                List.of(mineType, factoryType), recipeRegistry);

        assertSame(mineType, bf.getType("IronMine"));
        assertSame(factoryType, bf.getType("HandleFactory"));
    }

    @Test
    void testGetTypeReturnsNullForUnknown() {
        BuildingFactory bf = new BuildingFactory(List.of(mineType), recipeRegistry);
        assertNull(bf.getType("NoSuchType"));
    }

    @Test
    void testGetAllTypesReturnsAllInOrder() {
        BuildingFactory bf = new BuildingFactory(
                List.of(mineType, factoryType, storageType), recipeRegistry);

        List<BuildableBuildingType> all = bf.getAllTypes();
        assertEquals(3, all.size());
        assertEquals("IronMine", all.get(0).getName());
        assertEquals("HandleFactory", all.get(1).getName());
        assertEquals("IronStorage", all.get(2).getName());
    }

    @Test
    void testGetAllTypesOnEmptyRegistryReturnsEmptyList() {
        BuildingFactory bf = new BuildingFactory(List.of(), recipeRegistry);
        assertTrue(bf.getAllTypes().isEmpty());
    }

    // -----------------------------------------------------------------------
    // Building creation
    // -----------------------------------------------------------------------

    @Test
    void testCreateMineReturnsMineInstance() {
        BuildingFactory bf = new BuildingFactory(List.of(mineType), recipeRegistry);
        Building b = bf.create("M1", mineType);
        assertInstanceOf(Mine.class, b);
        assertEquals("M1", b.getName());
    }

    @Test
    void testCreateMineCanProduceItsOutput() {
        BuildingFactory bf = new BuildingFactory(List.of(mineType), recipeRegistry);
        Building b = bf.create("M1", mineType);
        assertTrue(b.canProduce("iron"));
    }

    @Test
    void testCreateFactoryReturnsFactoryInstance() {
        BuildingFactory bf = new BuildingFactory(List.of(factoryType), recipeRegistry);
        Building b = bf.create("F1", factoryType);
        assertInstanceOf(Factory.class, b);
        assertEquals("F1", b.getName());
    }

    @Test
    void testCreateStorageReturnsStorageInstance() {
        BuildingFactory bf = new BuildingFactory(List.of(storageType), recipeRegistry);
        Building b = bf.create("S1", storageType);
        assertInstanceOf(Storage.class, b);
        assertEquals("S1", b.getName());
    }

    @Test
    void testCreateStorageHasCorrectCapacityAndPriority() {
        BuildingFactory bf = new BuildingFactory(List.of(storageType), recipeRegistry);
        Storage s = (Storage) bf.create("S1", storageType);
        assertEquals(5, s.getCapacity());
        assertEquals(1.5, s.getPriority());
        assertEquals("iron", s.getStoredItem());
    }

    // -----------------------------------------------------------------------
    // toCostMap
    // -----------------------------------------------------------------------

    @Test
    void testToCostMapEmptyListReturnsEmptyMap() {
        BuildingFactory bf = new BuildingFactory(List.of(), recipeRegistry);
        assertTrue(bf.toCostMap(List.of()).isEmpty());
    }

    @Test
    void testToCostMapSingleItem() {
        BuildingFactory bf = new BuildingFactory(List.of(), recipeRegistry);
        Map<String, Integer> result = bf.toCostMap(List.of(new CostItem("iron", 3)));
        assertEquals(1, result.size());
        assertEquals(3, result.get("iron"));
    }

    @Test
    void testToCostMapMergesDuplicateItems() {
        BuildingFactory bf = new BuildingFactory(List.of(), recipeRegistry);
        Map<String, Integer> result = bf.toCostMap(
                List.of(new CostItem("iron", 2), new CostItem("iron", 3)));
        assertEquals(5, result.get("iron"));
    }

    @Test
    void testToCostMapMultipleDistinctItems() {
        BuildingFactory bf = new BuildingFactory(List.of(), recipeRegistry);
        Map<String, Integer> result = bf.toCostMap(
                List.of(new CostItem("iron", 1), new CostItem("wood", 2)));
        assertEquals(1, result.get("iron"));
        assertEquals(2, result.get("wood"));
    }

    @Test
    void testToCostMapUsesFactoryTypeCost() {
        BuildingFactory bf = new BuildingFactory(List.of(factoryType), recipeRegistry);
        Map<String, Integer> cost = bf.toCostMap(factoryType.getCost());
        assertEquals(2, cost.get("iron"));
    }
}
