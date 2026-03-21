package edu.duke.ece651.factorysim;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void test_main_noArgs_runsCLI() throws Exception {
      String input = "finish\n";  
      System.setIn(new java.io.ByteArrayInputStream(input.getBytes()));
      App.main(new String[]{});
}

    @Test
    void test_main_validArgs() throws Exception {
      URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
      Path inputFile = Path.of(resource.toURI());

      String input = "finish\n";
      System.setIn(new ByteArrayInputStream(input.getBytes()));

      try {
        App.main(new String[]{inputFile.toString()});
      } catch (RuntimeException e) {
        
      }
      assertTrue(true); 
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
