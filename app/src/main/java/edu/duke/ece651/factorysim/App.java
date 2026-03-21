package edu.duke.ece651.factorysim;

import java.util.List;
import java.util.Map;

import edu.duke.ece651.factorysim.cli.CommandProcessor;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;
import edu.duke.ece651.factorysim.simulation.StubSimulation;

public class App {
  public static void runApp(Simulation sim) {
    System.out.println("I am running!");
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
    if (args.length == 1) {
      JsonConfigLoader loader = new JsonConfigLoader();
      ProductionDefinition def = loader.load(args[0]);

      Map<String, Recipe> recipeRegistry = def.buildRecipeRegistry();
      List<Building> buildings = def.buildBuildings(recipeRegistry);

      Simulation sim = new ProductionSimulation(
          buildings,
          recipeRegistry,
          System.out
      );

      runApp(sim);
      return;
    }
   
    runApp(new StubSimulation());
  }
}

