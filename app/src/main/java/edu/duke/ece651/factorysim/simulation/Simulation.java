package edu.duke.ece651.factorysim.simulation;

/**
 * Interface for the factory simulation backend.
 */
public interface Simulation {

  /**
   * Requests that a factory produce an item.
   *
   * @param item the requested item
   * @param buildingName the target building name
   */
  void request(String item, String buildingName);

  /**
   * Advances the simulation by a number of steps.
   *
   * @param n the number of steps
   */
  void step(int n);

  /**
   * Runs the simulation until all user requests are completed.
   */
  void finish();

  int getCurrentCycle();
}
