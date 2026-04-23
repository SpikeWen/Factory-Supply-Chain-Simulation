package edu.duke.ece651.factorysim.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Represents the full input definition loaded from a JSON file.
 */
public final class ProductionDefinition {
    private final List<Recipe> recipes;
    private final List<FactoryType> factoryTypes;
    private final List<BuildableBuildingType> buildableBuildingTypes;
    private final List<BuildingDefinition> buildings;
    private final List<CostItem> roadCost;
    private final int constructionRobots;

    /**
     * Creates a production definition.
     *
     * @param recipes is the recipe list from the input file
     * @param factoryTypes is the factory type list from the input file
     * @param buildings is the building definition list from the input file
     */
    public ProductionDefinition(List<Recipe> recipes,
                                List<FactoryType> factoryTypes,
                                List<BuildingDefinition> buildings) {
        this(recipes, factoryTypes, List.of(), buildings, List.of(), 1);
    }

    /**
     * Creates a production definition with phase-3 build metadata.
     *
     * @param recipes is the recipe list from the input file
     * @param factoryTypes is the factory types available to existing factories
     * @param buildableBuildingTypes is the list of types users may build
     * @param buildings is the building definition list from the input file
     * @param roadCost is the cost of each new road segment
     */
    public ProductionDefinition(List<Recipe> recipes,
                                List<FactoryType> factoryTypes,
                                List<BuildableBuildingType> buildableBuildingTypes,
                                List<BuildingDefinition> buildings,
                                List<CostItem> roadCost) {
        this(recipes, factoryTypes, buildableBuildingTypes, buildings, roadCost, 1);
    }

    public ProductionDefinition(List<Recipe> recipes,
                                List<FactoryType> factoryTypes,
                                List<BuildableBuildingType> buildableBuildingTypes,
                                List<BuildingDefinition> buildings,
                                List<CostItem> roadCost,
                                int constructionRobots) {
        this.recipes = recipes;
        this.factoryTypes = factoryTypes;
        this.buildableBuildingTypes = buildableBuildingTypes;
        this.buildings = buildings;
        this.roadCost = roadCost;
        this.constructionRobots = constructionRobots;
    }

    /**
     * Gets the recipe list.
     *
     * @return the recipes
     */
    public List<Recipe> getRecipes() {
        return recipes;
    }

    /**
     * Gets the factory type list.
     *
     * @return the factory types
     */
    public List<FactoryType> getFactoryTypes() {
        return factoryTypes;
    }

    /**
     * Gets the building types users may construct at runtime.
     *
     * @return the buildable building types
     */
    public List<BuildableBuildingType> getBuildableBuildingTypes() {
        return buildableBuildingTypes;
    }

    /**
     * Gets the resource cost for one new road segment.
     *
     * @return the road cost list
     */
    public List<CostItem> getRoadCost() {
        return roadCost;
    }

    public int getConstructionRobots() {
        return constructionRobots;
    }

  /**
 * Builds a mapping from recipe output name to Recipe object.
 * This allows fast lookup of recipes during simulation.
 *
 * @return a map from output name to Recipe
 */
  public Map<String, Recipe> buildRecipeRegistry() {
    Map<String, Recipe> map = new HashMap<>();
    for (Recipe r : recipes) {
        map.put(r.getOutput(), r);
    }
    return map;
}
/**
 * Constructs all runtime Building objects from the input definitions.
 * Uses a two-pass approach: first creates buildings without sources,
 * then resolves and assigns source dependencies.
 *
 * @param recipeRegistry mapping from output name to Recipe
 * @return list of constructed buildings
 */
  public List<Building> buildBuildings(Map<String, Recipe> recipeRegistry) {
    Map<String, Building> map = new HashMap<>();

    for (BuildingDefinition bd : buildings) {
        Building b;

        if (bd.isFactory()) {
            FactoryType type = null;
            for (FactoryType ft : factoryTypes) {
                if (ft.getName().equals(bd.getTypeName())) {
                    type = ft;
                    break;
                }
            }

            if (type == null) {
                throw new IllegalArgumentException("FactoryType not found: " + bd.getTypeName());
            }

            b = new Factory(
                bd.getName(),
                type,
                new ArrayList<>(),
                recipeRegistry
            );

        } else if (bd.isMine()) {
            Recipe recipe = recipeRegistry.get(bd.getMineOutput());
            if (recipe == null) {
                throw new IllegalArgumentException("Recipe not found: " + bd.getMineOutput());
            }

            b = new Mine(
                bd.getName(),
                recipe
            );

        } else {
            throw new IllegalArgumentException("Invalid building definition: " + bd.getName());
        }

        map.put(bd.getName(), b);
    }

    for (BuildingDefinition bd : buildings) {
        Building b = map.get(bd.getName());

        List<Building> sources = new ArrayList<>();
        for (String srcName : bd.getSources()) {
            Building src = map.get(srcName);
            if (src == null) {
                throw new IllegalArgumentException("Unknown source: " + srcName);
            }
            sources.add(src);
        }

        b.setSources(sources);
    }

    return new ArrayList<>(map.values());
}
 

    /**
     * Gets the building definition list.
     *
     * @return the buildings
     */
    public List<BuildingDefinition> getBuildings() {
        return buildings;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        ProductionDefinition other = (ProductionDefinition) obj;
        return Objects.equals(recipes, other.recipes)
                && Objects.equals(factoryTypes, other.factoryTypes)
                && Objects.equals(buildableBuildingTypes, other.buildableBuildingTypes)
                && Objects.equals(roadCost, other.roadCost)
                && constructionRobots == other.constructionRobots
                && Objects.equals(buildings, other.buildings);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipes, factoryTypes, buildableBuildingTypes,
                buildings, roadCost, constructionRobots);
    }

    @Override
    public String toString() {
        return "ProductionDefinition{"
                + "recipes=" + recipes
                + ", factoryTypes=" + factoryTypes
                + ", buildableBuildingTypes=" + buildableBuildingTypes
                + ", buildings=" + buildings
                + ", roadCost=" + roadCost
                + ", constructionRobots=" + constructionRobots
                + '}';
    }
}
