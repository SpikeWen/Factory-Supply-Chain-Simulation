package edu.duke.ece651.factorysim.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.simulation.Simulation;

class FakeSimulation implements Simulation {

  public String lastAction = "";

  @Override
  public void request(String item, String buildingName) {
    lastAction = "request " + item + " " + buildingName;
  }

  @Override
  public void step(int n) {
    lastAction = "step " + n;
  }

  @Override
  public void finish() {
    lastAction = "finish";
  }
}

public class CommandProcessorTest {
  @Test
  public void testRequestValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("request iron factory1");
    assertEquals("request iron factory1", sim.lastAction);
  }

  @Test
  public void testStepValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("step 10");

    assertEquals("step 10", sim.lastAction);
  }

  @Test
  public void testFinishValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("finish");

    assertEquals("finish", sim.lastAction);
  }

  @Test
  public void testExecuteInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("hello");

    assertTrue(out.toString().contains("Invalid command"));
  }

  @Test
  public void testExecuteBlankLine() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("   ");
  }

  @Test
  public void testRun() {
    FakeSimulation sim = new FakeSimulation();
    String input = "finish\n";
    Scanner scanner = new Scanner(input);

    CommandProcessor cp = new CommandProcessor(sim);

    cp.run(scanner);

    assertEquals("finish", sim.lastAction);
  }

  @Test
  public void testExecuteNull() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute(null);
  }

  @Test
  public void testExecuteEmptyLine() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("   ");
  }

  @Test
  public void testRequestInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("request iron");
    assertTrue(out.toString().contains("Invalid request command"));
  }

  @Test
  public void testFinishInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("finish extra");
    assertTrue(out.toString().contains("Invalid finish command"));
  }

  @Test
  public void testStepInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("step");
    assertTrue(out.toString().contains("Invalid step command"));
  }

  @Test
  public void testHelpCommand() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("help");
    assertTrue(out.toString().contains("Available commands"));
  }

  @Test
  public void testStepInvalidNumber() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("step abc");
    assertTrue(out.toString().contains("must be a number"));
  }
}
