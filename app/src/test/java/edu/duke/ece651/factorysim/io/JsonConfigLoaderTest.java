package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Storage;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonConfigLoaderTest {
    @TempDir
    Path tempDir;

    static class EmptyCandidateLoader extends JsonConfigLoader {
        @Override
        List<int[]> generateCandidateLocations(List<edu.duke.ece651.factorysim.model.BuildingDefinition> placedBuildings) {
            return List.of();
        }
    }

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
                + "      \"sources\" : [\"Bolt Factory 1\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"Bolt Factory 1\",\n"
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
    void test_load_legacyPlacementAllOmittedStartsAtOrigin() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : [\n"
                + "    {\n"
                + "      \"name\" : \"W\",\n"
                + "      \"mine\" : \"wood\",\n"
                + "      \"sources\" : []\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"M\",\n"
                + "      \"mine\" : \"metal\",\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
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
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(0, definition.getBuildings().get(0).getX());
        assertEquals(0, definition.getBuildings().get(0).getY());
        assertTrue(definition.getBuildings().get(1).hasLocation());
        assertTrue(Math.abs(definition.getBuildings().get(1).getX()
                - definition.getBuildings().get(0).getX()) >= 5);
        assertTrue(Math.abs(definition.getBuildings().get(1).getY()
                - definition.getBuildings().get(0).getY()) >= 5);
        assertTrue(Math.abs(definition.getBuildings().get(1).getX()
                - definition.getBuildings().get(0).getX()) <= 10);
        assertTrue(Math.abs(definition.getBuildings().get(1).getY()
                - definition.getBuildings().get(0).getY()) <= 10);
    }

    @Test
    void test_load_legacyPlacementRespectsExplicitCoordinates() throws IOException {
        Path jsonFile = writeJson(
                "{\n"
                + "  \"types\" : [],\n"
                + "  \"buildings\" : [\n"
                + "    {\n"
                + "      \"name\" : \"W\",\n"
                + "      \"mine\" : \"wood\",\n"
                + "      \"x\" : 10,\n"
                + "      \"y\" : 10,\n"
                + "      \"sources\" : []\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"M\",\n"
                + "      \"mine\" : \"metal\",\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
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
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());

        assertEquals(10, definition.getBuildings().get(0).getX());
        assertEquals(10, definition.getBuildings().get(0).getY());
        assertTrue(definition.getBuildings().get(1).hasLocation());
        assertTrue(Math.abs(definition.getBuildings().get(1).getX() - 10) >= 5);
        assertTrue(Math.abs(definition.getBuildings().get(1).getY() - 10) >= 5);
        assertTrue(Math.abs(definition.getBuildings().get(1).getX() - 10) <= 10);
        assertTrue(Math.abs(definition.getBuildings().get(1).getY() - 10) <= 10);
    }

    @Test
    void test_findLegacyLocation_fallsBackToTopRight() {
        EmptyCandidateLoader loader = new EmptyCandidateLoader();
        List<edu.duke.ece651.factorysim.model.BuildingDefinition> placedBuildings = List.of(
                new edu.duke.ece651.factorysim.model.BuildingDefinition(
                        "A", null, "wood", null, null, null, 4, 3, List.of()),
                new edu.duke.ece651.factorysim.model.BuildingDefinition(
                        "B", null, "metal", null, null, null, 10, 8, List.of())
        );

        int[] location = loader.findLegacyLocation(placedBuildings);

        assertEquals(20, location[0]);
        assertEquals(18, location[1]);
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
    void test_loadSimulation() throws IOException {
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
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"W\",\n"
                + "      \"mine\" : \"wood\",\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"door\",\n"
                + "      \"ingredients\" : {\n"
                + "        \"wood\" : 1\n"
                + "      },\n"
                + "      \"latency\" : 2\n"
                + "    },\n"
                + "    {\n"
                + "      \"output\" : \"wood\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 1\n"
                + "    }\n"
                + "  ]\n"
                + "}\n");

        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBuf);
        ProductionSimulation simulation =
                new JsonConfigLoader().loadSimulation(jsonFile.toString(), out);

        assertNotNull(simulation);
        simulation.request("door", "D");
        simulation.finish();
        assertTrue(outBuf.toString().contains("[order complete]"));
        assertTrue(outBuf.toString().contains("door"));
    }

    @Test
    void test_loadSimulation_appliesRuntimeLocations() throws IOException {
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
                + "      \"x\" : 10,\n"
                + "      \"y\" : 8,\n"
                + "      \"sources\" : [\"W\"]\n"
                + "    },\n"
                + "    {\n"
                + "      \"name\" : \"W\",\n"
                + "      \"mine\" : \"wood\",\n"
                + "      \"sources\" : []\n"
                + "    }\n"
                + "  ],\n"
                + "  \"recipes\" : [\n"
                + "    {\n"
                + "      \"output\" : \"door\",\n"
                + "      \"ingredients\" : {\n"
                + "        \"wood\" : 1\n"
                + "      },\n"
                + "      \"latency\" : 2\n"
                + "    },\n"
                + "    {\n"
                + "      \"output\" : \"wood\",\n"
                + "      \"ingredients\" : {},\n"
                + "      \"latency\" : 1\n"
                + "    }\n"
                + "  ]\n"
                + "}\n");

        ProductionDefinition definition = new JsonConfigLoader().load(jsonFile.toString());
        ProductionSimulation simulation =
                new JsonConfigLoader().loadSimulation(jsonFile.toString(), new PrintStream(new ByteArrayOutputStream()));

        List<Building> buildings = simulation.getBuildings();
        assertEquals(2, buildings.size());
        assertEquals("D", buildings.get(0).getName());
        assertEquals(definition.getBuildings().get(0).getX(), buildings.get(0).getX());
        assertEquals(definition.getBuildings().get(0).getY(), buildings.get(0).getY());

        assertEquals("W", buildings.get(1).getName());
        assertEquals(definition.getBuildings().get(1).getX(), buildings.get(1).getX());
        assertEquals(definition.getBuildings().get(1).getY(), buildings.get(1).getY());
    }

    @Test
    void test_loadSimulation_createsRuntimeStorage() throws IOException {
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

        ProductionSimulation simulation =
                new JsonConfigLoader().loadSimulation(jsonFile.toString(), new PrintStream(new ByteArrayOutputStream()));

        List<Building> buildings = simulation.getBuildings();
        assertEquals(2, buildings.size());
        assertTrue(buildings.get(0) instanceof Storage);

        Storage storage = (Storage) buildings.get(0);
        assertEquals("Bolt Storage", storage.getName());
        assertEquals("bolt", storage.getStoredItem());
        assertEquals(100, storage.getCapacity());
        assertEquals(1.7, storage.getPriority());
        assertEquals(4, storage.getX());
        assertEquals(3, storage.getY());
        assertEquals(1, storage.getSources().size());
        assertEquals("Bolt Mine", storage.getSources().get(0).getName());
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
                () -> new JsonConfigLoader().loadSimulation(jsonFile.toString(), System.out));
        assertEquals("Unknown source building: W", exception.getMessage());
    }

    private Path writeJson(String content) throws IOException {
        Path jsonFile = tempDir.resolve("input.json");
        Files.writeString(jsonFile, content);
        return jsonFile;
    }
}
