package edu.duke.ece651.factorysim.cli;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;
/**
 * Processes command-line input for the factory simulation.
 */
public class CommandProcessor {
  private Simulation simulation;
  public CommandProcessor(Simulation simulation) {
    this.simulation = simulation;
  }
   /**
   * Runs the command loop using standard input.
   */
  public void run() {
    run(new Scanner(System.in));
  }
  /**
   * Runs the command loop using the given scanner.
   * This overload is useful for testing.
   *
   * @param scanner the scanner providing command input
   */
  public void run(Scanner scanner) {
    while (true) {
      System.out.print(simulation.getCurrentCycle() + ">");
      if (!scanner.hasNextLine()) {
        break;
      }
      String line = scanner.nextLine();
      execute(line);
    }
  }
  /**
   * Executes one command line.
   *
   * @param line the command line string
   */
  public void execute(String line) {
    if (line == null) {
      return;
    }

    String trimmed = line.trim();
    if (trimmed.isEmpty()) {
      return;
    }

    String[] parts = trimmed.split("\\s+");
    String command = parts[0];

    switch (command) {
      case "request":
        handleRequest(trimmed);
        break;
      case "step":
        handleStep(parts);
        break;
      case "finish":
        handleFinish(parts);
        break;
      case "help":
        printHelp();
        break;
      case "verbose":
        handleVerbose(parts);
        break;
      default:
        System.out.println("Invalid command. Type 'help' for usage.");
    }
  }

  private void printHelp() {
    System.out.println("Available commands:");
    System.out.println("  request 'ITEM' from 'BUILDING'");
    System.out.println("  step <number>");
    System.out.println("  finish");
    System.out.println("  help");
    System.out.println("verbose <0|1|2>");
  }

  /**
 * Handles the "verbose" command.
 * Sets the verbosity level of the simulation.
 */
  private void handleVerbose(String[] parts) {
    if (parts.length != 2) {
        System.out.println("Invalid verbose command");
        return;
    }

    try {
        int level = Integer.parseInt(parts[1]);

        if (level < 0 || level > 2) {
            System.out.println("Verbosity must be 0, 1, or 2");
            return;
        }

        if (simulation instanceof ProductionSimulation) {
            ((ProductionSimulation) simulation).setVerbosity(level);
        }

    } catch (NumberFormatException e) {
        System.out.println("Verbosity must be a number");
    }
}
  /**
   * Handles a request command.
   *
   * @param line tokenized command line
   */
  private void handleRequest(String line) {
    Pattern p = Pattern.compile("request '(.+)' from '(.+)'");
    Matcher m = p.matcher(line);
    if (!m.matches()) {
      System.out.println("Invalid request command");
      return;
    }
    String item = m.group(1);
    String building = m.group(2);
    simulation.request(item, building);
  }

  /**
   * Handles a step command.
   *
   * @param parts tokenized command line
   */
  private void handleStep(String[] parts) {
    if (parts.length != 2) {
      System.out.println("Invalid step command. Usage: step <number>");
      return;
    }
    try {
      int n = Integer.parseInt(parts[1]);
      simulation.step(n);
    } catch (NumberFormatException e) {
      System.out.println("Invalid step command: must be a number");
    }
  }

  /**
   * Handles a finish command.
   *
   * @param parts tokenized command line
   */
  private void handleFinish(String[] parts) {
    if (parts.length != 1) {
      System.out.println("Invalid finish command");
      return;
    }
    simulation.finish();
    System.out.println("Simulation completed at time-step " + simulation.getCurrentCycle());
    throw new RuntimeException("Simulation finished");
  }
}
