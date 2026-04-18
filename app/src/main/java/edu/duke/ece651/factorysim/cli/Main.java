package edu.duke.ece651.factorysim.cli;
import edu.duke.ece651.factorysim.simulation.Simulation;
import edu.duke.ece651.factorysim.simulation.*;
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
    Simulation sim = new Simulation() {
      @Override
      public void request(String item, String buildingName) {
        System.out.println("Request: " + item + " from " + buildingName);
      }

      @Override
      public void step(int n) {
        System.out.println("Step command: " + n);
      }

      @Override
      public void finish() {
        System.out.println("Finish command");
      }

      @Override
      public int getCurrentCycle() {
        return 0;
      }

      @Override
      public void connect(String src, String dst) {
        System.out.println("Connect: " + src + " -> " + dst);
      }

      @Override
      public void disconnect(String src, String dst) {
        System.out.println("Disconnect: " + src + " -> " + dst);
      }

      @Override
      public void removeBuilding(String name) {
        System.out.println("Remove: " + name);
      }
    };

    CommandProcessor processor = new CommandProcessor(sim);
    processor.run();
  }
 }

