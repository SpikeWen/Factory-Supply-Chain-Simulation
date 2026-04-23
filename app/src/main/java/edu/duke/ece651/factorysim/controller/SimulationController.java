package edu.duke.ece651.factorysim.controller;

import java.util.ArrayList;
import java.util.List;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;

/**
 * Controller layer between UI (CLI/GUI) and simulation.
 */
public class SimulationController {
    private static final String DEFAULT_TARGET = "default";
    private static final String ALL_TARGET = "*";
    private static final RequestPolicy INITIAL_REQUEST_POLICY = RequestPolicy.FIFO;
    private static final SourcePolicy INITIAL_SOURCE_POLICY = SourcePolicy.QLEN;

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

    public boolean setRequestPolicy(String target, RequestPolicy policy,
            boolean useDefaultPolicy, boolean defaultTarget, boolean allTargets) {
        ProductionSimulation productionSimulation = getProductionSimulation();
        if (productionSimulation == null) {
            return false;
        }
        if (defaultTarget) {
            productionSimulation.setDefaultRequestPolicy(
                    useDefaultPolicy ? INITIAL_REQUEST_POLICY : policy);
            return true;
        }
        if (allTargets) {
            if (useDefaultPolicy) {
                productionSimulation.resetAllRequestPoliciesToDefault();
            } else {
                productionSimulation.setAllRequestPolicies(policy);
            }
            return true;
        }
        if (useDefaultPolicy) {
            return productionSimulation.resetRequestPolicyForBuilding(target);
        }
        return productionSimulation.setRequestPolicyForBuilding(target, policy);
    }

    public boolean setSourcePolicy(String target, SourcePolicy policy,
            boolean useDefaultPolicy, boolean defaultTarget, boolean allTargets) {
        ProductionSimulation productionSimulation = getProductionSimulation();
        if (productionSimulation == null) {
            return false;
        }
        if (defaultTarget) {
            productionSimulation.setDefaultSourcePolicy(
                    useDefaultPolicy ? INITIAL_SOURCE_POLICY : policy);
            return true;
        }
        if (allTargets) {
            if (useDefaultPolicy) {
                productionSimulation.resetAllSourcePoliciesToDefault();
            } else {
                productionSimulation.setAllSourcePolicies(policy);
            }
            return true;
        }
        if (useDefaultPolicy) {
            return productionSimulation.resetSourcePolicyForBuilding(target);
        }
        return productionSimulation.setSourcePolicyForBuilding(target, policy);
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

  public int getTotalConstructionRobots() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getTotalConstructionRobots();
    }
    return 0;
  }

  public int getAvailableConstructionRobots() {
    if (simulation instanceof ProductionSimulation) {
      return ((ProductionSimulation) simulation).getAvailableConstructionRobots();
    }
    return 0;
  }

  private ProductionSimulation getProductionSimulation() {
    if (simulation instanceof ProductionSimulation) {
      return (ProductionSimulation) simulation;
    }
    return null;
  }
}
