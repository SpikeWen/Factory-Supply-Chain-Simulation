package edu.duke.ece651.factorysim.io;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InputValidatorTest {
    private final InputValidator validator = new InputValidator();

    @Test
    void test_validate_validDefinition() {
        assertDoesNotThrow(() -> validator.validate(makeValidDefinition()));
    }

    @Test
    void test_validate_nullDefinition() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(null));
        assertEquals("Missing required field: definition", exception.getMessage());
    }

    @Test
    void test_validate_nullRecipeList() {
        ProductionDefinition definition = new ProductionDefinition(null, List.of(), List.of());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: recipes", exception.getMessage());
    }

    @Test
    void test_validate_nullRecipe() {
        List<Recipe> recipes = new ArrayList<>();
        recipes.add(null);
        ProductionDefinition definition =
                new ProductionDefinition(recipes, List.of(), List.of());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: recipe", exception.getMessage());
    }

    @Test
    void test_validate_duplicateRecipeName() {
        Recipe recipeOne = new Recipe("wood", new HashMap<>(), 1);
        Recipe recipeTwo = new Recipe("wood", new HashMap<>(), 2);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipeOne, recipeTwo),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Duplicate recipe name: wood", exception.getMessage());
    }

    @Test
    void test_validate_nullRecipeName() {
        Recipe recipe = new Recipe(null, new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(List.of(recipe), List.of(), List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: recipe name", exception.getMessage());
    }

    @Test
    void test_validate_recipeNameContainsApostrophe() {
        Recipe recipe = new Recipe("wo'od", new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(List.of(recipe), List.of(), List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("recipe name may not contain apostrophes: wo'od", exception.getMessage());
    }

    @Test
    void test_validate_nullFactoryTypeList() {
        ProductionDefinition definition = new ProductionDefinition(List.of(), null, List.of());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: factoryTypes", exception.getMessage());
    }

    @Test
    void test_validate_nullFactoryType() {
        List<FactoryType> factoryTypes = new ArrayList<>();
        factoryTypes.add(null);
        ProductionDefinition definition =
                new ProductionDefinition(List.of(), factoryTypes, List.of());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: factoryType", exception.getMessage());
    }

    @Test
    void test_validate_duplicateFactoryTypeName() {
        FactoryType typeOne = new FactoryType("door", List.of("door"));
        FactoryType typeTwo = new FactoryType("door", List.of("handle"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(),
                List.of(typeOne, typeTwo),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Duplicate factory type name: door", exception.getMessage());
    }

    @Test
    void test_validate_nullFactoryTypeName() {
        FactoryType factoryType = new FactoryType(null, List.of("door"));
        ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(factoryType), List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: factory type name", exception.getMessage());
    }

    @Test
    void test_validate_factoryTypeNameContainsApostrophe() {
        FactoryType factoryType = new FactoryType("do'or", List.of("door"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", makeIngredients("wood", 1), 1), new Recipe("wood", new HashMap<>(), 1)),
                List.of(factoryType),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("factory type name may not contain apostrophes: do'or", exception.getMessage());
    }

    @Test
    void test_validate_nullBuildingList() {
        ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(), null);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: buildings", exception.getMessage());
    }

    @Test
    void test_validate_nullBuilding() {
        List<BuildingDefinition> buildings = new ArrayList<>();
        buildings.add(null);
        ProductionDefinition definition =
                new ProductionDefinition(List.of(), List.of(), buildings);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: building", exception.getMessage());
    }

    @Test
    void test_validate_duplicateBuildingName() {
        BuildingDefinition buildingOne = new BuildingDefinition("D", "door", null, List.of());
        BuildingDefinition buildingTwo = new BuildingDefinition("D", null, "wood", List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(),
                List.of(),
                List.of(buildingOne, buildingTwo));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Duplicate building name: D", exception.getMessage());
    }

    @Test
    void test_validate_nullBuildingName() {
        BuildingDefinition building = new BuildingDefinition(null, "door", null, List.of());
        ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(), List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: building name", exception.getMessage());
    }

    @Test
    void test_validate_buildingNameContainsApostrophe() {
        BuildingDefinition building = new BuildingDefinition("D'", "door", null, List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", makeIngredients("wood", 1), 1), new Recipe("wood", new HashMap<>(), 1)),
                List.of(new FactoryType("door", List.of("door"))),
                List.of(building, new BuildingDefinition("W", null, "wood", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("building name may not contain apostrophes: D'", exception.getMessage());
    }

    @Test
    void test_validate_buildingHasBothTypeAndMine() {
        BuildingDefinition building = new BuildingDefinition("D", "door", "wood", List.of());
        ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(), List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Building 'D' must specify exactly one of type, mine, or stores", exception.getMessage());
    }

    @Test
    void test_validate_buildingHasNeitherTypeNorMine() {
        BuildingDefinition building = new BuildingDefinition("D", null, null, List.of());
        ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(), List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Building 'D' must specify exactly one of type, mine, or stores", exception.getMessage());
    }

    @Test
    void test_validate_storageUnknownRecipe() {
        BuildingDefinition storage = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, null, null, List.of("F1"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(storage));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown recipe for storage: bolt", exception.getMessage());
    }

    @Test
    void test_validate_storageCapacityTooSmall() {
        BuildingDefinition storage = new BuildingDefinition(
                "S1", null, null, "bolt", 0, 1.7, null, null, List.of("F1"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("bolt", new HashMap<>(), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(storage, new BuildingDefinition("F1", null, "wood", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Storage 'S1' must have capacity > 0", exception.getMessage());
    }

    @Test
    void test_validate_storagePriorityTooSmall() {
        BuildingDefinition storage = new BuildingDefinition(
                "S1", null, null, "bolt", 10, 0.0, null, null, List.of("F1"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("bolt", new HashMap<>(), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(storage, new BuildingDefinition("F1", null, "wood", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Storage 'S1' must have priority > 0", exception.getMessage());
    }

    @Test
    void test_validate_buildingHasOnlyOneCoordinate() {
        BuildingDefinition building = new BuildingDefinition(
                "D", "door", null, null, null, null, 4, null, List.of("W"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", makeIngredients("wood", 1), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(new FactoryType("door", List.of("door"))),
                List.of(building, new BuildingDefinition("W", null, "wood", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Building 'D' must specify both x and y or neither", exception.getMessage());
    }

    @Test
    void test_validate_duplicateBuildingLocation() {
        BuildingDefinition buildingOne = new BuildingDefinition(
                "D", "door", null, null, null, null, 4, 3, List.of("W"));
        BuildingDefinition buildingTwo = new BuildingDefinition(
                "W", null, "wood", null, null, null, 4, 3, List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", makeIngredients("wood", 1), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(new FactoryType("door", List.of("door"))),
                List.of(buildingOne, buildingTwo));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Duplicate building location: (4, 3)", exception.getMessage());
    }

    @Test
    void test_validate_storageCannotObtainStoredItemFromSources() {
        BuildingDefinition storage = new BuildingDefinition(
                "S1", null, null, "bolt", 100, 1.7, null, null, List.of("W"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("bolt", new HashMap<>(), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(storage, new BuildingDefinition("W", null, "wood", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Storage 'S1' cannot obtain stored item 'bolt' from its sources",
                exception.getMessage());
    }

    @Test
    void test_validate_recipeLatencyTooSmall() {
        Recipe recipe = new Recipe("wood", new HashMap<>(), 0);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Recipe 'wood' must have latency >= 1", exception.getMessage());
    }

    @Test
    void test_validate_nullRecipeIngredients() {
        Recipe recipe = new Recipe("wood", null, 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: recipe ingredients", exception.getMessage());
    }

    @Test
    void test_validate_unknownIngredient() {
        Recipe recipe = new Recipe("door", makeIngredients("wood", 1), 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown ingredient 'wood' in recipe 'door'", exception.getMessage());
    }

    @Test
    void test_validate_nullIngredientName() {
        Map<String, Integer> ingredients = new HashMap<>();
        ingredients.put(null, 1);
        Recipe recipe = new Recipe("door", ingredients, 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: ingredient name", exception.getMessage());
    }

    @Test
    void test_validate_nullIngredientQuantity() {
        Map<String, Integer> ingredients = new HashMap<>();
        ingredients.put("wood", null);
        Recipe recipe = new Recipe("door", ingredients, 1);
        Recipe woodRecipe = new Recipe("wood", new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe, woodRecipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: ingredient quantity", exception.getMessage());
    }

    @Test
    void test_validate_ingredientQuantityTooSmall() {
        Map<String, Integer> ingredients = new HashMap<>();
        ingredients.put("wood", 0);
        Recipe recipe = new Recipe("door", ingredients, 1);
        Recipe woodRecipe = new Recipe("wood", new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe, woodRecipe),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Ingredient quantity for 'wood' in recipe 'door' must be at least 1",
                exception.getMessage());
    }

    @Test
    void test_validate_factoryTypeUnknownRecipe() {
        FactoryType factoryType = new FactoryType("door", List.of("door"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(factoryType),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown recipe 'door' in factory type 'door'", exception.getMessage());
    }

    @Test
    void test_validate_factoryTypeNullRecipeList() {
        FactoryType factoryType = new FactoryType("door", null);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", new HashMap<>(), 1)),
                List.of(factoryType),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: factory type recipes", exception.getMessage());
    }

    @Test
    void test_validate_factoryTypeNullRecipeName() {
        List<String> recipeNames = new ArrayList<>();
        recipeNames.add(null);
        FactoryType factoryType = new FactoryType("door", recipeNames);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", new HashMap<>(), 1)),
                List.of(factoryType),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: factory type recipe", exception.getMessage());
    }

    @Test
    void test_validate_factoryTypeUsesRawResourceRecipe() {
        FactoryType factoryType = new FactoryType("woodFactory", List.of("wood"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(factoryType),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Factory type 'woodFactory' cannot use raw-resource recipe 'wood'",
                exception.getMessage());
    }

    @Test
    void test_validate_buildingUnknownFactoryType() {
        BuildingDefinition building = new BuildingDefinition("D", "door", null, List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown factory type: door", exception.getMessage());
    }

    @Test
    void test_validate_buildingUnknownMineRecipe() {
        BuildingDefinition building = new BuildingDefinition("W", null, "wood", List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("door", new HashMap<>(), 1)),
                List.of(),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown recipe for mine: wood", exception.getMessage());
    }

    @Test
    void test_validate_mineRecipeMustBeRawResource() {
        Map<String, Integer> ingredients = new HashMap<>();
        ingredients.put("iron", 1);
        Recipe recipe = new Recipe("wood", ingredients, 1);
        Recipe ironRecipe = new Recipe("iron", new HashMap<>(), 1);
        BuildingDefinition building = new BuildingDefinition("W", null, "wood", List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe, ironRecipe),
                List.of(),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Mine 'W' must reference a raw-resource recipe", exception.getMessage());
    }

    @Test
    void test_validate_mineMayNotHaveSources() {
        BuildingDefinition building = new BuildingDefinition("W", null, "wood", List.of("M"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(building, new BuildingDefinition("M", null, "metal", List.of())));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Mine 'W' may not have any sources", exception.getMessage());
    }

    @Test
    void test_validate_buildingNullSources() {
        BuildingDefinition building = new BuildingDefinition("D", "door", null, null);
        FactoryType factoryType = new FactoryType("door", List.of("door"));
        Recipe recipe = new Recipe("door", new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(factoryType),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: building sources", exception.getMessage());
    }

    @Test
    void test_validate_buildingUnknownSource() {
        FactoryType factoryType = new FactoryType("door", List.of("door"));
        Recipe recipe = new Recipe("door", new HashMap<>(), 1);
        BuildingDefinition building = new BuildingDefinition("D", "door", null, List.of("W"));
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(factoryType),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Unknown source building: W", exception.getMessage());
    }

    @Test
    void test_validate_buildingNullSourceName() {
        List<String> sources = new ArrayList<>();
        sources.add(null);
        FactoryType factoryType = new FactoryType("door", List.of("door"));
        Recipe recipe = new Recipe("door", new HashMap<>(), 1);
        BuildingDefinition building = new BuildingDefinition("D", "door", null, sources);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(recipe),
                List.of(factoryType),
                List.of(building));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Missing required field: source building", exception.getMessage());
    }

    @Test
    void test_validate_factoryCannotObtainIngredientFromSources() {
        Recipe doorRecipe = new Recipe("door", makeIngredients("wood", 1), 1);
        Recipe woodRecipe = new Recipe("wood", new HashMap<>(), 1);
        FactoryType doorType = new FactoryType("door", List.of("door"));
        BuildingDefinition doorFactory = new BuildingDefinition("D", "door", null, List.of());
        ProductionDefinition definition = new ProductionDefinition(
                List.of(doorRecipe, woodRecipe),
                List.of(doorType),
                List.of(doorFactory));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Factory 'D' cannot obtain ingredient 'wood' from its sources",
                exception.getMessage());
    }

    @Test
    void test_validate_factoryCanObtainIngredientFromStorageSource() {
        Recipe gadgetRecipe = new Recipe("gadget", makeIngredients("bolt", 1), 2);
        Recipe boltRecipe = new Recipe("bolt", new HashMap<>(), 1);
        FactoryType gadgetType = new FactoryType("gadgetType", List.of("gadget"));

        BuildingDefinition gadgetFactory =
                new BuildingDefinition("G", "gadgetType", null, List.of("S"));
        BuildingDefinition storage =
                new BuildingDefinition("S", null, null,
                        "bolt", 10, 1.0, null, null, List.of("B"));
        BuildingDefinition boltMine =
                new BuildingDefinition("B", null, "bolt", new ArrayList<>());

        ProductionDefinition definition = new ProductionDefinition(
                List.of(gadgetRecipe, boltRecipe),
                List.of(gadgetType),
                List.of(gadgetFactory, storage, boltMine));

        assertDoesNotThrow(() -> validator.validate(definition));
    }

    @Test
    void test_validate_validBuildableTypesAndRoadCost() {
        ProductionDefinition definition = new ProductionDefinition(
                List.of(new Recipe("gear", makeIngredients("iron", 1), 2),
                        new Recipe("iron", new HashMap<>(), 1),
                        new Recipe("wood", new HashMap<>(), 1)),
                List.of(new FactoryType("gearType", List.of("gear"))),
                List.of(new BuildableBuildingType("newGearFactory", BuildableBuildingType.FACTORY,
                                List.of("gear"), null, null, null, null,
                                List.of(new CostItem("wood", 1))),
                        new BuildableBuildingType("newIronMine", BuildableBuildingType.MINE,
                                List.of(), "iron", null, null, null, List.of()),
                        new BuildableBuildingType("newGearStorage", BuildableBuildingType.STORAGE,
                                List.of(), null, "gear", 5, 1.0, List.of())),
                List.of(new BuildingDefinition("I", null, "iron", List.of())),
                List.of(new CostItem("wood", 1)));

        assertDoesNotThrow(() -> validator.validate(definition));
    }

    @Test
    void test_validate_duplicateBuildableTypeName() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        ProductionDefinition definition = new ProductionDefinition(
                List.of(wood), List.of(),
                List.of(new BuildableBuildingType("B", BuildableBuildingType.MINE,
                                List.of(), "wood", null, null, null, List.of()),
                        new BuildableBuildingType("B", BuildableBuildingType.MINE,
                                List.of(), "wood", null, null, null, List.of())),
                List.of(),
                List.of());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(definition));
        assertEquals("Duplicate buildable building type name: B", exception.getMessage());
    }

    @Test
    void test_validate_invalidBuildableFactoryAndMineDefinitions() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        ProductionDefinition emptyFactory = new ProductionDefinition(
                List.of(wood), List.of(),
                List.of(new BuildableBuildingType("F", BuildableBuildingType.FACTORY,
                        List.of(), null, null, null, null, List.of())),
                List.of(),
                List.of());
        IllegalArgumentException factoryException = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(emptyFactory));
        assertEquals("Buildable factory type 'F' must list at least one recipe",
                factoryException.getMessage());

        ProductionDefinition badMine = new ProductionDefinition(
                List.of(new Recipe("gear", makeIngredients("wood", 1), 1), wood),
                List.of(),
                List.of(new BuildableBuildingType("M", BuildableBuildingType.MINE,
                        List.of(), "gear", null, null, null, List.of())),
                List.of(),
                List.of());
        IllegalArgumentException mineException = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(badMine));
        assertEquals("Buildable mine type 'M' must reference a raw-resource recipe",
                mineException.getMessage());
    }

    @Test
    void test_validate_invalidBuildableStorageAndCosts() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        ProductionDefinition badStorage = new ProductionDefinition(
                List.of(wood), List.of(),
                List.of(new BuildableBuildingType("S", BuildableBuildingType.STORAGE,
                        List.of(), null, "wood", 0, 1.0, List.of())),
                List.of(),
                List.of());
        IllegalArgumentException storageException = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(badStorage));
        assertEquals("Buildable storage type 'S' must have capacity > 0",
                storageException.getMessage());

        ProductionDefinition badBuildCost = new ProductionDefinition(
                List.of(wood), List.of(),
                List.of(new BuildableBuildingType("M", BuildableBuildingType.MINE,
                        List.of(), "wood", null, null, null,
                        List.of(new CostItem("wood", 0)))),
                List.of(),
                List.of());
        IllegalArgumentException buildCostException = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(badBuildCost));
        assertEquals("Resource count in cost for buildable type 'M' must be at least 1",
                buildCostException.getMessage());

        ProductionDefinition badRoadCost = new ProductionDefinition(
                List.of(wood), List.of(), List.of(), List.of(),
                List.of(new CostItem("stone", 1)));
        IllegalArgumentException roadCostException = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(badRoadCost));
        assertEquals("Unknown resource 'stone' in road cost",
                roadCostException.getMessage());
    }

    @Test
    void test_validate_buildableTypeWithInvalidKind() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType invalid = new BuildableBuildingType(
                "BadType", "widget", List.of(), null, null, null, null, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(invalid), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertTrue(ex.getMessage().contains("must have type factory, mine, or storage"));
    }

    @Test
    void test_validate_buildableFactoryWithUnknownRecipeName() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType factory = new BuildableBuildingType(
                "FactoryType", "factory", List.of("door"), null, null, null, null, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(factory), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertTrue(ex.getMessage().contains("Unknown recipe 'door' in buildable type"));
    }

    @Test
    void test_validate_buildableStorageWithUnknownStoresRecipe() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "StorageType", "storage", List.of(), null, "bolt", 5, 1.0, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertTrue(ex.getMessage().contains("Unknown recipe for buildable storage: bolt"));
    }

    @Test
    void test_validate_buildableStorageTypeReachesElseIfBranch() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "WoodStorage", "storage", List.of(), null, "wood", 5, 1.0, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        assertDoesNotThrow(() -> validator.validate(def));
    }

    @Test
    void test_validate_buildableStorageWithNonPositivePriority() {
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "StorageType", "storage", List.of(), null, "wood", 5, 0.0, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertEquals("Buildable storage type 'StorageType' must have priority > 0",
                ex.getMessage());
    }

    @Test
    void test_validate_buildableStorageWithNullCapacityRejected() {
        // Covers the requireNotNull(capacity) throw path in the isStorage()
        // branch of validateBuildableTypes.
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "StorageType", "storage", List.of(), null, "wood", null, 1.0, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertTrue(ex.getMessage().contains("buildable storage capacity"));
    }

    @Test
    void test_validate_buildableStorageWithNullPriorityRejected() {
        // Covers the requireNotNull(priority) throw path in the isStorage()
        // branch of validateBuildableTypes.
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "StorageType", "storage", List.of(), null, "wood", 5, null, List.of());
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertTrue(ex.getMessage().contains("buildable storage priority"));
    }

    @Test
    void test_validate_buildableStorageHappyPathRunsAllChecks() {
        // Drives the whole isStorage() block with all checks passing so the
        // recipe-exists / capacity>0 / priority>0 false-branches are all taken.
        Recipe wood = new Recipe("wood", new HashMap<>(), 1);
        BuildableBuildingType storage = new BuildableBuildingType(
                "WoodStorageOK", "storage", List.of(), null, "wood", 4, 2.5,
                List.of(new CostItem("wood", 2)));
        ProductionDefinition def = new ProductionDefinition(
                List.of(wood), List.of(), List.of(storage), List.of(), List.of());

        assertDoesNotThrow(() -> validator.validate(def));
    }

    @Test
    void test_validate_constructionRobotsMustBePositive() {
        ProductionDefinition def = new ProductionDefinition(
                List.of(new Recipe("wood", new HashMap<>(), 1)),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                0);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(def));
        assertEquals("constructionRobots must be at least 1", exception.getMessage());
    }

    private ProductionDefinition makeValidDefinition() {
        Map<String, Integer> doorIngredients = new HashMap<>();
        doorIngredients.put("wood", 1);

        Recipe doorRecipe = new Recipe("door", doorIngredients, 2);
        Recipe woodRecipe = new Recipe("wood", new HashMap<>(), 1);

        FactoryType doorType = new FactoryType("door", List.of("door"));

        BuildingDefinition doorFactory =
                new BuildingDefinition("D", "door", null, List.of("W"));
        BuildingDefinition woodMine =
                new BuildingDefinition("W", null, "wood", new ArrayList<>());

        return new ProductionDefinition(
                List.of(doorRecipe, woodRecipe),
                List.of(doorType),
                List.of(doorFactory, woodMine));
    }

    private Map<String, Integer> makeIngredients(String ingredient, int quantity) {
        Map<String, Integer> ingredients = new HashMap<>();
        ingredients.put(ingredient, quantity);
        return ingredients;
    }
}
