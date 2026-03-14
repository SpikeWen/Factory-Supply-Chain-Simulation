package edu.duke.ece651.factorysim.cli;
/**
 * Entry point for the factory simulation application.
 */
public class Main {
  /**
   * Starts the command-line interface.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    CommandProcessor processor = new CommandProcessor();
    processor.run();
  }
}
