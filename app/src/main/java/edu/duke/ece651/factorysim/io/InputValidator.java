package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates parsed production input definitions before runtime objects are created.
 */
public class InputValidator {
    /**
     * Validates the top-level production definition.
     *
     * @param definition is the parsed production definition
     */
    public void validate(ProductionDefinition definition) {
        requireNotNull(definition, "definition");
        validateUniqueRecipeNames(definition.getRecipes());
        validateUniqueFactoryTypeNames(definition.getFactoryTypes());
        validateUniqueBuildableTypeNames(definition.getBuildableBuildingTypes());
        validateUniqueBuildingNames(definition.getBuildings());
        validateConstructionRobots(definition.getConstructionRobots());
        validateRecipeNames(definition.getRecipes());
        validateFactoryTypeNames(definition.getFactoryTypes());
        validateBuildableTypes(definition.getBuildableBuildingTypes(), definition.getRecipes());
        validateCosts(definition.getRoadCost(), definition.getRecipes(), "road cost");
        validateBuildingNames(definition.getBuildings());
        validateRecipeLatencies(definition.getRecipes());
        validateRecipeIngredients(definition.getRecipes());
        validateFactoryTypeRecipes(definition.getFactoryTypes(), definition.getRecipes());
        validateBuildingKinds(definition.getBuildings());
        validateStorageFields(definition.getBuildings(), definition.getRecipes());
        validateBuildingLocations(definition.getBuildings());
        validateBuildingReferences(definition.getBuildings(),
                definition.getRecipes(), definition.getFactoryTypes());
        validateFactoryRecipes(definition.getFactoryTypes(), definition.getRecipes());
        validateFactorySources(definition.getBuildings(),
                definition.getRecipes(), definition.getFactoryTypes());
    }

