package edu.duke.ece651.factorysim.io;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads a JSON input file into a production definition.
 */
public class JsonConfigLoader {
    private final ObjectMapper objectMapper;
    private final InputValidator inputValidator;
    private final LegacyBuildingPlacer legacyBuildingPlacer;
    private final SimulationAssembler simulationAssembler;

    /**
     * Creates a JSON config loader.
     */
    public JsonConfigLoader() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.inputValidator = new InputValidator();
        this.legacyBuildingPlacer = new LegacyBuildingPlacer();
        this.simulationAssembler = new SimulationAssembler();
    }

    /**
     * Loads a JSON file and converts it into a production definition.
     *
     * @param filePath is the path to the input JSON file
     * @return the parsed production definition
     * @throws IOException if the file cannot be read
     */
    public ProductionDefinition load(String filePath) throws IOException {
        RawProductionDefinition rawDefinition =
                objectMapper.readValue(new File(filePath), RawProductionDefinition.class);
        ProductionDefinition definition = toProductionDefinition(rawDefinition);
        inputValidator.validate(definition);
        return definition;
    }

    /**
     * Loads a JSON file and converts it into a runnable production simulation.
     *
     * @param filePath is the path to the input JSON file
     * @param out is the output stream used by the simulation
     * @return the parsed simulation
     * @throws IOException if the file cannot be read
     */
    public ProductionSimulation loadSimulation(String filePath, PrintStream out) throws IOException {
        ProductionDefinition definition = load(filePath);
        return simulationAssembler.assemble(definition, out);
    }

    /**
     * Converts the raw Jackson-mapped input into a production definition.
     *
     * @param rawDefinition is the raw top-level input object
     * @return the parsed production definition
     */
    private ProductionDefinition toProductionDefinition(RawProductionDefinition rawDefinition) {
        requireNotNull(rawDefinition, "input");
        List<BuildingDefinition> buildings = legacyBuildingPlacer.apply(toBuildings(rawDefinition.buildings));
        List<CostItem> roadCost = toCostItems(rawDefinition.roadCost);
        return new ProductionDefinition(
                toRecipes(rawDefinition.recipes),
                toFactoryTypes(rawDefinition.types),
                toBuildableBuildingTypes(rawDefinition.types),
                buildings,
                roadCost,
                rawDefinition.constructionRobots == null ? 1 : rawDefinition.constructionRobots);
    }

    /**
     * Converts raw recipe entries into parsed recipe objects.
     *
     * @param rawRecipes is the raw recipe list from Jackson
     * @return parsed recipes
     */
    private List<Recipe> toRecipes(List<RawRecipe> rawRecipes) {
        requireNotNull(rawRecipes, "recipes");
        List<Recipe> recipes = new ArrayList<>();
        for (RawRecipe rawRecipe : rawRecipes) {
            requireNotNull(rawRecipe, "recipe");
            requireNotNull(rawRecipe.output, "recipes.output");
            requireNotNull(rawRecipe.ingredients, "recipes.ingredients");
            requireNotNull(rawRecipe.latency, "recipes.latency");
            recipes.add(new Recipe(
                    rawRecipe.output,
                    new LinkedHashMap<>(rawRecipe.ingredients),
                    rawRecipe.latency));
        }
        return recipes;
    }

    /**
     * Converts raw factory-type entries into parsed factory-type objects.
     *
     * @param rawFactoryTypes is the raw factory-type list from Jackson
     * @return parsed factory types
     */
    private List<FactoryType> toFactoryTypes(List<RawFactoryType> rawFactoryTypes) {
        requireNotNull(rawFactoryTypes, "types");
        List<FactoryType> factoryTypes = new ArrayList<>();
        for (RawFactoryType rawFactoryType : rawFactoryTypes) {
            requireNotNull(rawFactoryType, "type");
            requireNotNull(rawFactoryType.name, "types.name");
            String kind = rawFactoryType.type == null
                    ? BuildableBuildingType.FACTORY
                    : rawFactoryType.type;
            if (!BuildableBuildingType.FACTORY.equals(kind)) {
                continue;
            }
            List<String> recipes = rawFactoryType.recipes;
            if (recipes == null && rawFactoryType.info != null) {
                recipes = rawFactoryType.info.recipes;
            }
            requireNotNull(recipes, "types.recipes");
            factoryTypes.add(new FactoryType(rawFactoryType.name, new ArrayList<>(recipes)));
        }
        return factoryTypes;
    }

    /**
     * Converts raw type entries into runtime-buildable building type metadata.
     *
     * @param rawFactoryTypes is the raw type list from Jackson
     * @return buildable building type definitions
     */
    private List<BuildableBuildingType> toBuildableBuildingTypes(List<RawFactoryType> rawFactoryTypes) {
        requireNotNull(rawFactoryTypes, "types");
        List<BuildableBuildingType> buildableTypes = new ArrayList<>();
        for (RawFactoryType rawType : rawFactoryTypes) {
            requireNotNull(rawType, "type");
            requireNotNull(rawType.name, "types.name");
            String kind = rawType.type == null ? BuildableBuildingType.FACTORY : rawType.type;
            RawTypeInfo info = rawType.info == null ? new RawTypeInfo() : rawType.info;
            List<String> recipes = rawType.recipes != null ? rawType.recipes : info.recipes;
            if (recipes == null) {
                recipes = new ArrayList<>();
            }
            buildableTypes.add(new BuildableBuildingType(
                    rawType.name,
                    kind,
                    new ArrayList<>(recipes),
                    info.mine,
                    info.stores,
                    info.capacity,
                    info.priority,
                    toCostItems(rawType.cost)));
        }
        return buildableTypes;
    }

    private List<CostItem> toCostItems(List<RawCostItem> rawCostItems) {
        List<CostItem> costItems = new ArrayList<>();
        if (rawCostItems == null) {
            return costItems;
        }
        for (RawCostItem rawCostItem : rawCostItems) {
            requireNotNull(rawCostItem, "cost item");
            requireNotNull(rawCostItem.item, "cost.item");
            requireNotNull(rawCostItem.count, "cost.count");
            costItems.add(new CostItem(rawCostItem.item, rawCostItem.count));
        }
        return costItems;
    }

    /**
     * Converts raw building entries into parsed building definition objects.
     *
     * @param rawBuildings is the raw building list from Jackson
     * @return parsed building definitions
     */
    private List<BuildingDefinition> toBuildings(List<RawBuildingDefinition> rawBuildings) {
        requireNotNull(rawBuildings, "buildings");
        List<BuildingDefinition> buildings = new ArrayList<>();
        for (RawBuildingDefinition rawBuilding : rawBuildings) {
            requireNotNull(rawBuilding, "building");
            requireNotNull(rawBuilding.name, "buildings.name");
            List<String> sources = rawBuilding.sources == null
                    ? new ArrayList<>()
                    : new ArrayList<>(rawBuilding.sources);
            buildings.add(new BuildingDefinition(
                    rawBuilding.name,
                    rawBuilding.type,
                    rawBuilding.mine,
                    rawBuilding.stores,
                    rawBuilding.capacity,
                    rawBuilding.priority,
                    rawBuilding.x,
                    rawBuilding.y,
                    sources));
        }
        return buildings;
    }

    /**
     * Checks that a required field value is not null.
     *
     * @param value is the value to check
     * @param fieldName is the field name used in the error message
     */
    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
    }

    private static class RawProductionDefinition {
        public List<RawRecipe> recipes;
        public List<RawFactoryType> types;
        public List<RawBuildingDefinition> buildings;
        public List<RawCostItem> roadCost;
        public Integer constructionRobots;
    }

    private static class RawRecipe {
        public String output;
        public Map<String, Integer> ingredients;
        public Integer latency;
    }

    private static class RawFactoryType {
        public String name;
        public String type;
        public List<String> recipes;
        public RawTypeInfo info;
        public List<RawCostItem> cost;
    }

    private static class RawTypeInfo {
        public List<String> recipes;
        public String mine;
        public String stores;
        public Integer capacity;
        public Double priority;
    }

    private static class RawCostItem {
        public String item;
        public Integer count;
    }

    private static class RawBuildingDefinition {
        public String name;
        public String type;
        public String mine;
        public String stores;
        public Integer capacity;
        public Double priority;
        public Integer x;
        public Integer y;
        public List<String> sources;
    }
}
