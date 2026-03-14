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
    System.out.println("Command received: " + line);
  }
}
