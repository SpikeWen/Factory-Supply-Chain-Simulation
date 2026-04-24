package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages the construction robot pool and the queues of pending building and
 * road-connection construction projects.
 *
 * <p>Callers supply a {@link Callbacks} implementation to handle operations
 * that fall outside this class's scope (requesting materials from the world,
 * activating a completed road connection, and triggering work-start on all
 * buildings after a robot is assigned).
 */
class ConstructionManager {

    /**
     * Callbacks that {@link ConstructionManager} invokes when it needs to
     * interact with the broader simulation state.
     */
    interface Callbacks {
        /** Requests the given construction materials for {@code building}. */
        void requestMaterials(Building building, Map<String, Integer> cost);

        /**
         * Activates the road connection between {@code source} and
         * {@code target} and returns the resulting transit latency.
         */
        int activateConnection(Building source, Building target);

        /** Triggers a work-start attempt on every building in the simulation. */
        void triggerStartWork();
    }

    // -----------------------------------------------------------------------
    // Pending-project data classes (package-private for ProductionSimulation)
    // -----------------------------------------------------------------------

    static class PendingBuildingConstruction {
        final long projectId;
        final Building building;
        final String typeName;
        final Map<String, Integer> cost;
        boolean robotAssigned;
        boolean materialsRequested;

        PendingBuildingConstruction(long projectId, Building building,
                String typeName, Map<String, Integer> cost) {
            this.projectId = projectId;
            this.building = building;
            this.typeName = typeName;
            this.cost = new LinkedHashMap<>(cost);
            this.robotAssigned = false;
            this.materialsRequested = false;
        }
    }

    static class PendingRoadConnection {
        final long projectId;
        final Building source;
        final Building target;
        final Map<String, Integer> cost;
        final int newRoadTiles;
        boolean robotAssigned;
        boolean materialsRequested;

        PendingRoadConnection(long projectId, Building source, Building target,
                Map<String, Integer> cost, int newRoadTiles) {
            this.projectId = projectId;
            this.source = source;
            this.target = target;
            this.cost = new LinkedHashMap<>(cost);
            this.newRoadTiles = newRoadTiles;
            this.robotAssigned = false;
            this.materialsRequested = false;
        }
    }

    // -----------------------------------------------------------------------
    // State
    // -----------------------------------------------------------------------

    private final int totalRobots;
    private int available;
    private long nextProjectId = 0;
    private final List<PendingBuildingConstruction> pendingBuildings = new ArrayList<>();
    private final List<PendingRoadConnection> pendingRoads = new ArrayList<>();
    private final Callbacks callbacks;

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------

    ConstructionManager(int totalRobots, Callbacks callbacks) {
        this.totalRobots = totalRobots;
        this.available = totalRobots;
        this.callbacks = callbacks;
    }

    // -----------------------------------------------------------------------
    // Queries
    // -----------------------------------------------------------------------

    int getTotalRobots() {
        return totalRobots;
    }

    int getAvailableRobots() {
        return available;
    }

    /** Returns true if a road connection from {@code src} to {@code dst} is already queued. */
    boolean isRoadPending(String src, String dst) {
        for (PendingRoadConnection p : pendingRoads) {
            if (p.source.getName().equals(src) && p.target.getName().equals(dst)) {
                return true;
            }
        }
        return false;
    }

    // -----------------------------------------------------------------------
    // Adding projects
    // -----------------------------------------------------------------------

    /**
     * Enqueues a building-construction project and returns it so the caller
     * can inspect {@code robotAssigned} after calling {@link #tryAssignRobots}.
     */
    PendingBuildingConstruction addBuildingProject(Building building,
            String typeName, Map<String, Integer> cost) {
        PendingBuildingConstruction pending = new PendingBuildingConstruction(
                nextProjectId++, building, typeName, cost);
        pendingBuildings.add(pending);
        return pending;
    }

    /**
     * Enqueues a road-connection project and returns it so the caller can
     * inspect {@code robotAssigned} after calling {@link #tryAssignRobots}.
     */
    PendingRoadConnection addRoadProject(Building source, Building target,
            Map<String, Integer> cost, int newRoadTiles) {
        PendingRoadConnection pending = new PendingRoadConnection(
                nextProjectId++, source, target, cost, newRoadTiles);
        pendingRoads.add(pending);
        return pending;
    }

    // -----------------------------------------------------------------------
    // Per-cycle tick operations
    // -----------------------------------------------------------------------

