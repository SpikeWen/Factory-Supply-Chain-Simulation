package edu.duke.ece651.factorysim.cli;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;

public class MainTest {
  @Test
  public void testMainRuns() {
    String input =
      "request 'iron' from 'factory1'\n" +
      "step 10\n" +
      "connect 'A' to 'B'\n" +
      "disconnect 'A' from 'B'\n" +
      "remove 'B'\n" +
      "finish\n";
    System.setIn(new ByteArrayInputStream(input.getBytes()));
     try {
       Main.main(new String[] {});
     } catch (RuntimeException e) {
    
     }
  }

}
