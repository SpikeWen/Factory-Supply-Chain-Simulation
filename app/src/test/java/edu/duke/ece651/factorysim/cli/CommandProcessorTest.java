package edu.duke.ece651.factorysim.cli;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

public class CommandProcessorTest {
  @Test
  public void testExecuteRequest() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("request iron factory1");
    assertTrue(out.toString().contains("Request: iron from factory1"));
  }

  @Test
  public void testExecuteStep() {
    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("step 10");

    assertTrue(out.toString().contains("Step command"));
  }

  @Test
  public void testExecuteFinish() {
    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("finish");

    assertTrue(out.toString().contains("Finish command"));
  }

  @Test
  public void testExecuteInvalid() {
    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("hello");

    assertTrue(out.toString().contains("Invalid command"));
  }

  @Test
  public void testExecuteBlankLine() {
    CommandProcessor cp = new CommandProcessor();
    cp.execute("   ");
  }

  @Test
  public void testRun() {
    String input = "finish\n";
    Scanner scanner = new Scanner(input);

    CommandProcessor cp = new CommandProcessor();

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.run(scanner);

    assertTrue(out.toString().contains("Finish command"));
  }

  @Test
  public void testExecuteNull() {
    CommandProcessor cp = new CommandProcessor();
    cp.execute(null);
  }

  @Test
  public void testExecuteEmptyLine() {
    CommandProcessor cp = new CommandProcessor();
    cp.execute("   ");
  }

  @Test
  public void testRequestValid() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("request iron factory1");
    assertTrue(out.toString().contains("Request: iron from factory1"));
  }

  @Test
  public void testRequestInvalid() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("request iron");
    assertTrue(out.toString().contains("Invalid request command"));
  }

  @Test
  public void testStepValid() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("step 10");
    assertTrue(out.toString().contains("Step command: 10"));
  }

  @Test
  public void testFinishInvalid() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("finish extra");
    assertTrue(out.toString().contains("Invalid finish command"));
  }

  @Test
  public void testStepInvalid() {
    CommandProcessor cp = new CommandProcessor();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("step");
    assertTrue(out.toString().contains("Invalid step command"));
  }
}
