package edu.duke.ece651.factorysim.cli;
import java.util.Scanner;
/**
 * Processes command-line input for the factory simulation.
 */
public class CommandProcessor {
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
    System.out.println("Request: " + resource + " from " + factory);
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
    String steps = parts[1];
    System.out.println("Step command: " + steps);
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
    System.out.println("Finish command");
  }
}
