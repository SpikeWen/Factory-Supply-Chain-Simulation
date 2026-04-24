package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import java.util.List;

/**
 * Manages request and source policies for all buildings in the simulation.
 *
 * <p>Owns the default policies and applies them (or per-building overrides)
 * to the shared building list.  {@link ProductionSimulation} delegates all
 * policy operations here so that policy logic is not scattered across the
 * core simulation class.
 */
class PolicyManager {

    private final List<Building> buildings;
    private RequestPolicy defaultRequestPolicy = RequestPolicy.FIFO;
    private SourcePolicy defaultSourcePolicy = SourcePolicy.QLEN;

    PolicyManager(List<Building> buildings) {
        this.buildings = buildings;
        for (Building b : buildings) {
            b.setRequestPolicyToDefault(defaultRequestPolicy);
            b.setSourcePolicyToDefault(defaultSourcePolicy);
        }
    }

    RequestPolicy getDefaultRequestPolicy() {
        return defaultRequestPolicy;
    }

    SourcePolicy getDefaultSourcePolicy() {
        return defaultSourcePolicy;
    }

    void setDefaultRequestPolicy(RequestPolicy policy) {
        defaultRequestPolicy = policy;
        for (Building building : buildings) {
            building.applyDefaultRequestPolicy(policy);
        }
    }

    void setDefaultSourcePolicy(SourcePolicy policy) {
        defaultSourcePolicy = policy;
        for (Building building : buildings) {
            building.applyDefaultSourcePolicy(policy);
        }
    }

    boolean setRequestPolicyForBuilding(String buildingName, RequestPolicy policy) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setExplicitRequestPolicy(policy);
        return true;
    }

    boolean setSourcePolicyForBuilding(String buildingName, SourcePolicy policy) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setExplicitSourcePolicy(policy);
        return true;
    }

    boolean resetRequestPolicyForBuilding(String buildingName) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setRequestPolicyToDefault(defaultRequestPolicy);
        return true;
    }

    boolean resetSourcePolicyForBuilding(String buildingName) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setSourcePolicyToDefault(defaultSourcePolicy);
        return true;
    }

    void setAllRequestPolicies(RequestPolicy policy) {
        for (Building building : buildings) {
            building.setExplicitRequestPolicy(policy);
        }
    }

    void setAllSourcePolicies(SourcePolicy policy) {
        for (Building building : buildings) {
            building.setExplicitSourcePolicy(policy);
        }
    }

    void resetAllRequestPoliciesToDefault() {
        for (Building building : buildings) {
            building.setRequestPolicyToDefault(defaultRequestPolicy);
        }
    }

    void resetAllSourcePoliciesToDefault() {
        for (Building building : buildings) {
            building.setSourcePolicyToDefault(defaultSourcePolicy);
        }
    }

    /** Applies the current default policies to a newly created building. */
    void applyDefaultPoliciesTo(Building building) {
        building.setRequestPolicyToDefault(defaultRequestPolicy);
        building.setSourcePolicyToDefault(defaultSourcePolicy);
    }

    private Building findBuilding(String name) {
        for (Building b : buildings) {
            if (b.getName().equals(name)) {
                return b;
            }
        }
        return null;
    }
}
