package edu.duke.ece651.factorysim.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.SourcePolicy;

class FakeSimulation implements Simulation {

  public String lastAction = "";
  public String lastSrc = "";
  public String lastDst = "";
  public String lastDisconnectSrc = "";
  public String lastDisconnectDst = "";
  public String lastRemovedBuilding = "";

@Override
public void connect(String src, String dst) {
  lastSrc = src;
  lastDst = dst;
}

  @Override
  public void disconnect(String src, String dst) {
    lastDisconnectSrc = src;
    lastDisconnectDst = dst;
  }

  @Override
  public void removeBuilding(String name) {
    lastRemovedBuilding = name;
  }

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

  @Override
  public int getCurrentCycle() {
    return 0;
  }

}

public class CommandProcessorTest {
  private final PrintStream originalOut = System.out;

  @AfterEach
  public void restoreSystemOut() {
    System.setOut(originalOut);
  }

  @Test
  public void testRequestValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("request 'iron' from 'factory1'");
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

    try {
      cp.execute("finish");
    } catch (RuntimeException e) {
   
    }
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

    try {
      cp.run(scanner);
    } catch (RuntimeException e) {
    
    }
    assertEquals("finish", sim.lastAction);
  }

  @Test
  public void testRunEmptyInput() {
    FakeSimulation sim = new FakeSimulation();
    Scanner scanner = new Scanner(""); 
    CommandProcessor cp = new CommandProcessor(sim);
    cp.run(scanner);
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

  @Test
  public void testVerboseAllCases() {
    Simulation sim = new FakeSimulation(); 
    CommandProcessor cp = new CommandProcessor(sim);

    PrintStream originalOut = System.out;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));
    cp.execute("verbose 1");
    cp.execute("verbose");
    cp.execute("verbose abc");
    cp.execute("verbose 5");
    System.setOut(originalOut);
    String output = out.toString();
    assertTrue(output.contains("Invalid verbose command"));
    assertTrue(output.contains("must be a number"));
    assertTrue(output.contains("must be 0, 1, or 2"));
  }

  @Test
  public void testVerboseWithProductionSimulation() {
    ProductionSimulation sim = new ProductionSimulation(
        new ArrayList<>(),
        new HashMap<>(),
        System.out
    );

    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("verbose 2");
    assertEquals(2, sim.getVerbosity());
  }

  @Test
public void testConnectValid() {
  FakeSimulation sim = new FakeSimulation();
  CommandProcessor cp = new CommandProcessor(sim);

  cp.execute("connect 'A' to 'B'");

  assertEquals("A", sim.lastSrc);
  assertEquals("B", sim.lastDst);
}

  @Test