    /** Completes any building-construction projects whose materials have arrived. */
    void completeReadyBuildings(int currentCycle, PrintStream out) {
        for (int i = 0; i < pendingBuildings.size();) {
            PendingBuildingConstruction pending = pendingBuildings.get(i);
            if (!pending.robotAssigned || !pending.building.hasConstructionMaterials()) {
                i++;
                continue;
            }
            pending.building.completeConstruction();
            pending.building.removePendingConstructionReceipts(pending.cost);
            releaseRobot();
            out.println("[build complete] " + pending.building.getName()
                    + " completed at time " + currentCycle);
            pendingBuildings.remove(i);
        }
    }

    /** Completes any road-connection projects whose construction materials have arrived. */
    void completeReadyRoads(int currentCycle, PrintStream out) {
        for (int i = 0; i < pendingRoads.size();) {
            PendingRoadConnection pending = pendingRoads.get(i);
            if (!pending.robotAssigned || !pending.target.hasItems(pending.cost)) {
                i++;
                continue;
            }
            pending.target.consumeItems(pending.cost);
            try {
                int latency = callbacks.activateConnection(pending.source, pending.target);
                out.println("[connect complete] " + pending.source.getName() + " -> "
                        + pending.target.getName() + " (transit latency: "
                        + latency + " cycle(s), built " + pending.newRoadTiles
                        + " new road tile(s))");
            } catch (IllegalStateException e) {
                out.println("Error: cannot complete connection '"
                        + pending.source.getName() + "' to '"
                        + pending.target.getName() + "': " + e.getMessage());
            }
            pending.target.removePendingConstructionReceipts(pending.cost);
            releaseRobot();
            pendingRoads.remove(i);
        }
    }

    /**
     * Assigns available robots to queued projects in FIFO (project-id) order,
     * interleaving building and road projects fairly.
     */
    void tryAssignRobots(int currentCycle, PrintStream out) {
        while (available > 0) {
            PendingBuildingConstruction nextBuild = null;
            PendingRoadConnection nextRoad = null;

            for (PendingBuildingConstruction p : pendingBuildings) {
                if (!p.robotAssigned && (nextBuild == null || p.projectId < nextBuild.projectId)) {
                    nextBuild = p;
                }
            }
            for (PendingRoadConnection p : pendingRoads) {
                if (!p.robotAssigned && (nextRoad == null || p.projectId < nextRoad.projectId)) {
                    nextRoad = p;
                }
            }

            if (nextBuild == null && nextRoad == null) {
                return;
            }

            if (nextRoad == null || (nextBuild != null && nextBuild.projectId < nextRoad.projectId)) {
                assignRobotTo(nextBuild, currentCycle, out);
            } else {
                assignRobotTo(nextRoad, currentCycle, out);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Cancellation (called when a building is removed)
    // -----------------------------------------------------------------------

    /** Cancels any in-progress building-construction project for {@code building}. */
    void cancelBuildingProject(Building building) {
        for (int i = 0; i < pendingBuildings.size(); i++) {
            PendingBuildingConstruction p = pendingBuildings.get(i);
            if (p.building == building) {
                p.building.removePendingConstructionReceipts(p.cost);
                if (p.robotAssigned) {
                    releaseRobot();
                }
                pendingBuildings.remove(i);
                break;
            }
        }
    }

    /** Cancels all pending road-connection projects that involve {@code buildingName}. */
    void cancelRoadProjectsFor(String buildingName) {
        for (int i = 0; i < pendingRoads.size();) {
            PendingRoadConnection p = pendingRoads.get(i);
            if (p.source.getName().equals(buildingName)
                    || p.target.getName().equals(buildingName)) {
                p.target.removePendingConstructionReceipts(p.cost);
                if (p.robotAssigned) {
                    releaseRobot();
                }
                pendingRoads.remove(i);
                continue;
            }
            i++;
        }
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private void assignRobotTo(PendingBuildingConstruction pending,
            int currentCycle, PrintStream out) {
        if (pending == null || pending.robotAssigned || available <= 0) {
            return;
        }
        pending.robotAssigned = true;
        available--;
        if (!pending.materialsRequested) {
            callbacks.requestMaterials(pending.building, pending.cost);
            pending.materialsRequested = true;
            callbacks.triggerStartWork();
        }
        out.println("[construction started] " + pending.building.getName()
                + " assigned a construction robot at time " + currentCycle);
    }

    private void assignRobotTo(PendingRoadConnection pending,
            int currentCycle, PrintStream out) {
        if (pending == null || pending.robotAssigned || available <= 0) {
            return;
        }
        pending.robotAssigned = true;
        available--;
        if (!pending.materialsRequested) {
            callbacks.requestMaterials(pending.target, pending.cost);
            pending.materialsRequested = true;
            callbacks.triggerStartWork();
        }
        out.println("[construction started] " + pending.source.getName() + " -> "
                + pending.target.getName()
                + " assigned a construction robot at time " + currentCycle);
    }

    private void releaseRobot() {
        if (available < totalRobots) {
            available++;
        }
    }
}
