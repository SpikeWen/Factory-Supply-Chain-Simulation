package edu.duke.ece651.factorysim;

import edu.duke.ece651.factorysim.cli.CommandProcessor;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.simulation.Simulation;

public class App {
  public static void runApp(Simulation sim) {
    System.out.println("I am running!");
    System.out.print(sim.getCurrentCycle() + "> ");
    CommandProcessor cp = new CommandProcessor(sim);
    try {
      cp.run();
    } catch (RuntimeException e) {
      if (!e.getMessage().equals("Simulation finished")) {
        throw e;
      }
    }
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 1) {
      throw new IllegalArgumentException("Expected one argument: input JSON file path");
    }

    JsonConfigLoader loader = new JsonConfigLoader();
    Simulation sim = loader.loadSimulation(args[0], System.out);

    runApp(sim);
  }
}
