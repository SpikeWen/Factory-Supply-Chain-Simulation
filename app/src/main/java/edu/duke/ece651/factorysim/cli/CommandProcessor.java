package edu.duke.ece651.factorysim.cli;
import java.util.Scanner;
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
    while (scanner.hasNextLine()) {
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
        handleRequest(parts);
        break;
      case "step":
        handleStep(parts);
        break;
      case "finish":
        handleFinish(parts);
        break;
      default:
        System.out.println("Invalid command");
    }
  }

  /**
   * Handles a request command.
   *
   * @param parts tokenized command line
   */
  private void handleRequest(String[] parts) {
    if (parts.length != 3) {
      System.out.println("Invalid request command");
      return;
    }
    String resource = parts[1];
    String factory = parts[2];
    simulation.request(resource, factory);
  }

  /**
   * Handles a step command.
   *
   * @param parts tokenized command line
   */
  private void handleStep(String[] parts) {
    if (parts.length != 2) {
      System.out.println("Invalid step command");
      return;
    }
    int n = Integer.parseInt(parts[1]);
    simulation.step(n);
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
  }
}
