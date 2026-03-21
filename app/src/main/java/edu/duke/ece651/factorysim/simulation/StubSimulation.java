package edu.duke.ece651.factorysim.simulation;

public class StubSimulation implements Simulation {
  private int currentCycle = 0;
  @Override
  public void request(String item, String buildingName) {
    System.out.println("[Stub] request " + item + " from " + buildingName);
  }

  @Override
  public void step(int n) {
    currentCycle += n;
    System.out.println("[Stub] step " + n);
  }

  @Override
  public void finish() {
    System.out.println("[Stub] finish");
  }

  @Override
  public int getCurrentCycle() {
    return currentCycle;
  }
}
