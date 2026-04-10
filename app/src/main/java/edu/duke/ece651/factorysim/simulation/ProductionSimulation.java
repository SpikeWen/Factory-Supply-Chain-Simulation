package edu.duke.ece651.factorysim.simulation;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Order;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Road;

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

    /**
     * Transit latency lookup: producer name → requester name → road-segment count.
     * 0 means direct adjacency (same behaviour as evolution 1).
     */
    private final Map<String, Map<String, Integer>> transitLatencyMap = new HashMap<>();

    /**
     * Items in transit: delivery cycle → list of pending deliveries due that cycle.
     */
    private final TreeMap<Integer, List<PendingDelivery>> pendingDeliveries = new TreeMap<>();

    /** Most recent connect command result for UI feedback. */
    private boolean lastConnectSucceeded = true;
    private String lastConnectMessage = "";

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
        this.buildings = new ArrayList<>(buildings);
        this.recipeRegistry = recipeRegistry;
        this.out = out;

        // Build the world grid with all building positions.
        this.world = new World();
        for (Building b : this.buildings) {
            world.placeBuilding(b.getX(), b.getY(), b.getName());
        }

        // Plan roads for all source connections defined in the input file.
        for (Building b : this.buildings) {
            for (Building source : b.getSources()) {
                placeRoads(source.getName(), b.getName());
            }
        }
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
            placeRoads(src, dst);
            if (!target.getSources().contains(source)) {
                target.addSource(source);
            }
            int latency = getTransitLatency(src, dst);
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

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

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

    /**
     * Returns the transit latency (in cycles) from {@code producerName} to
     * {@code requesterName}. Returns 0 if no connection was planned (direct
     * adjacency / evolution-1 behaviour).
     */
    private int getTransitLatency(String producerName, String requesterName) {
        return transitLatencyMap
                .getOrDefault(producerName, java.util.Collections.emptyMap())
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
