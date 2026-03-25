package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
