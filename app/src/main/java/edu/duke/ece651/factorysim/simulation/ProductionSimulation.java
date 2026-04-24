package edu.duke.ece651.factorysim.simulation;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.Order;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.SourcePolicy;

/**
 * Core runtime for the factory simulation.
 */
public class ProductionSimulation implements Simulation {

    /**
     * Buildings in JSON input-file order (determines output ordering at verbosity
     * 1+).
     */
    private final List<Building> buildings;

    /** Creates runtime building instances and owns the buildable-type registry. */
    private final BuildingFactory buildingFactory;

    /**
     * Global order counter; incremented for every Order created (including
     * sub-orders).
     */
    private final int[] orderCounter = { 0 };

    /** Current simulation time step. */
    private int currentCycle = 0;

    /**
     * Pending user-requested orders used by {@link #finish()}.
     */
    private final List<Order> pendingUserOrders = new ArrayList<>();

    /**
     * Current verbosity level (0 = completions only, 1 = + assignments/deliveries,
     * 2 = + selections).
     */
    private int verbosity = 0;

    /** Output stream for all simulation messages. */
    private final PrintStream out;

    /** World grid managing road tiles and building positions. */
    private final World world;

    /** Cost for each newly placed road tile. */
    private final List<CostItem> roadCost;

    /** Manages the connection graph and transit-latency map between buildings. */
    private final ConnectionManager connectionManager;

    /**
     * Items in transit: delivery cycle → list of pending deliveries due that cycle.
     */
    private final TreeMap<Integer, List<PendingDelivery>> pendingDeliveries = new TreeMap<>();

    /** Manages construction robot pool and pending building/road-connection projects. */
    private final ConstructionManager constructionManager;

    /** Most recent connect command result for UI feedback. */
    private boolean lastConnectSucceeded = true;
    private String lastConnectMessage = "";
    private boolean lastBuildSucceeded = true;
    private String lastBuildMessage = "";

    /** Manages default and per-building request/source policies. */
    private final PolicyManager policyManager;

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------

    /**
     * Constructs a ProductionSimulation.
     *
     * @param buildings      all buildings in JSON input-file order
     * @param recipeRegistry global recipe map (output name → Recipe)
     * @param out            output stream for simulation messages
     */
    public ProductionSimulation(List<Building> buildings,
            Map<String, Recipe> recipeRegistry,
            PrintStream out) {
        this(buildings, recipeRegistry, List.of(), List.of(), 1, out);
    }

    public ProductionSimulation(List<Building> buildings,
            Map<String, Recipe> recipeRegistry,
            List<BuildableBuildingType> buildableTypes,
            List<CostItem> roadCost,
            PrintStream out) {
        this(buildings, recipeRegistry, buildableTypes, roadCost, 1, out);
    }

    public ProductionSimulation(List<Building> buildings,
            Map<String, Recipe> recipeRegistry,
            List<BuildableBuildingType> buildableTypes,
            List<CostItem> roadCost,
            int constructionRobots,
            PrintStream out) {
        this.buildings = new ArrayList<>(buildings);
        this.out = out;
        this.buildingFactory = new BuildingFactory(buildableTypes, recipeRegistry);
        this.roadCost = new ArrayList<>(roadCost);

        // Build the world grid with all building positions.
        this.world = new World();
        for (Building b : this.buildings) {
            world.placeBuilding(b.getX(), b.getY(), b.getName());
        }

        this.policyManager = new PolicyManager(this.buildings);
        this.connectionManager = new ConnectionManager(world);
        this.constructionManager = new ConstructionManager(constructionRobots,
                new ConstructionManager.Callbacks() {
                    @Override
                    public void requestMaterials(Building building, Map<String, Integer> cost) {
                        requestConstructionMaterials(building, cost);
                    }
                    @Override
                    public int activateConnection(Building source, Building target) {
                        return connectionManager.activateConnection(source, target);
                    }
                    @Override
                    public void triggerStartWork() {
                        for (Building b : ProductionSimulation.this.buildings) {
                            b.tryStartWork(currentCycle, verbosity, out);
                        }
                    }
                });

        // Plan roads for all source connections defined in the input file.
        for (Building b : this.buildings) {
            for (Building source : b.getSources()) {
                connectionManager.placeRoads(source.getName(), b.getName());
            }
        }
    }

