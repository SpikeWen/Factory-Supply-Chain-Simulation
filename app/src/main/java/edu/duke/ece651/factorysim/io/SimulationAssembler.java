package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Storage;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds runtime simulation objects from parsed definitions.
 */
public class SimulationAssembler {

    /**
     * Converts a parsed production definition into a runnable simulation.
     *
     * @param definition parsed production definition
     * @param out output stream used by the simulation
     * @return runnable production simulation
     */
    public ProductionSimulation assemble(ProductionDefinition definition, PrintStream out) {
        requireNotNull(definition, "definition");
        requireNotNull(out, "out");

        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(definition.getRecipes());
        Map<String, FactoryType> factoryTypeRegistry =
                buildFactoryTypeRegistry(definition.getFactoryTypes());
        Map<String, Building> buildingRegistry = new LinkedHashMap<>();
        List<Building> buildings = buildBuildings(definition.getBuildings(),
                recipeRegistry, factoryTypeRegistry, buildingRegistry);
        connectSources(definition.getBuildings(), buildingRegistry);
        return new ProductionSimulation(buildings, recipeRegistry,
                definition.getBuildableBuildingTypes(), definition.getRoadCost(),
                definition.getConstructionRobots(), out);
    }

    private Map<String, Recipe> buildRecipeRegistry(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        Map<String, Recipe> recipeRegistry = new LinkedHashMap<>();
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            recipeRegistry.put(recipe.getOutput(), recipe);
        }
        return recipeRegistry;
    }

    private Map<String, FactoryType> buildFactoryTypeRegistry(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Map<String, FactoryType> factoryTypeRegistry = new LinkedHashMap<>();
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            factoryTypeRegistry.put(factoryType.getName(), factoryType);
        }
        return factoryTypeRegistry;
    }

    private List<Building> buildBuildings(List<BuildingDefinition> buildingDefinitions,
            Map<String, Recipe> recipeRegistry,
            Map<String, FactoryType> factoryTypeRegistry,
            Map<String, Building> buildingRegistry) {
        requireNotNull(buildingDefinitions, "buildings");
        List<Building> buildings = new ArrayList<>();
        for (BuildingDefinition definition : buildingDefinitions) {
            requireNotNull(definition, "building");
            Building building = createBuilding(definition, recipeRegistry, factoryTypeRegistry);
            building.setLocation(definition.getX(), definition.getY());
            buildings.add(building);
            buildingRegistry.put(definition.getName(), building);
        }
        return buildings;
    }

    private Building createBuilding(BuildingDefinition definition,
            Map<String, Recipe> recipeRegistry,
            Map<String, FactoryType> factoryTypeRegistry) {
        if (definition.isMine()) {
            Recipe recipe = recipeRegistry.get(definition.getMineOutput());
            return new Mine(definition.getName(), recipe);
        }
        if (definition.isStorage()) {
            return new Storage(definition.getName(),
                    definition.getStores(),
                    definition.getCapacity(),
                    definition.getPriority(),
                    new ArrayList<>());
        }

        FactoryType factoryType = factoryTypeRegistry.get(definition.getTypeName());
        return new Factory(definition.getName(), factoryType, new ArrayList<>(), recipeRegistry);
    }

    private void connectSources(List<BuildingDefinition> buildingDefinitions,
            Map<String, Building> buildingRegistry) {
        for (BuildingDefinition definition : buildingDefinitions) {
            Building building = buildingRegistry.get(definition.getName());
            for (String sourceName : definition.getSources()) {
                Building source = buildingRegistry.get(sourceName);
                building.addSource(source);
            }
        }
    }

    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
    }
}