    /**
     * Validates that recipe output names are unique.
     *
     * @param recipes is the recipe list to validate
     */
    private void validateUniqueRecipeNames(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        Set<String> seenNames = new HashSet<>();
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            ensureUniqueName(recipe.getOutput(), seenNames, "recipe");
        }
    }

    /**
     * Validates that factory-type names are unique.
     *
     * @param factoryTypes is the factory-type list to validate
     */
    private void validateUniqueFactoryTypeNames(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Set<String> seenNames = new HashSet<>();
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            ensureUniqueName(factoryType.getName(), seenNames, "factory type");
        }
    }

    /**
     * Validates that building names are unique.
     *
     * @param buildings is the building definition list to validate
     */
    private void validateUniqueBuildingNames(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        Set<String> seenNames = new HashSet<>();
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            ensureUniqueName(building.getName(), seenNames, "building");
        }
    }

    private void validateUniqueBuildableTypeNames(List<BuildableBuildingType> buildableTypes) {
        requireNotNull(buildableTypes, "buildableTypes");
        Set<String> seenNames = new HashSet<>();
        for (BuildableBuildingType buildableType : buildableTypes) {
            requireNotNull(buildableType, "buildableType");
            ensureUniqueName(buildableType.getName(), seenNames, "buildable building type");
        }
    }

    private void validateConstructionRobots(int constructionRobots) {
        if (constructionRobots < 1) {
            throw new IllegalArgumentException("constructionRobots must be at least 1");
        }
    }

    private void validateBuildableTypes(List<BuildableBuildingType> buildableTypes,
                                        List<Recipe> recipes) {
        requireNotNull(buildableTypes, "buildableTypes");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (BuildableBuildingType buildableType : buildableTypes) {
            requireNotNull(buildableType, "buildableType");
            validateName(buildableType.getName(), "buildable building type");
            String kind = buildableType.getKind();
            if (!BuildableBuildingType.FACTORY.equals(kind)
                    && !BuildableBuildingType.MINE.equals(kind)
                    && !BuildableBuildingType.STORAGE.equals(kind)) {
                throw new IllegalArgumentException(
                        "Buildable type '" + buildableType.getName()
                                + "' must have type factory, mine, or storage");
            }

            if (buildableType.isFactory()) {
                if (buildableType.getRecipeNames().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Buildable factory type '" + buildableType.getName()
                                    + "' must list at least one recipe");
                }
                for (String recipeName : buildableType.getRecipeNames()) {
                    requireNotNull(recipeName, "buildable factory recipe");
                    if (!recipeRegistry.containsKey(recipeName)) {
                        throw new IllegalArgumentException(
                                "Unknown recipe '" + recipeName
                                        + "' in buildable type '" + buildableType.getName() + "'");
                    }
                }
            } else if (buildableType.isMine()) {
                Recipe recipe = recipeRegistry.get(buildableType.getMineOutput());
                if (recipe == null || !recipe.isRawResource()) {
                    throw new IllegalArgumentException(
                            "Buildable mine type '" + buildableType.getName()
                                    + "' must reference a raw-resource recipe");
                }
            } else {
                if (!recipeRegistry.containsKey(buildableType.getStores())) {
                    throw new IllegalArgumentException(
                            "Unknown recipe for buildable storage: "
                                    + buildableType.getStores());
                }
                requireNotNull(buildableType.getCapacity(), "buildable storage capacity");
                requireNotNull(buildableType.getPriority(), "buildable storage priority");
                if (buildableType.getCapacity() < 1) {
                    throw new IllegalArgumentException(
                            "Buildable storage type '" + buildableType.getName()
                                    + "' must have capacity > 0");
                }
                if (buildableType.getPriority() <= 0.0) {
                    throw new IllegalArgumentException(
                            "Buildable storage type '" + buildableType.getName()
                                    + "' must have priority > 0");
                }
            }
            validateCosts(buildableType.getCost(), recipes,
                    "cost for buildable type '" + buildableType.getName() + "'");
        }
    }

    private void validateCosts(List<CostItem> costs, List<Recipe> recipes, String context) {
        requireNotNull(costs, context);
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (CostItem cost : costs) {
            requireNotNull(cost, context);
            requireNotNull(cost.getItem(), context + " item");
            if (cost.getCount() < 1) {
                throw new IllegalArgumentException(
                        "Resource count in " + context + " must be at least 1");
            }
            if (!recipeRegistry.containsKey(cost.getItem())) {
                throw new IllegalArgumentException(
                        "Unknown resource '" + cost.getItem() + "' in " + context);
            }
        }
    }

    /**
     * Validates that each building is exactly one of factory, mine, or storage.
     *
     * @param buildings is the building definition list to validate
     */
    private void validateBuildingKinds(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            int kindCount = 0;
            if (building.isFactory()) {
                kindCount++;
            }
            if (building.isMine()) {
                kindCount++;
            }
            if (building.isStorage()) {
                kindCount++;
            }
            if (kindCount != 1) {
                throw new IllegalArgumentException(
                        "Building '" + building.getName()
                                + "' must specify exactly one of type, mine, or stores");
            }
        }
    }

    /**
     * Validates storage-specific input fields.
     *
     * @param buildings is the building definition list to validate
     * @param recipes is the recipe list used as the reference set
     */
    private void validateStorageFields(List<BuildingDefinition> buildings, List<Recipe> recipes) {
        requireNotNull(buildings, "buildings");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            if (!building.isStorage()) {
                continue;
            }

            if (!recipeRegistry.containsKey(building.getStores())) {
                throw new IllegalArgumentException(
                        "Unknown recipe for storage: " + building.getStores());
            }
            requireNotNull(building.getCapacity(), "storage capacity");
            requireNotNull(building.getPriority(), "storage priority");
            if (building.getCapacity() < 1) {
                throw new IllegalArgumentException(
                        "Storage '" + building.getName() + "' must have capacity > 0");
            }
            if (building.getPriority() <= 0.0) {
                throw new IllegalArgumentException(
                        "Storage '" + building.getName() + "' must have priority > 0");
            }
        }
    }

    /**
     * Validates explicit building coordinates.
     *
     * @param buildings is the building definition list to validate
     */
    private void validateBuildingLocations(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        Set<String> seenLocations = new HashSet<>();
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            boolean hasX = building.getX() != null;
            boolean hasY = building.getY() != null;
            if (hasX != hasY) {
                throw new IllegalArgumentException(
                        "Building '" + building.getName()
                                + "' must specify both x and y or neither");
            }
            if (building.hasLocation()) {
                String locationKey = building.getX() + "," + building.getY();
                if (!seenLocations.add(locationKey)) {
                    throw new IllegalArgumentException(
                            "Duplicate building location: (" + building.getX()
                                    + ", " + building.getY() + ")");
                }
            }
        }
    }

    /**
     * Validates that every recipe latency is at least one cycle.
     *
     * @param recipes is the recipe list to validate
     */
    private void validateRecipeLatencies(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            if (recipe.getLatency() < 1) {
                throw new IllegalArgumentException(
                        "Recipe '" + recipe.getOutput() + "' must have latency >= 1");
            }
        }
    }

    /**
     * Validates that recipe names do not contain apostrophes.
     *
     * @param recipes is the recipe list to validate
     */
    private void validateRecipeNames(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            validateName(recipe.getOutput(), "recipe");
        }
    }

    /**
     * Validates that factory-type names do not contain apostrophes.
     *
     * @param factoryTypes is the factory-type list to validate
     */
    private void validateFactoryTypeNames(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            validateName(factoryType.getName(), "factory type");
        }
    }

    /**
     * Validates that building names do not contain apostrophes.
     *
     * @param buildings is the building definition list to validate
     */
    private void validateBuildingNames(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            validateName(building.getName(), "building");
        }
    }

    /**
     * Validates that every ingredient listed by every recipe exists and has a valid quantity.
     *
     * @param recipes is the recipe list to validate
     */
    private void validateRecipeIngredients(List<Recipe> recipes) {
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            requireNotNull(recipe.getIngredients(), "recipe ingredients");
            for (Map.Entry<String, Integer> entry : recipe.getIngredients().entrySet()) {
                String ingredientName = entry.getKey();
                Integer quantity = entry.getValue();
                requireNotNull(ingredientName, "ingredient name");
                requireNotNull(quantity, "ingredient quantity");
                if (quantity < 1) {
                    throw new IllegalArgumentException(
                            "Ingredient quantity for '" + ingredientName + "' in recipe '"
                                    + recipe.getOutput() + "' must be at least 1");
                }
                if (!recipeRegistry.containsKey(ingredientName)) {
                    throw new IllegalArgumentException(
                            "Unknown ingredient '" + ingredientName + "' in recipe '"
                                    + recipe.getOutput() + "'");
                }
            }
        }
    }

    /**
     * Validates that every recipe name listed by a factory type exists.
     *
     * @param factoryTypes is the factory-type list to validate
     * @param recipes is the recipe list used as the reference set
     */
    private void validateFactoryTypeRecipes(List<FactoryType> factoryTypes, List<Recipe> recipes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            requireNotNull(factoryType.getRecipeNames(), "factory type recipes");
            for (String recipeName : factoryType.getRecipeNames()) {
                requireNotNull(recipeName, "factory type recipe");
                if (!recipeRegistry.containsKey(recipeName)) {
                    throw new IllegalArgumentException(
                            "Unknown recipe '" + recipeName + "' in factory type '"
                                    + factoryType.getName() + "'");
                }
            }
        }
    }

    /**
     * Validates that recipes used by factories have at least one ingredient.
     *
     * @param factoryTypes is the factory-type list to validate
     * @param recipes is the recipe list used as the reference set
     */
    private void validateFactoryRecipes(List<FactoryType> factoryTypes, List<Recipe> recipes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            for (String recipeName : factoryType.getRecipeNames()) {
                Recipe recipe = recipeRegistry.get(recipeName);
                requireNotNull(recipe, "recipe");
                if (recipe.isRawResource()) {
                    throw new IllegalArgumentException(
                            "Factory type '" + factoryType.getName()
                                    + "' cannot use raw-resource recipe '" + recipeName + "'");
                }
            }
        }
    }

    /**
     * Validates that building references point to existing types, recipes, and sources.
     *
     * @param buildings is the building definition list to validate
     * @param recipes is the recipe list used as the reference set
     * @param factoryTypes is the factory-type list used as the reference set
     */
    private void validateBuildingReferences(List<BuildingDefinition> buildings,
                                            List<Recipe> recipes,
                                            List<FactoryType> factoryTypes) {
        requireNotNull(buildings, "buildings");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        Set<String> factoryTypeNames = buildFactoryTypeNameSet(factoryTypes);
        Set<String> buildingNames = buildBuildingNameSet(buildings);

        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            requireNotNull(building.getSources(), "building sources");

            if (building.isFactory() && !factoryTypeNames.contains(building.getTypeName())) {
                throw new IllegalArgumentException(
                        "Unknown factory type: " + building.getTypeName());
            }

            if (building.isMine()) {
                if (!building.getSources().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Mine '" + building.getName() + "' may not have any sources");
                }
                Recipe recipe = recipeRegistry.get(building.getMineOutput());
                if (recipe == null) {
                    throw new IllegalArgumentException(
                            "Unknown recipe for mine: " + building.getMineOutput());
                }
                if (!recipe.isRawResource()) {
                    throw new IllegalArgumentException(
                            "Mine '" + building.getName()
                                    + "' must reference a raw-resource recipe");
                }
            }

            for (String sourceName : building.getSources()) {
                requireNotNull(sourceName, "source building");
                if (!buildingNames.contains(sourceName)) {
                    throw new IllegalArgumentException("Unknown source building: " + sourceName);
                }
            }
        }
    }

    /**
     * Validates that each factory and storage building can obtain what they need from a source.
     *
     * @param buildings is the building definition list to validate
     * @param recipes is the recipe list used as the reference set
     * @param factoryTypes is the factory-type list used as the reference set
     */
    private void validateFactorySources(List<BuildingDefinition> buildings,
                                        List<Recipe> recipes,
                                        List<FactoryType> factoryTypes) {
        requireNotNull(buildings, "buildings");
        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(recipes);
        Map<String, FactoryType> factoryTypeRegistry = buildFactoryTypeRegistry(factoryTypes);
        Map<String, BuildingDefinition> buildingRegistry = buildBuildingRegistry(buildings);

        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            if (building.isStorage()) {
                if (!hasSourceForIngredient(building, building.getStores(),
                        buildingRegistry, recipeRegistry, factoryTypeRegistry)) {
                    throw new IllegalArgumentException(
                            "Storage '" + building.getName()
                                    + "' cannot obtain stored item '" + building.getStores()
                                    + "' from its sources");
                }
                continue;
            }

            if (!building.isFactory()) {
                continue;
            }

            FactoryType factoryType = factoryTypeRegistry.get(building.getTypeName());
            for (String recipeName : factoryType.getRecipeNames()) {
                Recipe recipe = recipeRegistry.get(recipeName);
                for (String ingredientName : recipe.getIngredients().keySet()) {
                    if (!hasSourceForIngredient(building, ingredientName,
                            buildingRegistry, recipeRegistry, factoryTypeRegistry)) {
                        throw new IllegalArgumentException(
                                "Factory '" + building.getName()
                                        + "' cannot obtain ingredient '" + ingredientName
                                        + "' from its sources");
                    }
                }
            }
        }
    }

    /**
     * Builds a recipe registry keyed by recipe output name.
     *
     * @param recipes is the recipe list used to build the registry
     * @return the recipe registry
     */
    private Map<String, Recipe> buildRecipeRegistry(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        Map<String, Recipe> recipeRegistry = new HashMap<>();
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            requireNotNull(recipe.getOutput(), "recipe name");
            recipeRegistry.put(recipe.getOutput(), recipe);
        }
        return recipeRegistry;
    }

    /**
     * Builds a registry keyed by factory-type name.
     *
     * @param factoryTypes is the factory-type list used to build the registry
     * @return the factory-type registry
     */
    private Map<String, FactoryType> buildFactoryTypeRegistry(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Map<String, FactoryType> factoryTypeRegistry = new HashMap<>();
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            requireNotNull(factoryType.getName(), "factory type name");
            factoryTypeRegistry.put(factoryType.getName(), factoryType);
        }
        return factoryTypeRegistry;
    }

    /**
     * Builds a registry keyed by building name.
     *
     * @param buildings is the building definition list used to build the registry
     * @return the building registry
     */
    private Map<String, BuildingDefinition> buildBuildingRegistry(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        Map<String, BuildingDefinition> buildingRegistry = new HashMap<>();
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            requireNotNull(building.getName(), "building name");
            buildingRegistry.put(building.getName(), building);
        }
        return buildingRegistry;
    }

    /**
     * Builds a set containing every factory-type name.
     *
     * @param factoryTypes is the factory-type list used to build the set
     * @return the set of factory-type names
     */
    private Set<String> buildFactoryTypeNameSet(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Set<String> factoryTypeNames = new HashSet<>();
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            requireNotNull(factoryType.getName(), "factory type name");
            factoryTypeNames.add(factoryType.getName());
        }
        return factoryTypeNames;
    }

    /**
     * Builds a set containing every building name.
     *
     * @param buildings is the building definition list used to build the set
     * @return the set of building names
     */
    private Set<String> buildBuildingNameSet(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        Set<String> buildingNames = new HashSet<>();
        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            requireNotNull(building.getName(), "building name");
            buildingNames.add(building.getName());
        }
        return buildingNames;
    }

    /**
     * Checks whether one factory has at least one source that can directly produce an ingredient.
     *
     * @param building is the factory building being checked
     * @param ingredientName is the ingredient name
     * @param buildingRegistry stores buildings by name
     * @param recipeRegistry stores recipes by output name
     * @param factoryTypeRegistry stores factory types by name
     * @return true if one source can directly produce the ingredient
     */
    private boolean hasSourceForIngredient(BuildingDefinition building,
                                           String ingredientName,
                                           Map<String, BuildingDefinition> buildingRegistry,
                                           Map<String, Recipe> recipeRegistry,
                                           Map<String, FactoryType> factoryTypeRegistry) {
        for (String sourceName : building.getSources()) {
            BuildingDefinition source = buildingRegistry.get(sourceName);
            if (source != null
                    && sourceCanProduce(source, ingredientName, recipeRegistry, factoryTypeRegistry)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether one building definition can directly produce one named item.
     *
     * @param building is the building definition being checked
     * @param itemName is the item name to check
     * @param recipeRegistry stores recipes by output name
     * @param factoryTypeRegistry stores factory types by name
     * @return true if the building can directly produce the item
     */
    private boolean sourceCanProduce(BuildingDefinition building,
                                     String itemName,
                                     Map<String, Recipe> recipeRegistry,
                                     Map<String, FactoryType> factoryTypeRegistry) {
        if (building.isMine()) {
            return itemName.equals(building.getMineOutput());
        }
        if (building.isStorage()) {
            return itemName.equals(building.getStores());
        }

        FactoryType factoryType = factoryTypeRegistry.get(building.getTypeName());
        return factoryType != null
                && factoryType.getRecipeNames().contains(itemName)
                && recipeRegistry.containsKey(itemName);
    }

    /**
     * Validates a name field and checks that it does not contain apostrophes.
     *
     * @param name is the name to validate
     * @param kind is the object kind used in the error message
     */
    private void validateName(String name, String kind) {
        requireNotNull(name, kind + " name");
        if (name.contains("'")) {
            throw new IllegalArgumentException(
                    kind + " name may not contain apostrophes: " + name);
        }
    }

    /**
     * Records a name and throws if the same name was already seen.
     *
     * @param name is the name to record
     * @param seenNames stores previously seen names
     * @param kind is the object kind used in the error message
     */
    private void ensureUniqueName(String name, Set<String> seenNames, String kind) {
        requireNotNull(name, kind + " name");
        if (!seenNames.add(name)) {
            throw new IllegalArgumentException("Duplicate " + kind + " name: " + name);
        }
    }

    /**
     * Checks that a required value is not null.
     *
     * @param value is the value to check
     * @param fieldName is the field name used in the error message
     */
    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
    }
}
