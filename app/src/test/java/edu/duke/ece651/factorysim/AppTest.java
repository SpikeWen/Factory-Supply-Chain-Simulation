package edu.duke.ece651.factorysim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class AppTest {
    @Test
    void test_main_invalidArgs() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> App.main(new String[]{}));
        assertEquals("Expected one argument: input JSON file path", exception.getMessage());
    }

    @Test
    void test_main_validArgs() throws Exception {
        URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
        assertTrue(resource != null, "doors1.json not found in test resources");

        Path inputFile = Path.of(resource.toURI());

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outContent));

        try {
            App.main(new String[]{inputFile.toString()});
        }
        finally {
            System.setOut(originalOut);
        }

        String output = outContent.toString();
        assertTrue(output.contains("ProductionDefinition{"));
        assertTrue(output.contains("Recipe{output='door'"));
        assertTrue(output.contains("FactoryType{name='door'"));
        assertTrue(output.contains("BuildingDefinition{name='D'"));
    }
}
