package edu.duke.ece651.factorysim.cli;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

public class CommandProcessorTest {
  @Test
  public void testExecute() {
    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("request iron factory1");

    String output = out.toString();
    assertTrue(output.contains("Command received: request iron factory1"));
  }

  @Test
  public void testRun() {
    String input = "request iron factory1\n";
    Scanner scanner = new Scanner(input);

    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.run(scanner);

    String output = out.toString();
    assertTrue(output.contains("Command received: request iron factory1"));
  }


}
