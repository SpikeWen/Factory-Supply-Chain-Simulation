package edu.duke.ece651.factorysim.simulation;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Order;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.Storage;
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

    /** Global recipe registry (output name → Recipe). */
    private final Map<String, Recipe> recipeRegistry;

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

    /** Runtime-buildable type definitions keyed by display/type name. */
    private final Map<String, BuildableBuildingType> buildableTypes;

    /** Cost for each newly placed road tile. */
    private final List<CostItem> roadCost;

    /**
     * Transit latency lookup: producer name → requester name → road-segment count.
     * 0 means direct adjacency (same behaviour as evolution 1).
     */
    private final Map<String, Map<String, Integer>> transitLatencyMap = new HashMap<>();

    /**
     * Items in transit: delivery cycle → list of pending deliveries due that cycle.
     */
    private final TreeMap<Integer, List<PendingDelivery>> pendingDeliveries = new TreeMap<>();

    /** Road connections waiting for their construction materials. */
    private final List<PendingRoadConnection> pendingRoadConnections = new ArrayList<>();
    /** Buildings waiting to complete runtime construction. */
    private final List<PendingBuildingConstruction> pendingBuildingConstructions = new ArrayList<>();
    /** Total robots available for construction work. */
    private final int totalConstructionRobots;
    /** Currently available robots. */
    private int availableConstructionRobots;
    /** Monotonic id used to preserve FIFO ordering across construction queues. */
    private long nextConstructionProjectId = 0;

    /** Most recent connect command result for UI feedback. */
    private boolean lastConnectSucceeded = true;
    private String lastConnectMessage = "";
    private boolean lastBuildSucceeded = true;
    private String lastBuildMessage = "";
    private RequestPolicy defaultRequestPolicy = RequestPolicy.FIFO;
    private SourcePolicy defaultSourcePolicy = SourcePolicy.QLEN;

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
        this.recipeRegistry = recipeRegistry;
        this.out = out;
        this.buildableTypes = buildBuildableTypeRegistry(buildableTypes);
        this.roadCost = new ArrayList<>(roadCost);
        this.totalConstructionRobots = constructionRobots;
        this.availableConstructionRobots = constructionRobots;

        // Build the world grid with all building positions.
        this.world = new World();
        for (Building b : this.buildings) {
            world.placeBuilding(b.getX(), b.getY(), b.getName());
            b.setRequestPolicyToDefault(defaultRequestPolicy);
            b.setSourcePolicyToDefault(defaultSourcePolicy);
        }

        // Plan roads for all source connections defined in the input file.
        for (Building b : this.buildings) {
            for (Building source : b.getSources()) {
                placeRoads(source.getName(), b.getName());
            }
        }
    }

    public RequestPolicy getDefaultRequestPolicy() {
        return defaultRequestPolicy;
    }

    public SourcePolicy getDefaultSourcePolicy() {
        return defaultSourcePolicy;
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
        defaultRequestPolicy = policy;
        for (Building building : buildings) {
            building.applyDefaultRequestPolicy(policy);
        }
    }

    public void setDefaultSourcePolicy(SourcePolicy policy) {
        defaultSourcePolicy = policy;
        for (Building building : buildings) {
            building.applyDefaultSourcePolicy(policy);
        }
    }

    public boolean setRequestPolicyForBuilding(String buildingName, RequestPolicy policy) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setExplicitRequestPolicy(policy);
        return true;
    }

    public boolean setSourcePolicyForBuilding(String buildingName, SourcePolicy policy) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setExplicitSourcePolicy(policy);
        return true;
    }

    public boolean resetRequestPolicyForBuilding(String buildingName) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setRequestPolicyToDefault(defaultRequestPolicy);
        return true;
    }

    public boolean resetSourcePolicyForBuilding(String buildingName) {
        Building building = findBuilding(buildingName);
        if (building == null) {
            return false;
        }
        building.setSourcePolicyToDefault(defaultSourcePolicy);
        return true;
    }

    public void setAllRequestPolicies(RequestPolicy policy) {
        for (Building building : buildings) {
            building.setExplicitRequestPolicy(policy);
        }
    }

    public void setAllSourcePolicies(SourcePolicy policy) {
        for (Building building : buildings) {
            building.setExplicitSourcePolicy(policy);
        }
    }

    public void resetAllRequestPoliciesToDefault() {
        for (Building building : buildings) {
            building.setRequestPolicyToDefault(defaultRequestPolicy);
        }
    }

    public void resetAllSourcePoliciesToDefault() {
        for (Building building : buildings) {
            building.setSourcePolicyToDefault(defaultSourcePolicy);
        }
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
            if (isRoadConnectionPending(src, dst)) {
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

                PendingRoadConnection pending = new PendingRoadConnection(
                        nextConstructionProjectId++, source, target, constructionCost, newRoadTiles);
                target.addPendingConstructionReceipts(constructionCost);
                pendingRoadConnections.add(pending);
                tryStartQueuedConstructionProjects();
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

            int latency = activateConnection(source, target);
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

        Map<String, Integer> srcMap = transitLatencyMap.get(src);
        if (srcMap == null || !srcMap.containsKey(dst)) {
            out.println("Error: no connection from '" + src + "' to '" + dst + "'.");
            return;
        }

        srcMap.remove(dst);
        if (srcMap.isEmpty()) {
            transitLatencyMap.remove(src);
        }

        List<Building> newSources = new ArrayList<>(target.getSources());
        newSources.remove(source);
        target.setSources(newSources);

        List<String[]> remaining = collectRemainingConnections();
        Map<String, Integer> newLatencies = world.cleanupUnusedRoads(remaining);
        updateLatenciesAfterCleanup(newLatencies);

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
        BuildableBuildingType type = buildableTypes.get(typeName);
        if (type == null) {
            failBuild("Error: buildable type '" + typeName + "' not found.");
            return;
        }
        if (world.isOccupied(x, y)) {
            failBuild("Error: location (" + x + "," + y + ") is already occupied.");
            return;
        }

        Map<String, Integer> constructionCost = toCostMap(type.getCost());
        if (!constructionCost.isEmpty() && !canObtainConstructionCost(constructionCost)) {
            failBuild("Error: cannot build '" + name
                    + "': construction resources are not currently obtainable.");
            return;
        }

        Building building = createBuildingFromType(name, type);
        building.setLocation(x, y);
        building.setRequestPolicyToDefault(defaultRequestPolicy);
        building.setSourcePolicyToDefault(defaultSourcePolicy);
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

        PendingBuildingConstruction pending = new PendingBuildingConstruction(
                nextConstructionProjectId++, building, typeName, constructionCost);
        pendingBuildingConstructions.add(pending);
        tryStartQueuedConstructionProjects();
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

    private Map<String, BuildableBuildingType> buildBuildableTypeRegistry(
            List<BuildableBuildingType> types) {
        Map<String, BuildableBuildingType> registry = new LinkedHashMap<>();
        for (BuildableBuildingType type : types) {
            registry.put(type.getName(), type);
        }
        return registry;
    }

    private Building createBuildingFromType(String name, BuildableBuildingType type) {
        if (type.isMine()) {
            return new Mine(name, recipeRegistry.get(type.getMineOutput()));
        }
        if (type.isStorage()) {
            return new Storage(name, type.getStores(), type.getCapacity(),
                    type.getPriority(), new ArrayList<>());
        }
        FactoryType factoryType = new FactoryType(type.getName(), type.getRecipeNames());
        return new Factory(name, factoryType, new ArrayList<>(), recipeRegistry);
    }

    private Map<String, Integer> toCostMap(List<CostItem> costs) {
        Map<String, Integer> costMap = new LinkedHashMap<>();
        for (CostItem cost : costs) {
            costMap.merge(cost.getItem(), cost.getCount(), Integer::sum);
        }
        return costMap;
    }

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

        releaseConstructionRobotIfNeededFor(building);
        removePendingRoadConnectionsFor(name);

        for (Building b : buildings) {
            if (b.getSources().contains(building)) {
                List<Building> updated = new ArrayList<>(b.getSources());
                updated.remove(building);
                b.setSources(updated);
            }
        }

        transitLatencyMap.remove(name);
        for (Map<String, Integer> map : transitLatencyMap.values()) {
            map.remove(name);
        }

        List<String[]> remaining = collectRemainingConnections();
        Map<String, Integer> newLatencies = world.cleanupUnusedRoads(remaining);
        updateLatenciesAfterCleanup(newLatencies);

        world.removeBuildingFromGrid(name);
        buildings.remove(building);
        tryStartQueuedConstructionProjects();

        out.println("[remove complete] '" + name + "' has been removed.");
    }

    private List<String[]> collectRemainingConnections() {
        List<String[]> pairs = new ArrayList<>();
        for (Map.Entry<String, Map<String, Integer>> outer : transitLatencyMap.entrySet()) {
            for (String dst : outer.getValue().keySet()) {
                pairs.add(new String[] { outer.getKey(), dst });
            }
        }
        return pairs;
    }

    private void updateLatenciesAfterCleanup(Map<String, Integer> newLatencies) {
        transitLatencyMap.clear();
        for (Map.Entry<String, Integer> entry : newLatencies.entrySet()) {
            String[] parts = entry.getKey().split("->");
            transitLatencyMap
                    .computeIfAbsent(parts[0], k -> new HashMap<>())
                    .put(parts[1], entry.getValue());
        }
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

    private void completeReadyConstructionProjects() {
        for (int i = 0; i < pendingBuildingConstructions.size();) {
            PendingBuildingConstruction pending = pendingBuildingConstructions.get(i);
            if (!pending.robotAssigned || !pending.building.hasConstructionMaterials()) {
                i++;
                continue;
            }

            pending.building.completeConstruction();
            pending.building.removePendingConstructionReceipts(pending.cost);
            releaseConstructionRobot();
            out.println("[build complete] " + pending.building.getName()
                    + " completed at time " + currentCycle);
            pendingBuildingConstructions.remove(i);
        }
    }

    private void completeReadyRoadConnections() {
        for (int i = 0; i < pendingRoadConnections.size();) {
            PendingRoadConnection pending = pendingRoadConnections.get(i);
            if (!pending.robotAssigned || !pending.target.hasItems(pending.cost)) {
                i++;
                continue;
            }

            pending.target.consumeItems(pending.cost);
            try {
                int latency = activateConnection(pending.source, pending.target);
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
            releaseConstructionRobot();
            pendingRoadConnections.remove(i);
        }
    }

    private void failBuild(String message) {
        lastBuildSucceeded = false;
        lastBuildMessage = message;
        out.println(message);
    }

    /**
     * Places roads between the buildings named {@code src} and {@code dst} and
     * records the resulting transit latency. Safe to call multiple times for the
     * same pair (roads are reused; latency is updated with the shortest found).
     */
    private void placeRoads(String src, String dst) {
        int[] sp = world.getBuildingPosition(src);
        int[] dp = world.getBuildingPosition(dst);
        int latency = world.addConnection(sp[0], sp[1], dp[0], dp[1]);

        transitLatencyMap
                .computeIfAbsent(src, k -> new HashMap<>())
                .merge(dst, latency, Math::min);
    }

    private int activateConnection(Building source, Building target) {
        placeRoads(source.getName(), target.getName());
        if (!target.getSources().contains(source)) {
            target.addSource(source);
        }
        return getTransitLatency(source.getName(), target.getName());
    }

    private boolean isRoadConnectionPending(String src, String dst) {
        for (PendingRoadConnection pending : pendingRoadConnections) {
            if (pending.source.getName().equals(src)
                    && pending.target.getName().equals(dst)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the transit latency (in cycles) from {@code producerName} to
     * {@code requesterName}. Returns 0 if no connection was planned (direct
     * adjacency / evolution-1 behaviour).
     */
    private int getTransitLatency(String producerName, String requesterName) {
        return transitLatencyMap
                .getOrDefault(producerName, Collections.emptyMap())
                .getOrDefault(requesterName, 0);
    }

    /**
     * Returns the current transit latency between two buildings.
     *
     * <p>If no explicit road connection has been planned, this returns 0,
     * which matches the direct-adjacency/evolution-1 behaviour in the current
     * runtime model.
     */
    public int getTransitLatencyBetween(String producerName, String requesterName) {
        return getTransitLatency(producerName, requesterName);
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
                int latency = getTransitLatency(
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

        completeReadyConstructionProjects();
        completeReadyRoadConnections();
        tryStartQueuedConstructionProjects();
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
        return new ArrayList<>(buildableTypes.values());
    }

    public List<CostItem> getRoadCost() {
        return new ArrayList<>(roadCost);
    }

    public int getTotalConstructionRobots() {
        return totalConstructionRobots;
    }

    public int getAvailableConstructionRobots() {
        return availableConstructionRobots;
    }

    private void tryStartQueuedConstructionProjects() {
        while (availableConstructionRobots > 0) {
            PendingBuildingConstruction nextBuild = null;
            PendingRoadConnection nextRoad = null;

            for (PendingBuildingConstruction pending : pendingBuildingConstructions) {
                if (!pending.robotAssigned
                        && (nextBuild == null || pending.projectId < nextBuild.projectId)) {
                    nextBuild = pending;
                }
            }
            for (PendingRoadConnection pending : pendingRoadConnections) {
                if (!pending.robotAssigned
                        && (nextRoad == null || pending.projectId < nextRoad.projectId)) {
                    nextRoad = pending;
                }
            }

            if (nextBuild == null && nextRoad == null) {
                return;
            }

            if (nextRoad == null
                    || (nextBuild != null && nextBuild.projectId < nextRoad.projectId)) {
                assignRobot(nextBuild);
            } else {
                assignRobot(nextRoad);
            }
        }
    }

    private void assignRobot(PendingBuildingConstruction pending) {
        if (pending == null || pending.robotAssigned || availableConstructionRobots <= 0) {
            return;
        }
        pending.robotAssigned = true;
        availableConstructionRobots--;
        if (!pending.materialsRequested) {
            requestConstructionMaterials(pending.building, pending.cost);
            pending.materialsRequested = true;
            for (Building b : buildings) {
                b.tryStartWork(currentCycle, verbosity, out);
            }
        }
        out.println("[construction started] " + pending.building.getName()
                + " assigned a construction robot at time " + currentCycle);
    }

    private void assignRobot(PendingRoadConnection pending) {
        if (pending == null || pending.robotAssigned || availableConstructionRobots <= 0) {
            return;
        }
        pending.robotAssigned = true;
        availableConstructionRobots--;
        if (!pending.materialsRequested) {
            requestConstructionMaterials(pending.target, pending.cost);
            pending.materialsRequested = true;
            for (Building b : buildings) {
                b.tryStartWork(currentCycle, verbosity, out);
            }
        }
        out.println("[construction started] " + pending.source.getName() + " -> "
                + pending.target.getName()
                + " assigned a construction robot at time " + currentCycle);
    }

    private void releaseConstructionRobot() {
        if (availableConstructionRobots < totalConstructionRobots) {
            availableConstructionRobots++;
        }
    }

    private void releaseConstructionRobotIfNeededFor(Building building) {
        for (int i = 0; i < pendingBuildingConstructions.size(); i++) {
            PendingBuildingConstruction pending = pendingBuildingConstructions.get(i);
            if (pending.building == building) {
                pending.building.removePendingConstructionReceipts(pending.cost);
                if (pending.robotAssigned) {
                    releaseConstructionRobot();
                }
                pendingBuildingConstructions.remove(i);
                break;
            }
        }
    }

    private void removePendingRoadConnectionsFor(String buildingName) {
        for (int i = 0; i < pendingRoadConnections.size();) {
            PendingRoadConnection pending = pendingRoadConnections.get(i);
            if (pending.source.getName().equals(buildingName)
                    || pending.target.getName().equals(buildingName)) {
                pending.target.removePendingConstructionReceipts(pending.cost);
                if (pending.robotAssigned) {
                    releaseConstructionRobot();
                }
                pendingRoadConnections.remove(i);
                continue;
            }
            i++;
        }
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

    private static class PendingRoadConnection {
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

    private static class PendingBuildingConstruction {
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
}
