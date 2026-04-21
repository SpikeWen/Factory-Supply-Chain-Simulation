package edu.duke.ece651.factorysim;

import static org.junit.jupiter.api.Assertions.*;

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
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> App.main(new String[]{}));

        assertEquals("Expected one argument: input JSON file path", exception.getMessage());
    }

    @Test
    void test_main_validArgs() throws Exception {
        URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
        assertNotNull(resource);

        Path inputFile = Path.of(resource.toURI());

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        java.io.InputStream originalIn = System.in;

        System.setOut(new PrintStream(outContent));
        System.setIn(new ByteArrayInputStream(
                ("request 'door' from 'D'\n" +
                 "step 20\n" +
                 "finish\n").getBytes()));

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
    void test_main_withNoWindowFlag() throws Exception {
        URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
        assertNotNull(resource);

        Path inputFile = Path.of(resource.toURI());

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        java.io.InputStream originalIn = System.in;

        System.setOut(new PrintStream(outContent));
        System.setIn(new ByteArrayInputStream(
                ("request 'door' from 'D'\nfinish\n").getBytes()));

        try {
            App.main(new String[]{"-nw", inputFile.toString()});
        } finally {
            System.setOut(originalOut);
            System.setIn(originalIn);
        }

        String output = outContent.toString();
        assertTrue(output.contains("door"));
    }

    @Test
    void testMainThrowsOtherException() {
        final boolean[] requestCalled = {false};
        final boolean[] stepCalled = {false};

        Simulation sim = new Simulation() {
            @Override
            public void request(String item, String buildingName) {
                requestCalled[0] = true;
            }

            @Override
            public void step(int n) {
                stepCalled[0] = true;
            }

            @Override
            public void finish() {
                throw new RuntimeException("other error");
            }

            @Override
            public int getCurrentCycle() {
                return 0;
            }

            @Override
            public void connect(String src, String dst) {
            }

            @Override
            public void disconnect(String src, String dst) {
            }

            @Override
            public void removeBuilding(String name) {
            }
        };

        String input = "request 'iron' from 'M'\nstep 1\nfinish\n";

        java.io.InputStream originalIn = System.in;
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        try {
            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> App.runApp(sim));

            assertEquals("other error", exception.getMessage());
            assertTrue(requestCalled[0]);
            assertTrue(stepCalled[0]);
        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    void testRunAppSwallowsSimulationFinishedException() {
        Simulation sim = new Simulation() {
            @Override
            public void request(String item, String buildingName) {
            }

            @Override
            public void step(int n) {
            }

            @Override
            public void finish() {
                throw new RuntimeException("Simulation finished");
            }

            @Override
            public int getCurrentCycle() {
                return 0;
            }

            @Override
            public void connect(String src, String dst) {
            }

            @Override
            public void disconnect(String src, String dst) {
            }

            @Override
            public void removeBuilding(String name) {
            }
        };

        java.io.InputStream originalIn = System.in;
        System.setIn(new ByteArrayInputStream("finish\n".getBytes()));
        try {
            assertDoesNotThrow(() -> App.runApp(sim));
        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    void test_main_nwMissingArg() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> App.main(new String[] { "-nw" }));

        assertEquals("Expected one argument: input JSON file path", exception.getMessage());
    }

  
}
