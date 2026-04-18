package edu.duke.ece651.factorysim.controller;

import java.util.ArrayList;
import java.util.List;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;

/**
 * Controller layer between UI (CLI/GUI) and simulation.
 */
public class SimulationController {

    private final Simulation simulation;

    public SimulationController(Simulation simulation) {
        this.simulation = simulation;
    }

    public void request(String item, String building) {
        simulation.request(item, building);
    }

    public void step(int n) {
        simulation.step(n);
    }

    public void finish() {
        simulation.finish();
    }

    public void connect(String src, String dst) {
        simulation.connect(src, dst);
    }

    public void disconnect(String src, String dst) {
        simulation.disconnect(src, dst);
    }

    public void removeBuilding(String name) {
        simulation.removeBuilding(name);
    }

    public void buildBuilding(String name, String typeName, int x, int y) {
        if (simulation instanceof ProductionSimulation) {
            ((ProductionSimulation) simulation).buildBuilding(name, typeName, x, y);
        }
    }

    public int getCurrentCycle() {
        return simulation.getCurrentCycle();
    }

  public void setVerbosity(int level) {
    if (simulation instanceof ProductionSimulation) {
        ((ProductionSimulation) simulation).setVerbosity(level);
    }
}

  public List<Building> getBuildings() {
    if (simulation instanceof ProductionSimulation) {
        return ((ProductionSimulation) simulation).getBuildings();
    }
    return new ArrayList<>();
}

  public List<Road> getRoads() {
    if (simulation instanceof ProductionSimulation) {
        return ((ProductionSimulation) simulation).getRoads();
    }
    return new ArrayList<>();
  }

  public int getTransitLatencyBetween(String src, String dst) {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getTransitLatencyBetween(src, dst);
    }
    return 0;
  }

  public boolean wasLastConnectSuccessful() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).wasLastConnectSuccessful();
    }
    return true;
  }

  public String getLastConnectMessage() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getLastConnectMessage();
    }
    return "";
  }

  public boolean wasLastBuildSuccessful() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).wasLastBuildSuccessful();
    }
    return true;
  }

  public String getLastBuildMessage() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getLastBuildMessage();
    }
    return "";
  }

  public List<BuildableBuildingType> getBuildableBuildingTypes() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getBuildableBuildingTypes();
    }
    return new ArrayList<>();
  }
}
