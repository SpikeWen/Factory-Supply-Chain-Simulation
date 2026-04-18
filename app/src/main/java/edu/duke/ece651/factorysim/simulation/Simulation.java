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
   /**
   * Connects two buildings.
   *
   * @param src the source building name
   * @param dst the destination building name
   */
  void connect(String src, String dst);

  /** Removes the connection (and cleans up unused roads) between src and dst. */
  void disconnect(String src, String dst);

  /** Marks a building for removal; removes immediately if the queue is empty. */
  void removeBuilding(String name);

  int getCurrentCycle();
}
