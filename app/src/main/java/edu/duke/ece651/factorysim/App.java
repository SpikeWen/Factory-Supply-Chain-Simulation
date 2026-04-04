package edu.duke.ece651.factorysim;

import edu.duke.ece651.factorysim.cli.CommandProcessor;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.simulation.Simulation;

public class App {

  public static void runApp(Simulation sim) {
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
    if (args.length < 1) {
      throw new IllegalArgumentException("Expected one argument: input JSON file path");
    }

    boolean noWindow = false;
    String inputFile;

    if (args[0].equals("-nw")) {
      if (args.length < 2) {
        throw new IllegalArgumentException("Expected one argument: input JSON file path");
      }
      noWindow = true;
      inputFile = args[1];
    } else {
      inputFile = args[0];
    }

    JsonConfigLoader loader = new JsonConfigLoader();
    Simulation sim = loader.loadSimulation(inputFile, System.out);

    boolean isTest = System.getProperty("java.class.path").contains("junit");

    if (noWindow || isTest) {
      runApp(sim);
    } else {
      javafx.application.Application.launch(
          edu.duke.ece651.factorysim.gui.FXApp.class,
          inputFile
      );
    }
  }
}
