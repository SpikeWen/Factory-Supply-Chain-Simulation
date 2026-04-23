package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.ProductionDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonConfigLoaderTest {
    @TempDir
    Path tempDir;

    @Test
    void test_load() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [\n"
                + "    {\n"
                + "      \"name\" : \"door\",\n"
                + "      \"recipes\" : [\"door\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"handle\",\n"
                + "      \"recipes\" : [\"handle\"]\n"
                + "    }\n"
                + "  ],\n"
                + "  \"buildings\" : [\n"
                + "    {\n"
                + "      \"name\" : \"D\",\n"
                + "      \"type\" : \"door\",\n"
                + "      \"sources\" : [\"W\", \"Ha\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"Ha\",\n"
                + "      \"type\" : \"handle\",\n"
                + "      \"sources\" : [\"M\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"W\",\n"
                + "      \"mine\" : \"wood\"\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"M\",\n"
                + "      \"mine\" : \"metal\",\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"door\",\n"
                + "      \"ingredients\" : {\n"
                + "        \"wood\" : 1,\n"
                + "        \"handle\" : 1\n"
                + "      },\n"
                + "      \"latency\" : 12\n"
                + "    },\n"
                + "    {\n"
                + "      \"output\" : \"handle\",\n"
                + "      \"ingredients\" : {\n"
                + "        \"metal\" : 1\n"
                + "      },\n"
                + "      \"latency\" : 5\n"
                + "    },\n"
                + "    {\n"
                + "      \"output\" : \"wood\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 1\n"
                + "    },\n"
                + "    {\n"
                + "      \"output\" : \"metal\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 1\n"
                + "    }\n"
                + "  ],\n"
                + "  \"extraField\" : \"ignored\"\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(4, definition.getRecipes().size());
        assertEquals(2, definition.getFactoryTypes().size());
        assertEquals(4, definition.getBuildings().size());
        assertEquals("door", definition.getRecipes().get(0).getOutput());
        assertEquals(2, definition.getRecipes().get(0).getIngredients().size());
        assertEquals("handle", definition.getFactoryTypes().get(1).getName());
        assertEquals("wood", definition.getBuildings().get(2).getMineOutput());
        assertEquals(0, definition.getBuildings().get(2).getSources().size());
    }

    @Test
    void test_load_storageAndLocationFields() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : [\n"
                + "    {\n"
                + "      \"name\" : \"Bolt Storage\",\n"
                + "      \"stores\" : \"bolt\",\n"
                + "      \"capacity\" : 100,\n"
                + "      \"priority\" : 1.7,\n"
                + "      \"x\" : 4,\n"
                + "      \"y\" : 3,\n"
                + "      \"sources\" : [\"Bolt Mine\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"Bolt Mine\",\n"
                + "      \"mine\" : \"bolt\",\n"
                + "      \"x\" : 10,\n"
                + "      \"y\" : 8,\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"bolt\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 1\n"
                + "    }\n"
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(2, definition.getBuildings().size());
        assertEquals("bolt", definition.getBuildings().get(0).getStores());
        assertEquals(100, definition.getBuildings().get(0).getCapacity());
        assertEquals(1.7, definition.getBuildings().get(0).getPriority());
        assertEquals(4, definition.getBuildings().get(0).getX());
        assertEquals(3, definition.getBuildings().get(0).getY());
        assertTrue(definition.getBuildings().get(0).isStorage());
        assertTrue(definition.getBuildings().get(0).hasLocation());
    }

    @Test
    void test_load_buildableTypesAndRoadCost() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [\n"
                + "    {\n"
                + "      \"name\" : \"DoorFactory\",\n"
                + "      \"type\" : \"factory\",\n"
                + "      \"cost\" : [{\"item\" : \"wood\", \"count\" : 2}],\n"
                + "      \"info\" : {\"recipes\" : [\"door\"]}\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"WoodMine\",\n"
                + "      \"type\" : \"mine\",\n"
                + "      \"info\" : {\"mine\" : \"wood\"}\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"DoorStorage\",\n"
                + "      \"type\" : \"storage\",\n"
                + "      \"info\" : {\"stores\" : \"door\", \"capacity\" : 5, \"priority\" : 1.0}\n"
                + "    }\n"
                + "  ],\n"
                + "  \"roadCost\" : [{\"item\" : \"wood\", \"count\" : 1}],\n"
                + "  \"buildings\" : [\n"
                + "    {\"name\" : \"W\", \"mine\" : \"wood\", \"x\" : 0, \"y\" : 0, \"sources\" : []}\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\"output\" : \"door\", \"ingredients\" : {\"wood\" : 1}, \"latency\" : 2},\n"
                + "    {\"output\" : \"wood\", \"ingredients\" : {}, \"latency\" : 1}\n"
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(1, definition.getFactoryTypes().size());
        assertEquals("DoorFactory", definition.getFactoryTypes().get(0).getName());
        assertEquals(3, definition.getBuildableBuildingTypes().size());
        assertEquals("DoorFactory", definition.getBuildableBuildingTypes().get(0).getName());
        assertEquals(1, definition.getBuildableBuildingTypes().get(0).getCost().size());
        assertEquals("wood", definition.getBuildableBuildingTypes().get(0).getCost().get(0).getItem());
        assertEquals(2, definition.getBuildableBuildingTypes().get(0).getCost().get(0).getCount());
        assertEquals(1, definition.getRoadCost().size());
        assertEquals("wood", definition.getRoadCost().get(0).getItem());
    }

    @Test
    void test_load_constructionRobots() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"constructionRobots\" : 3,\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : [\n"
                + "    {\"name\" : \"W\", \"mine\" : \"wood\", \"x\" : 0, \"y\" : 0, \"sources\" : []}\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\"output\" : \"wood\", \"ingredients\" : {}, \"latency\" : 1}\n"
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(3, definition.getConstructionRobots());
    }

    @Test
    void test_load_missingTopLevelField() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : []\n"
                + "}\n");

        assertThrows(IllegalArgumentException.class,
                () -> new JsonConfigLoader().load(jsonFile.toString()));
    }

    @Test
    void test_load_missingRecipeField() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : [],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"iron\",\n"
                + "      \"latency\" : 1\n"
                + "    }\n"
                + "  ]\n"
                + "}\n");

        assertThrows(IllegalArgumentException.class,
                () -> new JsonConfigLoader().load(jsonFile.toString()));
    }

    @Test
    void test_loadSimulation_unknownSource() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [\n"
                + "    {\n"
                + "      \"name\" : \"door\",\n"
                + "      \"recipes\" : [\"door\"]\n"
                + "    }\n"
                + "  ],\n"
                + "  \"buildings\" : [\n"
                + "    {\n"
                + "      \"name\" : \"D\",\n"
                + "      \"type\" : \"door\",\n"
                + "      \"sources\" : [\"W\"]\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"door\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 2\n"
                + "    }\n"
                + "  ]\n"
                + "}\n");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new JsonConfigLoader().loadSimulation(
                        jsonFile.toString(),
                        new PrintStream(java.io.OutputStream.nullOutputStream())));
        assertEquals("Unknown source building: W", exception.getMessage());
    }

    private Path writeJson(String content) throws IOException {
        Path jsonFile = tempDir.resolve("input.json");
        Files.writeString(jsonFile, content);
        return jsonFile;
    }
}
