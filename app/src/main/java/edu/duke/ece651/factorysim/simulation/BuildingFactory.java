package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates runtime {@link Building} instances from {@link BuildableBuildingType}
 * definitions and manages the registry of buildable types.
 *
 * <p>Owns the mapping from type name to {@link BuildableBuildingType} and the
 * recipe registry needed to wire up newly created buildings.
 */
class BuildingFactory {

    private final Map<String, BuildableBuildingType> types;
    private final Map<String, Recipe> recipeRegistry;

    BuildingFactory(List<BuildableBuildingType> types, Map<String, Recipe> recipeRegistry) {
        this.types = buildRegistry(types);
        this.recipeRegistry = recipeRegistry;
    }

    /**
     * Returns the {@link BuildableBuildingType} for {@code typeName}, or
     * {@code null} if no such type is registered.
     */
    BuildableBuildingType getType(String typeName) {
        return types.get(typeName);
    }

    /** Returns all registered buildable types in registration order. */
    List<BuildableBuildingType> getAllTypes() {
        return new ArrayList<>(types.values());
    }

    /**
     * Instantiates the correct {@link Building} subclass for {@code type}.
     *
     * @param name the building name
     * @param type a non-null registered type
     */
    Building create(String name, BuildableBuildingType type) {
        if (type.isMine()) {
            return new Mine(name, recipeRegistry.get(type.getMineOutput()));
        }
        if (type.isStorage()) {
            return new Storage(name, type.getStores(), type.getCapacity(),
                    type.getPriority(), new ArrayList<>());
        }
        FactoryType factoryType = new FactoryType(type.getName(), type.getRecipeNames());
        return new Factory(name, factoryType, new ArrayList<>(), recipeRegistry);
    }

    /**
     * Converts a list of {@link CostItem}s into a merged {@code Map<item, count>},
     * summing counts for duplicate items.
     */
    Map<String, Integer> toCostMap(List<CostItem> costs) {
        Map<String, Integer> costMap = new LinkedHashMap<>();
        for (CostItem cost : costs) {
            costMap.merge(cost.getItem(), cost.getCount(), (a, b) -> a + b);
        }
        return costMap;
    }

    private Map<String, BuildableBuildingType> buildRegistry(List<BuildableBuildingType> list) {
        Map<String, BuildableBuildingType> registry = new LinkedHashMap<>();
        for (BuildableBuildingType t : list) {
            registry.put(t.getName(), t);
        }
        return registry;
    }
}