    public RequestPolicy getDefaultRequestPolicy() {
        return policyManager.getDefaultRequestPolicy();
    }

    public SourcePolicy getDefaultSourcePolicy() {
        return policyManager.getDefaultSourcePolicy();
    }

    // -----------------------------------------------------------------------
    // Simulation interface
    // -----------------------------------------------------------------------

    /**
     * Returns the current simulation cycle number.
     */
    public int getCurrentCycle() {
        return currentCycle;
    }

    /**
     * Sets the verbosity level (0 = completions only, 1 = + assignments/deliveries,
     * 2 = + selection details).
     */
    public void setVerbosity(int level) {
        this.verbosity = level;
    }

    public void setDefaultRequestPolicy(RequestPolicy policy) {
        policyManager.setDefaultRequestPolicy(policy);
    }

    public void setDefaultSourcePolicy(SourcePolicy policy) {
        policyManager.setDefaultSourcePolicy(policy);
    }

    public boolean setRequestPolicyForBuilding(String buildingName, RequestPolicy policy) {
        return policyManager.setRequestPolicyForBuilding(buildingName, policy);
    }

    public boolean setSourcePolicyForBuilding(String buildingName, SourcePolicy policy) {
        return policyManager.setSourcePolicyForBuilding(buildingName, policy);
    }

    public boolean resetRequestPolicyForBuilding(String buildingName) {
        return policyManager.resetRequestPolicyForBuilding(buildingName);
    }

    public boolean resetSourcePolicyForBuilding(String buildingName) {
        return policyManager.resetSourcePolicyForBuilding(buildingName);
    }

    public void setAllRequestPolicies(RequestPolicy policy) {
        policyManager.setAllRequestPolicies(policy);
    }

    public void setAllSourcePolicies(SourcePolicy policy) {
        policyManager.setAllSourcePolicies(policy);
    }

    public void resetAllRequestPoliciesToDefault() {
        policyManager.resetAllRequestPoliciesToDefault();
    }

    public void resetAllSourcePoliciesToDefault() {
        policyManager.resetAllSourcePoliciesToDefault();
    }

