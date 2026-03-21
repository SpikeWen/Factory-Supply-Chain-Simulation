package edu.duke.ece651.factorysim;

import edu.duke.ece651.factorysim.cli.CommandProcessor;
import edu.duke.ece651.factorysim.simulation.Simulation;
import edu.duke.ece651.factorysim.simulation.StubSimulation;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.ProductionDefinition;

public class App {
  public static void main(String[] args) throws Exception {
    if (args.length == 1) {
      JsonConfigLoader loader = new JsonConfigLoader();
      ProductionDefinition definition = loader.load(args[0]);
      System.out.println(definition);
      return;
    }
   
    System.out.println("I am running!");
    Simulation sim = new StubSimulation();
    CommandProcessor cp = new CommandProcessor(sim);
    cp.run();
  }
}

