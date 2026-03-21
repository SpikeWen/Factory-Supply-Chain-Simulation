package edu.duke.ece651.factorysim.simulation;

public class StubSimulation implements Simulation {
  @Override
  public void request(String item, String buildingName) {
    System.out.println("[Stub] request " + item + " from " + buildingName);
  }

  @Override
  public void step(int n) {
    System.out.println("[Stub] step " + n);
  }

  @Override
  public void finish() {
    System.out.println("[Stub] finish");
  }
}
