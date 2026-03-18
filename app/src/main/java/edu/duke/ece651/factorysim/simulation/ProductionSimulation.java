package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Core runtime implementation of the factory simulation.
 *
 * <p>Implements {@link Simulation} so that it can be wired directly into
 * {@code CommandProcessor} without any changes to the CLI layer.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Hold the ordered list of {@link Building}s (in JSON input-file order).</li>
 *   <li>Track the global order counter and the current cycle number.</li>
 *   <li>Drive each time-step: tick active work, deliver completed items, start
 *       new work.</li>
 *   <li>Report completions of user-requested orders and (optionally) verbose
 *       diagnostic output.</li>
 * </ul>
 */
public class ProductionSimulation implements Simulation {

    /** Buildings in JSON input-file order (determines output ordering at verbosity 1+). */
    private final List<Building> buildings;

    /** Global recipe registry (output name → Recipe). */
    private final Map<String, Recipe> recipeRegistry;

    /** Global order counter; incremented for every Order created (including sub-orders). */
    private final int[] orderCounter = {0};

    /** Current simulation time step. */
    private int currentCycle = 0;

    /**
     * Pending user-requested orders that have not yet completed.
     * Used by {@link #finish()} to determine when the simulation is done.
     */
    private final List<Order> pendingUserOrders = new ArrayList<>();

    /** Current verbosity level (0 = completions only, 1 = + assignments/deliveries, 2 = + selections). */
    private int verbosity = 0;

    /** Output stream for all simulation messages. */
    private final PrintStream out;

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
    }

    /**
     * Returns the current simulation cycle number.
     *
     * @return current cycle (0-based)
     */
    public int getCurrentCycle() {
        return currentCycle;
    }

    /**
     * Sets the verbosity level for simulation output.
     *
     * <p>Levels:
     * <ul>
     *   <li>0 – only user-order completions are printed.</li>
     *   <li>1 – also prints ingredient assignments and deliveries.</li>
     *   <li>2 – also prints source and recipe selection details.</li>
     * </ul>
     *
     * @param level the verbosity level
     */
    public void setVerbosity(int level) {
        this.verbosity = level;
    }

    /**
     * Returns the current verbosity level.
     *
     * @return verbosity level
     */
    public int getVerbosity() {
        return verbosity;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Finds the named building, validates that it can produce the item, and
     * initiates the depth-first ingredient-assignment traversal.
     *
     * @throws IllegalArgumentException if the building name is not found, the
     *         recipe name is not found, or the building cannot produce the item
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

        // The top-level order gets a null requester (user-requested).
        // processRequest will DFS-assign all sub-ingredient orders.
        // Capture the counter value before the call: that is the order number
        // assigned to the user-requested order (it is always created first in
        // the DFS).
        int userOrderNum = orderCounter[0];
        target.processRequest(item, null, orderCounter, currentCycle, verbosity, out);

        // Find the user order by its order number and register it as pending.
        for (Order o : target.orderQueue) {
            if (o.getOrderNum() == userOrderNum) {
                pendingUserOrders.add(o);
                break;
            }
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Advances the simulation by {@code n} time steps, printing completion
     * messages for any user-requested orders that finish during those steps.
     * After all steps, prints the updated prompt {@code "<cycle>>"}.
     */
    @Override
    public void step(int n) {
        for (int i = 0; i < n; i++) {
            advanceCycle();
        }
        out.print(currentCycle + "> ");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs the simulation until all user-requested orders have been completed,
     * then prints the completion message and exits.  If there are no pending
     * user orders, exits immediately.
     */
    @Override
    public void finish() {
        while (!pendingUserOrders.isEmpty()) {
            advanceCycle();
        }
        out.println("Simulation completed at time-step " + currentCycle);
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    /**
     * Executes one simulation time step:
     * <ol>
     *   <li>Tick all buildings' active work (advance latency counters).</li>
     *   <li>For each completed order: deliver to requester or report to user.</li>
     *   <li>Try to start new work on each building.</li>
     * </ol>
     */
    private void advanceCycle() {
        currentCycle++;

        // Phase 1: tick and collect completions (in input-file order)
        List<CompletedWork> completions = new ArrayList<>();
        for (Building b : buildings) {
            Order completed = b.tickWork();
            if (completed != null) {
                completions.add(new CompletedWork(b, completed));
            }
        }

        // Phase 2: deliver completed items and report
        for (CompletedWork cw : completions) {
            Order order = cw.order;
            Building producer = cw.producer;

            if (order.isUserRequested()) {
                // Report user-order completion (all verbosity levels)
                out.println("[order complete] Order " + order.getOrderNum()
                        + " completed (" + order.getItemName()
                        + ") at time " + currentCycle);
                pendingUserOrders.remove(order);
            } else {
                // Deliver to the requesting building's storage
                Building requester = order.getRequester();
                requester.receiveItem(order.getItemName(), 1);
                if (verbosity >= 1) {
                    out.println("[ingredient delivered]: " + order.getItemName()
                            + " to " + requester.getName()
                            + " from " + producer.getName()
                            + " on cycle " + currentCycle);
                    for (String report : requester.getReadyOrderReports()) {
                        out.println(report);
                    }
                }
            }
        }

        // Phase 3: try to start work on the next ready order
        for (Building b : buildings) {
            b.tryStartWork(currentCycle, verbosity, out);
        }
    }

    /**
     * Finds a building by name.
     *
     * @param name the building name to search for
     * @return the matching {@link Building}, or {@code null} if not found
     */
    private Building findBuilding(String name) {
        for (Building b : buildings) {
            if (b.getName().equals(name)) {
                return b;
            }
        }
        return null;
    }

    /**
     * Simple container pairing a producer building with its completed order.
     */
    private static class CompletedWork {
        final Building producer;
        final Order order;

        CompletedWork(Building producer, Order order) {
            this.producer = producer;
            this.order = order;
        }
    }
}