    /**
     * Returns the current verbosity level.
     */
    public int getVerbosity() {
        return verbosity;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void request(String item, String buildingName) {
        Building target = findBuilding(buildingName);
        if (target == null) {
            out.println("Error: building '" + buildingName + "' not found.");
            return;
        }
        if (!target.canProduce(item)) {
            out.println("Error: building '" + buildingName
                    + "' cannot produce '" + item + "'.");
            return;
        }
        if (!target.canAcceptRequest(item)) {
            out.println("Error: building '" + buildingName
                    + "' cannot currently accept requests for '" + item + "'.");
            return;
        }

        int userOrderNum = orderCounter[0];
        target.processRequest(item, null, orderCounter, currentCycle, verbosity, out);

        for (Order o : target.getOrderQueue()) {
            if (o.getOrderNum() == userOrderNum) {
                pendingUserOrders.add(o);
                break;
            }
        }
        for (Building b : buildings) {
            b.tryStartWork(currentCycle, verbosity, out);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void step(int n) {
        for (int i = 0; i < n; i++) {
            advanceCycle();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void finish() {
        while (!pendingUserOrders.isEmpty()) {
            advanceCycle();
        }
        out.println("Simulation completed at time-step " + currentCycle);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Plans and places roads between the two buildings using {@link World},
     * then stores the resulting transit latency so that future deliveries from
     * {@code src} to {@code dst} are delayed by the correct number of cycles.
     */
    @Override
    public void connect(String src, String dst) {
        Building source = findBuilding(src);
        Building target = findBuilding(dst);

        if (source == null) {
            lastConnectSucceeded = false;
            lastConnectMessage = "Error: building '" + src + "' not found.";
            out.println(lastConnectMessage);
            return;
        }
        if (target == null) {
            lastConnectSucceeded = false;
            lastConnectMessage = "Error: building '" + dst + "' not found.";
            out.println(lastConnectMessage);
            return;
        }

        try {
            if (constructionManager.isRoadPending(src, dst)) {
                lastConnectSucceeded = false;
                lastConnectMessage = "Error: connection '" + src + "' -> '" + dst
                        + "' is already under construction.";
                out.println(lastConnectMessage);
                return;
            }

            int[] sp = world.getBuildingPosition(src);
            int[] dp = world.getBuildingPosition(dst);
            int newRoadTiles = world.countNewRoadTilesForConnection(sp[0], sp[1], dp[0], dp[1]);
            Map<String, Integer> constructionCost = toRoadConstructionCost(newRoadTiles);
            if (!constructionCost.isEmpty()) {
                if (!canObtainConstructionCost(constructionCost)) {
                    lastConnectSucceeded = false;
                    lastConnectMessage = "Error: cannot connect '" + src + "' to '" + dst
                            + "': road construction resources are not currently obtainable.";
                    out.println(lastConnectMessage);
                    return;
                }

                target.addPendingConstructionReceipts(constructionCost);
                ConstructionManager.PendingRoadConnection pending =
                        constructionManager.addRoadProject(source, target, constructionCost, newRoadTiles);
                constructionManager.tryAssignRobots(currentCycle, out);
                lastConnectSucceeded = true;
                lastConnectMessage = pending.robotAssigned
                        ? "[connect] " + src + " -> " + dst
                                + " under construction (" + newRoadTiles + " new road tile(s))"
                        : "[connect] " + src + " -> " + dst
                                + " queued for construction robot (" + newRoadTiles
                                + " new road tile(s))";
                out.println(lastConnectMessage);
                return;
            }

            int latency = connectionManager.activateConnection(source, target);
            lastConnectSucceeded = true;
            lastConnectMessage = "[connect] " + src + " -> " + dst
                    + " (transit latency: " + latency + " cycle(s))";
            out.println(lastConnectMessage);
        } catch (IllegalStateException e) {
            lastConnectSucceeded = false;
            lastConnectMessage = "Error: cannot connect '" + src + "' to '" + dst
                    + "': " + e.getMessage();
            out.println(lastConnectMessage);
        }
    }

    @Override
    public void disconnect(String src, String dst) {
        Building source = findBuilding(src);
        Building target = findBuilding(dst);

        if (source == null) {
            out.println("Error: building '" + src + "' not found.");
            return;
        }
        if (target == null) {
            out.println("Error: building '" + dst + "' not found.");
            return;
        }

        if (!connectionManager.hasConnection(src, dst)) {
            out.println("Error: no connection from '" + src + "' to '" + dst + "'.");
            return;
        }

        connectionManager.removeConnection(src, dst);

        List<Building> newSources = new ArrayList<>(target.getSources());
        newSources.remove(source);
        target.setSources(newSources);

        connectionManager.cleanupRoads();

        out.println("[disconnect] " + src + " -> " + dst);
    }

    @Override
    public void removeBuilding(String name) {
        Building target = findBuilding(name);
        if (target == null) {
            out.println("Error: building '" + name + "' not found.");
            return;
        }
        if (target.isPendingRemoval()) {
            out.println("Error: building '" + name + "' is already pending removal.");
            return;
        }

        if (target.canRemoveNow()) {
            doRemoveBuilding(target);
        } else {
            target.markPendingRemoval();
            out.println("[remove] '" + name + "' is draining before removal.");
        }
    }

    /**
     * Builds a new runtime building from a phase-3 buildable type.
     *
     * <p>If the type has no resource cost, the building is usable immediately.
     * Otherwise the location is reserved, the building is shown as under
     * construction, and construction materials are requested from existing
     * operational buildings.
     */
    public void buildBuilding(String name, String typeName, int x, int y) {
        if (findBuilding(name) != null) {
            failBuild("Error: building '" + name + "' already exists.");
            return;
        }
        BuildableBuildingType type = buildingFactory.getType(typeName);
        if (type == null) {
            failBuild("Error: buildable type '" + typeName + "' not found.");
            return;
        }
        if (world.isOccupied(x, y)) {
            failBuild("Error: location (" + x + "," + y + ") is already occupied.");
            return;
        }

        Map<String, Integer> constructionCost = buildingFactory.toCostMap(type.getCost());
        if (!constructionCost.isEmpty() && !canObtainConstructionCost(constructionCost)) {
            failBuild("Error: cannot build '" + name
                    + "': construction resources are not currently obtainable.");
            return;
        }

        Building building = buildingFactory.create(name, type);
        building.setLocation(x, y);
        policyManager.applyDefaultPoliciesTo(building);
        if (!constructionCost.isEmpty()) {
            building.markUnderConstruction(constructionCost);
        }
        buildings.add(building);
        world.placeBuilding(x, y, name);

        if (constructionCost.isEmpty()) {
            lastBuildSucceeded = true;
            lastBuildMessage = "[build] " + name + " built as " + typeName
                    + " at (" + x + "," + y + ")";
            out.println(lastBuildMessage);
            return;
        }

        ConstructionManager.PendingBuildingConstruction pending =
                constructionManager.addBuildingProject(building, typeName, constructionCost);
        constructionManager.tryAssignRobots(currentCycle, out);
        lastBuildSucceeded = true;
        lastBuildMessage = pending.robotAssigned
                ? "[build] " + name + " under construction as "
                        + typeName + " at (" + x + "," + y + ")"
                : "[build] " + name + " queued for construction robot as "
                        + typeName + " at (" + x + "," + y + ")";
        out.println(lastBuildMessage);
    }

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    private Map<String, Integer> toRoadConstructionCost(int newRoadTiles) {
        Map<String, Integer> totalCost = new LinkedHashMap<>();
        if (newRoadTiles <= 0) {
            return totalCost;
        }
        for (CostItem cost : roadCost) {
            totalCost.merge(cost.getItem(), cost.getCount() * newRoadTiles, Integer::sum);
        }
        return totalCost;
    }

    private boolean canObtainConstructionCost(Map<String, Integer> constructionCost) {
        for (String item : constructionCost.keySet()) {
            if (selectGlobalSource(item) == null) {
                return false;
            }
        }
        return true;
    }

    private void requestConstructionMaterials(Building building,
                                              Map<String, Integer> constructionCost) {
        for (Map.Entry<String, Integer> entry : constructionCost.entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) {
                Building source = selectGlobalSource(entry.getKey());
                source.processRequest(entry.getKey(), building,
                        orderCounter, currentCycle, verbosity, out);
            }
        }
    }

    private Building selectGlobalSource(String item) {
        Building best = null;
        int bestCount = Integer.MAX_VALUE;
        for (Building building : buildings) {
            if (building.canAcceptRequest(item) && building.getQueueSize() < bestCount) {
                best = building;
                bestCount = building.getQueueSize();
            }
        }
        return best;
    }

    private void doRemoveBuilding(Building building) {
        String name = building.getName();

        constructionManager.cancelBuildingProject(building);
        constructionManager.cancelRoadProjectsFor(name);

        for (Building b : buildings) {
            if (b.getSources().contains(building)) {
                List<Building> updated = new ArrayList<>(b.getSources());
                updated.remove(building);
                b.setSources(updated);
            }
        }

        connectionManager.removeAllConnectionsFor(name);
        connectionManager.cleanupRoads();

        world.removeBuildingFromGrid(name);
        buildings.remove(building);
        constructionManager.tryAssignRobots(currentCycle, out);

        out.println("[remove complete] '" + name + "' has been removed.");
    }

    private void checkPendingRemovals() {
        List<Building> toRemove = new ArrayList<>();
        for (Building building : buildings) {
            if (building.isPendingRemoval() && building.canRemoveNow()) {
                toRemove.add(building);
            }
        }
        for (Building building : toRemove) {
            doRemoveBuilding(building);
        }
    }

    private void failBuild(String message) {
        lastBuildSucceeded = false;
        lastBuildMessage = message;
        out.println(message);
    }

    /**
     * Returns the current transit latency between two buildings.
     *
     * <p>If no explicit road connection has been planned, this returns 0,
     * which matches the direct-adjacency/evolution-1 behaviour in the current
     * runtime model.
     */
    public int getTransitLatencyBetween(String producerName, String requesterName) {
        return connectionManager.getTransitLatency(producerName, requesterName);
    }

    /**
     * Executes one simulation cycle.
     */
    private void advanceCycle() {
        currentCycle++;

        // Phase 0: deliver items that have finished travelling this cycle.
        List<PendingDelivery> due = pendingDeliveries.remove(currentCycle);
        if (due != null) {
            for (PendingDelivery pd : due) {
                pd.requester.receiveItem(pd.itemName, 1, currentCycle);
                if (verbosity >= 1) {
                    out.println("[ingredient delivered]: " + pd.itemName
                            + " to " + pd.requester.getName()
                            + " from " + pd.producerName
                            + " on cycle " + currentCycle);
                    for (String report : pd.requester.getReadyOrderReports()) {
                        out.println(report);
                    }
                }
            }
        }

        for (Building b : buildings) {
            b.onCycleStart(currentCycle);
        }

        // Phase 1: tick and collect completions (in input-file order).
        List<CompletedWork> completions = new ArrayList<>();
        for (Building b : buildings) {
            for (Order completed : b.tickCompletedOrders()) {
                completions.add(new CompletedWork(b, completed));
            }
        }

        // Phase 2: deliver completed items (with transit latency) and report.
        for (CompletedWork cw : completions) {
            Order order = cw.order;
            Building producer = cw.producer;

            if (order.isUserRequested()) {
                out.println("[order complete] Order " + order.getOrderNum()
                        + " completed (" + order.getItemName()
                        + ") at time " + currentCycle);
                pendingUserOrders.remove(order);
            } else {
                Building requester = order.getRequester();
                int latency = connectionManager.getTransitLatency(
                        producer.getName(), requester.getName());

                if (latency == 0) {
                    // Direct adjacency: same-cycle delivery (evolution-1 behaviour).
                    requester.receiveItem(order.getItemName(), 1, currentCycle);
                    if (verbosity >= 1) {
                        out.println("[ingredient delivered]: " + order.getItemName()
                                + " to " + requester.getName()
                                + " from " + producer.getName()
                                + " on cycle " + currentCycle);
                        for (String report : requester.getReadyOrderReports()) {
                            out.println(report);
                        }
                    }
                } else {
                    // Schedule delivery for currentCycle + latency.
                    int deliveryCycle = currentCycle + latency;
                    pendingDeliveries
                            .computeIfAbsent(deliveryCycle, k -> new ArrayList<>())
                            .add(new PendingDelivery(
                                    requester,
                                    producer.getName(),
                                    order.getItemName()));
                    if (verbosity >= 1) {
                        out.println("[in transit]: " + order.getItemName()
                                + " from " + producer.getName()
                                + " to " + requester.getName()
                                + ", arrives at cycle " + deliveryCycle);
                    }
                }
            }
        }

        constructionManager.completeReadyBuildings(currentCycle, out);
        constructionManager.completeReadyRoads(currentCycle, out);
        constructionManager.tryAssignRobots(currentCycle, out);
        checkPendingRemovals();

        // Phase 3: per-cycle maintenance hooks.
        for (Building b : buildings) {
            b.performCycleMaintenance(orderCounter, currentCycle, verbosity, out);
        }

        // Phase 4: try to start work on the next ready order.
        for (Building b : buildings) {
            b.tryStartWork(currentCycle, verbosity, out);
        }
    }

    /**
     * Finds a building by name.
     */
    private Building findBuilding(String name) {
        for (Building b : buildings) {
            if (b.getName().equals(name)) {
                return b;
            }
        }
        return null;
    }

    public List<Building> getBuildings() {
        return buildings;
    }

    /**
     * Returns the currently planned road tiles in the world.
     */
    public List<Road> getRoads() {
        return new ArrayList<>(world.getRoads());
    }

    public boolean wasLastConnectSuccessful() {
        return lastConnectSucceeded;
    }

    public String getLastConnectMessage() {
        return lastConnectMessage;
    }

    public boolean wasLastBuildSuccessful() {
        return lastBuildSucceeded;
    }

    public String getLastBuildMessage() {
        return lastBuildMessage;
    }

    public List<BuildableBuildingType> getBuildableBuildingTypes() {
        return buildingFactory.getAllTypes();
    }

    public List<CostItem> getRoadCost() {
        return new ArrayList<>(roadCost);
    }

    public int getTotalConstructionRobots() {
        return constructionManager.getTotalRobots();
    }

    public int getAvailableConstructionRobots() {
        return constructionManager.getAvailableRobots();
    }

    // -----------------------------------------------------------------------
    // Inner classes
    // -----------------------------------------------------------------------

    private static class CompletedWork {
        final Building producer;
        final Order order;

        CompletedWork(Building producer, Order order) {
            this.producer = producer;
            this.order = order;
        }
    }

    /**
     * An item travelling through the road network to reach its destination.
     */
    private static class PendingDelivery {
        final Building requester;
        final String producerName;
        final String itemName;

        PendingDelivery(Building requester, String producerName, String itemName) {
            this.requester = requester;
            this.producerName = producerName;
            this.itemName = itemName;
        }
    }

}