public void testConnectInvalid() {
  FakeSimulation sim = new FakeSimulation();
  CommandProcessor cp = new CommandProcessor(sim);

  ByteArrayOutputStream out = new ByteArrayOutputStream();
  System.setOut(new PrintStream(out));

  cp.execute("connect A B");

  assertTrue(out.toString().contains("Invalid connect command"));
}

  @Test
  public void testDisconnectValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("disconnect 'A' from 'B'");

    assertEquals("A", sim.lastDisconnectSrc);
    assertEquals("B", sim.lastDisconnectDst);
  }

  @Test
  public void testDisconnectInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("disconnect A B");

    assertTrue(out.toString().contains("Invalid disconnect command"));
  }

  @Test
  public void testRemoveValid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("remove 'myFactory'");

    assertEquals("myFactory", sim.lastRemovedBuilding);
  }

  @Test
  public void testRemoveInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("remove");

    assertTrue(out.toString().contains("Invalid remove command"));
  }

  @Test
  public void testBuildValidWithProductionSimulation() {
    HashMap<String, Recipe> recipes = new HashMap<>();
    recipes.put("iron", new Recipe("iron", new HashMap<>(), 1));
    ProductionSimulation sim = new ProductionSimulation(
        new ArrayList<>(),
        recipes,
        List.of(new BuildableBuildingType(
            "IronMine", "mine", List.of(), "iron", null, null, null, List.of())),
        List.of(),
        System.out);

    CommandProcessor cp = new CommandProcessor(sim);
    cp.execute("build 'M' as 'IronMine' at 3 4");

    assertEquals(1, sim.getBuildings().size());
    assertEquals("M", sim.getBuildings().get(0).getName());
  }

  @Test
  public void testBuildInvalid() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("build M as Type");

    assertTrue(out.toString().contains("Invalid build command"));
  }

  @Test
  public void testSetRequestPolicyForBuilding() {
    ProductionSimulation sim = createPolicySimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("set policy request 'ready' on 'F'");

    assertEquals(RequestPolicy.READY, sim.getBuildings().get(1).getRequestPolicy());
  }

  @Test
  public void testSetSourcePolicyOnDefault() {
    ProductionSimulation sim = createPolicySimulation();
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("set policy source 'simplelat' on default");

    assertEquals(SourcePolicy.SIMPLE_LAT, sim.getDefaultSourcePolicy());
    assertEquals(SourcePolicy.SIMPLE_LAT, sim.getBuildings().get(0).getSourcePolicy());
    assertEquals(SourcePolicy.SIMPLE_LAT, sim.getBuildings().get(1).getSourcePolicy());
  }

  @Test
  public void testSetRequestPolicyDefaultOnWildcard() {
    ProductionSimulation sim = createPolicySimulation();
    sim.setRequestPolicyForBuilding("F", RequestPolicy.SJF);
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("set policy request default on *");

    assertEquals(RequestPolicy.FIFO, sim.getBuildings().get(0).getRequestPolicy());
    assertEquals(RequestPolicy.FIFO, sim.getBuildings().get(1).getRequestPolicy());
  }

  @Test
  public void testQuotedDefaultTargetIsBuildingName() {
    HashMap<String, Recipe> recipes = new HashMap<>();
    Recipe oreRecipe = new Recipe("ore", new HashMap<>(), 1);
    recipes.put("ore", oreRecipe);
    Mine defaultMine = new Mine("default", oreRecipe);
    ProductionSimulation sim = new ProductionSimulation(List.of(defaultMine), recipes, System.out);
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("set policy request 'ready' on 'default'");

    assertEquals(RequestPolicy.READY, sim.getBuildings().get(0).getRequestPolicy());
    assertEquals(RequestPolicy.FIFO, sim.getDefaultRequestPolicy());
  }

  @Test
  public void testSetPolicyInvalidSyntax() {
    FakeSimulation sim = new FakeSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("set policy request ready");

    assertTrue(out.toString().contains("Invalid set policy command"));
  }

  @Test
  public void testSetPolicyUnknownName() {
    ProductionSimulation sim = createPolicySimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("set policy source 'badpolicy' on 'F'");

    assertTrue(out.toString().contains("Unknown source policy"));
  }

  @Test
  public void testSetPolicyMissingBuilding() {
    ProductionSimulation sim = createPolicySimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    System.setOut(new PrintStream(out));

    cp.execute("set policy request 'sjf' on 'Missing'");

    assertTrue(out.toString().contains("Error: building 'Missing' not found."));
  }

  @Test
  public void testSetSourcePolicyDefaultOnWildcardResetsEveryBuilding() {
    // Covers the useDefaultPolicy==true branch of the source-policy
    // ternary that was previously not exercised (policy keyword "default"
    // rather than a named policy).
    ProductionSimulation sim = createPolicySimulation();
    sim.setSourcePolicyForBuilding("F", SourcePolicy.RECURSIVE_LAT);
    CommandProcessor cp = new CommandProcessor(sim);

    cp.execute("set policy source default on *");

    assertEquals(SourcePolicy.QLEN, sim.getBuildings().get(0).getSourcePolicy());
    assertEquals(SourcePolicy.QLEN, sim.getBuildings().get(1).getSourcePolicy());
    assertTrue(sim.getBuildings().get(1).usesDefaultSourcePolicy());
  }

  private ProductionSimulation createPolicySimulation() {
    HashMap<String, Recipe> recipes = new HashMap<>();
    Recipe oreRecipe = new Recipe("ore", new HashMap<>(), 1);
    Recipe widgetRecipe = new Recipe("widget", new HashMap<>(), 2);
    recipes.put("ore", oreRecipe);
    recipes.put("widget", widgetRecipe);

    Mine mine = new Mine("M", oreRecipe);
    Factory factory = new Factory("F",
        new FactoryType("WidgetFactory", List.of("widget")),
        List.of(mine),
        recipes);
    return new ProductionSimulation(List.of(mine, factory), recipes, System.out);
  }
}
