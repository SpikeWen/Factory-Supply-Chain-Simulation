package edu.duke.ece651.factorysim.model;

import java.util.List;
import java.util.Objects;

/**
 * Represents the full input definition loaded from a JSON file.
 */
public final class ProductionDefinition {
    private final List<Recipe> recipes;
    private final List<FactoryType> factoryTypes;
    private final List<BuildingDefinition> buildings;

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
        this.recipes = recipes;
        this.factoryTypes = factoryTypes;
        this.buildings = buildings;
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
                && Objects.equals(buildings, other.buildings);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipes, factoryTypes, buildings);
    }

    @Override
    public String toString() {
        return "ProductionDefinition{"
                + "recipes=" + recipes
                + ", factoryTypes=" + factoryTypes
                + ", buildings=" + buildings
                + '}';
    }
}
