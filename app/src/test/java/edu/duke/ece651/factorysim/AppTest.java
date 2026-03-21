package edu.duke.ece651.factorysim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.simulation.Simulation;

class AppTest {

    @Test
    void test_main_invalidArgs() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> App.main(new String[]{}));
        assertEquals("Expected one argument: input JSON file path", exception.getMessage());
    }

    @Test
    void test_main_validArgs() throws Exception {
        URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
        Path inputFile = Path.of(resource.toURI());

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        java.io.InputStream originalIn = System.in;

        System.setOut(new PrintStream(outContent));
        System.setIn(new ByteArrayInputStream("request 'door' from 'D'\nstep 20\nfinish\n".getBytes()));

        try {
            App.main(new String[]{inputFile.toString()});
        } finally {
            System.setOut(originalOut);
            System.setIn(originalIn);
        }

        String output = outContent.toString();
        assertTrue(output.contains("0>"));
        assertTrue(output.contains("[order complete]"));
        assertTrue(output.contains("door"));
        assertTrue(output.contains("Simulation completed"));
    }

    @Test
    public void testMainThrowsOtherException() {
        Simulation sim = new Simulation() {
            @Override
            public void request(String item, String buildingName) {}

            @Override
            public void step(int n) {}

            @Override
            public void finish() {
                throw new RuntimeException("other error");
            }

            @Override
            public int getCurrentCycle() {
                return 0;
            }
        };

        String input = "finish\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        try {
            App.runApp(sim);
        } catch (RuntimeException e) {
            assertEquals("other error", e.getMessage());
        }
    }
}
