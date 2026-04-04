package edu.duke.ece651.factorysim.io;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Storage;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads a JSON input file into a production definition.
 */
public class JsonConfigLoader {
    private final ObjectMapper objectMapper;
    private final InputValidator inputValidator;

    /**
     * Creates a JSON config loader.
     */
    public JsonConfigLoader() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.inputValidator = new InputValidator();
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
        return toSimulation(definition, out);
    }

    /**
     * Converts the raw Jackson-mapped input into a production definition.
     *
     * @param rawDefinition is the raw top-level input object
     * @return the parsed production definition
     */
    private ProductionDefinition toProductionDefinition(RawProductionDefinition rawDefinition) {
        requireNotNull(rawDefinition, "input");
        List<BuildingDefinition> buildings = applyLegacyPlacement(toBuildings(rawDefinition.buildings));
        return new ProductionDefinition(
                toRecipes(rawDefinition.recipes),
                toFactoryTypes(rawDefinition.types),
                buildings);
    }

    /**
     * Converts a parsed production definition into runtime simulation objects.
     *
     * @param definition is the parsed production definition
     * @param out is the output stream used by the simulation
     * @return a runnable production simulation
     */
    private ProductionSimulation toSimulation(ProductionDefinition definition, PrintStream out) {
        requireNotNull(definition, "definition");
        requireNotNull(out, "out");

        Map<String, Recipe> recipeRegistry = buildRecipeRegistry(definition.getRecipes());
        Map<String, FactoryType> factoryTypeRegistry =
                buildFactoryTypeRegistry(definition.getFactoryTypes());
        Map<String, Building> buildingRegistry = new LinkedHashMap<>();
        List<Building> buildings = buildBuildings(definition.getBuildings(),
                recipeRegistry, factoryTypeRegistry, buildingRegistry);
        connectSources(definition.getBuildings(), buildingRegistry);
        return new ProductionSimulation(buildings, recipeRegistry, out);
    }

    /**
     * Builds a recipe registry keyed by recipe output name.
     *
     * @param recipes is the recipe list from the input
     * @return the recipe registry
     */
    private Map<String, Recipe> buildRecipeRegistry(List<Recipe> recipes) {
        requireNotNull(recipes, "recipes");
        Map<String, Recipe> recipeRegistry = new LinkedHashMap<>();
        for (Recipe recipe : recipes) {
            requireNotNull(recipe, "recipe");
            recipeRegistry.put(recipe.getOutput(), recipe);
        }
        return recipeRegistry;
    }

    /**
     * Builds a factory-type registry keyed by type name.
     *
     * @param factoryTypes is the factory type list from the input
     * @return the factory-type registry
     */
    private Map<String, FactoryType> buildFactoryTypeRegistry(List<FactoryType> factoryTypes) {
        requireNotNull(factoryTypes, "factoryTypes");
        Map<String, FactoryType> factoryTypeRegistry = new LinkedHashMap<>();
        for (FactoryType factoryType : factoryTypes) {
            requireNotNull(factoryType, "factoryType");
            factoryTypeRegistry.put(factoryType.getName(), factoryType);
        }
        return factoryTypeRegistry;
    }

    /**
     * Creates all runtime buildings in input-file order without wiring sources yet.
     *
     * @param buildingDefinitions is the parsed building definition list
     * @param recipeRegistry is the recipe registry
     * @param factoryTypeRegistry is the factory-type registry
     * @param buildingRegistry stores runtime buildings by name
     * @return runtime buildings in input-file order
     */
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

    /**
     * Creates one runtime building from one parsed building definition.
     *
     * @param definition is the parsed building definition
     * @param recipeRegistry is the recipe registry
     * @param factoryTypeRegistry is the factory-type registry
     * @return the created runtime building
     */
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

    /**
     * Connects runtime buildings to their source buildings using source names.
     *
     * @param buildingDefinitions is the parsed building definition list
     * @param buildingRegistry stores runtime buildings by name
     */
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
            requireNotNull(rawFactoryType.recipes, "types.recipes");
            factoryTypes.add(new FactoryType(rawFactoryType.name, new ArrayList<>(rawFactoryType.recipes)));
        }
        return factoryTypes;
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
     * Assigns coordinates to buildings that omit them to support legacy inputs.
     *
     * @param buildings is the parsed building definition list
     * @return building definitions with coordinates filled in
     */
    private List<BuildingDefinition> applyLegacyPlacement(List<BuildingDefinition> buildings) {
        requireNotNull(buildings, "buildings");
        List<BuildingDefinition> placedBuildings = new ArrayList<>();
        List<BuildingDefinition> anchors = new ArrayList<>();

        for (BuildingDefinition building : buildings) {
            requireNotNull(building, "building");
            if (building.hasLocation()) {
                anchors.add(building);
            }
        }

        for (BuildingDefinition building : buildings) {
            if (building.hasLocation()) {
                placedBuildings.add(building);
                continue;
            }

            int[] location = findLegacyLocation(anchors);
            BuildingDefinition placed = withLocation(building, location[0], location[1]);
            placedBuildings.add(placed);
            anchors.add(placed);
        }
        return placedBuildings;
    }

    /**
     * Finds one valid location for a legacy building.
     *
     * @param placedBuildings is the current list of buildings that already have locations
     * @return the chosen x and y coordinates
     */
    int[] findLegacyLocation(List<BuildingDefinition> placedBuildings) {
        if (placedBuildings.isEmpty()) {
            return new int[]{0, 0};
        }

        for (int[] candidate : generateCandidateLocations(placedBuildings)) {
            if (isValidLegacyLocation(candidate[0], candidate[1], placedBuildings)) {
                return candidate;
            }
        }

        BuildingDefinition anchor = findTopRightBuilding(placedBuildings);
        return new int[]{anchor.getX() + 10, anchor.getY() + 10};
    }

    /**
     * Generates candidate locations around already placed buildings.
     *
     * @param placedBuildings is the current list of buildings that already have locations
     * @return candidate coordinate pairs
     */
    List<int[]> generateCandidateLocations(List<BuildingDefinition> placedBuildings) {
        Set<String> seen = new LinkedHashSet<>();
        List<int[]> candidates = new ArrayList<>();

        for (BuildingDefinition anchor : placedBuildings) {
            for (int dx = 5; dx <= 10; dx++) {
                for (int dy = 5; dy <= 10; dy++) {
                    addCandidate(candidates, seen, anchor.getX() + dx, anchor.getY() + dy);
                    addCandidate(candidates, seen, anchor.getX() + dx, anchor.getY() - dy);
                    addCandidate(candidates, seen, anchor.getX() - dx, anchor.getY() + dy);
                    addCandidate(candidates, seen, anchor.getX() - dx, anchor.getY() - dy);
                }
            }
        }

        return candidates;
    }

    /**
     * Adds a candidate location if it has not been generated before.
     *
     * @param candidates stores candidate coordinate pairs
     * @param seen stores the coordinate keys already generated
     * @param x is the x coordinate
     * @param y is the y coordinate
     */
    private void addCandidate(List<int[]> candidates, Set<String> seen, int x, int y) {
        String key = x + "," + y;
        if (seen.add(key)) {
            candidates.add(new int[]{x, y});
        }
    }

    /**
     * Checks whether one legacy placement candidate satisfies the project rules.
     *
     * @param x is the candidate x coordinate
     * @param y is the candidate y coordinate
     * @param placedBuildings is the current list of buildings that already have locations
     * @return true if the candidate is valid
     */
    private boolean isValidLegacyLocation(int x, int y, List<BuildingDefinition> placedBuildings) {
        boolean nearOneBuilding = false;
        for (BuildingDefinition placed : placedBuildings) {
            int dx = Math.abs(x - placed.getX());
            int dy = Math.abs(y - placed.getY());

            if (dx < 5 || dy < 5) {
                return false;
            }
            if (dx <= 10 && dy <= 10) {
                nearOneBuilding = true;
            }
        }
        return nearOneBuilding;
    }

    /**
     * Finds the placed building with the greatest x coordinate and then greatest y coordinate.
     *
     * @param placedBuildings is the current list of buildings that already have locations
     * @return the building at the top-right edge of the placed set
     */
    private BuildingDefinition findTopRightBuilding(List<BuildingDefinition> placedBuildings) {
        BuildingDefinition best = placedBuildings.get(0);
        for (BuildingDefinition building : placedBuildings) {
            if (building.getX() > best.getX()
                    || (building.getX().equals(best.getX()) && building.getY() > best.getY())) {
                best = building;
            }
        }
        return best;
    }

    /**
     * Returns a copy of a building definition with explicit coordinates.
     *
     * @param building is the original building definition
     * @param x is the assigned x coordinate
     * @param y is the assigned y coordinate
     * @return the building definition with coordinates
     */
    private BuildingDefinition withLocation(BuildingDefinition building, int x, int y) {
        return new BuildingDefinition(
                building.getName(),
                building.getTypeName(),
                building.getMineOutput(),
                building.getStores(),
                building.getCapacity(),
                building.getPriority(),
                x,
                y,
                building.getSources());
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
    }

    private static class RawRecipe {
        public String output;
        public Map<String, Integer> ingredients;
        public Integer latency;
    }

    private static class RawFactoryType {
        public String name;
        public List<String> recipes;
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
