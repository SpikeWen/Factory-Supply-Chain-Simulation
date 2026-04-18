package edu.duke.ece651.factorysim.model;

import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class for all runtime buildings in the factory simulation.
 * Each building holds a FIFO order queue, a storage map of delivered items,
 * and a reference to the currently active order.
 * Concrete subclasses: {@link Mine} (raw resources) and {@link Factory}
 * (recipe-based).
 * Each time step: {@link #tickWork()} advances production, completed items are
 * delivered,
 * then {@link #tryStartWork(int, int, PrintStream)} starts the next eligible
 * order.
 */
public abstract class Building {
    protected final String name;// which is unique

    /**
     * Source buildings in input-file order. Order matters for tie-breaking
     * during the default "fewest-queue-items" source-selection policy.
     */
    protected final List<Building> sources;

    /**
     * FIFO queue of pending orders (oldest at front).
     * The currently active order is also kept at the front and tracked
     * separately by {@link #currentWork}.
     */
    protected final LinkedList<Order> orderQueue;

    /**
     * Items delivered to this building that are available to satisfy recipe
     * ingredients. Maps item name → count available.
     */
    protected final Map<String, Integer> storage;

    /**
     * The order currently being produced, or {@code null} when idle.
     * Always equal to {@code orderQueue.peekFirst()} during active production.
     */
    protected Order currentWork;
    protected int x;
    protected int y;
    private boolean underConstruction;
    private final Map<String, Integer> constructionCost;
    private boolean pendingRemoval = false;

    /**
     * Returns the x coordinate of this building.
     *
     * @return the x coordinate
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the y coordinate of this building.
     *
     * @return the y coordinate
     */
    public int getY() {
        return y;
    }

    /**
     * Sets the location of this building.
     *
     * @param x is the x coordinate
     * @param y is the y coordinate
     */
    public void setLocation(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Constructs a Building.
     *
     * @param name    the unique name of this building
     * @param sources the ordered list of source buildings (may be empty)
     */
    protected Building(String name, List<Building> sources) {
        this.name = name;
        this.sources = new ArrayList<>(sources);
        this.orderQueue = new LinkedList<>();
        this.storage = new HashMap<>();
        this.currentWork = null;
        this.underConstruction = false;
        this.constructionCost = new HashMap<>();
        setLocation(0, 0);
    }

    /**
     * Returns the name of this building.
     *
     * @return the building name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns an unmodifiable view of this building's source list.
     *
     * @return source buildings in input-file order
     */
    public List<Building> getSources() {
        return Collections.unmodifiableList(sources);
    }

    public void setSources(List<Building> newSources) {
        this.sources.clear();
        this.sources.addAll(newSources);
    }

    /**
     * Returns the total number of orders in this building's queue (active +
     * waiting).
     * Used by the fewest-queue-items source-selection policy.
     *
     * @return total queue length
     */
    public int getQueueSize() {
        return orderQueue.size();
    }

    /**
     * Gets an unmodifiable view of the current order queue.
     *
     * @return the order queue
     */
    public List<Order> getOrderQueue() {
        return Collections.unmodifiableList(orderQueue);
    }

    /**
     * Adds one source building.
     *
     * @param source the source building
     */
    public void addSource(Building source) {
        sources.add(source);
    }

    public boolean isUnderConstruction() {
        return underConstruction;
    }

    public void markUnderConstruction(Map<String, Integer> cost) {
        constructionCost.clear();
        constructionCost.putAll(cost);
        underConstruction = !constructionCost.isEmpty();
    }

    public Map<String, Integer> getConstructionCost() {
        return Collections.unmodifiableMap(constructionCost);
    }

    public boolean hasConstructionMaterials() {
        return hasItems(constructionCost);
    }

    public boolean hasItems(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            if (storage.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public void consumeItems(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            String item = entry.getKey();
            int remaining = storage.getOrDefault(item, 0) - entry.getValue();
            if (remaining <= 0) {
                storage.remove(item);
            } else {
                storage.put(item, remaining);
            }
        }
    }

    public void completeConstruction() {
        if (!underConstruction || !hasConstructionMaterials()) {
            return;
        }
        consumeItems(constructionCost);
        constructionCost.clear();
        underConstruction = false;
    }

    public void markPendingRemoval() {
        this.pendingRemoval = true;
    }

    public boolean isPendingRemoval() {
        return pendingRemoval;
    }

    /** Returns true if this building can be removed immediately (queue drained). */
    public boolean canRemoveNow() {
        return orderQueue.isEmpty();
    }

    /**
     * Returns {@code true} if this building can produce the specified item.
     *
     * @param itemName the item to check
     * @return true if this building has a suitable recipe
     */
    public abstract boolean canProduce(String itemName);

    /**
     * Returns the recipe used to produce the given item, or {@code null} if
     * this building has no matching recipe.
     *
     * @param itemName the item to look up
     * @return the matching {@link Recipe}, or {@code null}
     */
    public abstract Recipe getRecipeFor(String itemName);

    /**
     * log printing when verbosity >=1(verbose=2)
     * enqueues an {@link Order}, and recursively requests sub-ingredients
     * depth-first.
     *
     * @param itemName  the item to produce
     * @param requester the building that needs the item, or {@code null} for a user
     *                  request
     * @param counter   one-element array holding the next order number to assign
     * @param cycleNum  current simulation cycle
     * @param verbosity current verbosity level
     * @param out       output stream for log messages
     */
    public abstract void processRequest(String itemName, Building requester,
            int[] counter, int cycleNum,
            int verbosity, PrintStream out);

    /**
     * Delivers a completed item into this building's storage.
     *
     * @param itemName the name of the delivered item
     * @param count    the quantity delivered (typically 1)
     */
    public void receiveItem(String itemName, int count) {
        storage.merge(itemName, count, Integer::sum);
    }

    /**
     * Delivers an item on a specific cycle.
     *
     * <p>
     * The default behavior is immediate availability.
     *
     * @param itemName is the delivered item name
     * @param count    is the quantity delivered
     * @param cycleNum is the delivery cycle
     */
    public void receiveItem(String itemName, int count, int cycleNum) {
        receiveItem(itemName, count);
    }

    /**
     * Cycle-start hook.
     *
     * @param cycleNum is the current cycle number
     */
    public void onCycleStart(int cycleNum) {
        // Default buildings do not need cycle-start logic.
    }

    /**
     * Advances the active order by one time step.
     * Returns the completed {@link Order} if it finishes this step, or {@code null}
     * if idle/in-progress.
     */
    public Order tickWork() {
        if (underConstruction) {
            return null;
        }
        if (currentWork == null) {
            return null;
        }
        boolean done = currentWork.tick();
        if (done) {
            Order completed = currentWork;
            orderQueue.removeFirst();
            currentWork = null;
            return completed;
        }
        return null;
    }

    /**
     * Returns every order completed on this cycle.
     *
     * <p>
     * The default implementation wraps {@link #tickWork()}.
     *
     * @return completed orders for this cycle
     */
    public List<Order> tickCompletedOrders() {
        Order completed = tickWork();
        if (completed == null) {
            return Collections.emptyList();
        }
        return List.of(completed);
    }

    /**
     * Starts work on the oldest queued order if the building is idle and
     * all required ingredients are in storage. Consumes those ingredients on start.
     * At verbosity>= 2 prints recipe selection details before starting.
     *
     * @param cycleNum  current simulation cycle
     * @param verbosity current verbosity level
     * @param out       output stream for log messages
     */
    public void tryStartWork(int cycleNum, int verbosity, PrintStream out) {
        if (underConstruction) {
            return;
        }
        if (currentWork != null || orderQueue.isEmpty()) {
            return;
        }

        if (verbosity >= 2) {
            out.println("[recipe selection]: " + name + " has fifo on cycle " + cycleNum);
            int idx = 0;
            for (Order o : orderQueue) {
                if (o.isReady(storage)) {
                    out.println(idx + ": is ready");
                } else {
                    out.println(idx + ": is not ready, waiting on {"
                            + formatMissingIngredients(o) + "}");
                }
                idx++;
            }
        }

        Order front = orderQueue.peekFirst();
        if (front != null && front.isReady(storage)) {
            if (verbosity >= 2) {
                out.println("Selecting 0");
            }
            currentWork = front;
            currentWork.startWorking();
            for (Map.Entry<String, Integer> entry : currentWork.getIngredients().entrySet()) {
                String ingredient = entry.getKey();
                int needed = entry.getValue();
                int remaining = storage.get(ingredient) - needed;
                if (remaining == 0) {
                    storage.remove(ingredient);
                } else {
                    storage.put(ingredient, remaining);
                }
            }
        }
    }

    /**
     * Formats the missing ingredients of an order relative to this building's
     * current
     * storage. Used for verbosity 2 recipe selection output.
     * Single missing units are printed as "name"; multiple as "Nx name".
     *
     * @param order the order to inspect
     * @return comma-separated list of missing ingredient descriptions
     */
    private String formatMissingIngredients(Order order) {
        Map<String, Integer> missing = order.getMissingIngredients(storage);
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Integer> entry : missing.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            first = false;
            int count = entry.getValue();
            if (count == 1) {
                sb.append(entry.getKey());
            } else {
                sb.append(count).append("x ").append(entry.getKey());
            }
        }
        return sb.toString();
    }

    /**
     * Print out: "N: itemName is ready"
     * whose ingredients are currently in storage. Used for verbosity 1 output.
     *
     * @return list of ready-order descriptions (may be empty)
     */
    public List<String> getReadyOrderReports() {
        List<String> reports = new ArrayList<>();
        int idx = 0;
        for (Order o : orderQueue) {
            if (o != currentWork && o.isReady(storage)) {
                reports.add("   " + idx + ": " + o.getItemName() + " is ready");
            }
            idx++;
        }
        return reports;
    }

    /**
     * Per-cycle maintenance hook.
     *
     * @param counter   is the shared global order counter
     * @param cycleNum  is the current cycle number
     * @param verbosity is the current verbosity level
     * @param out       is the simulation output stream
     */
    public void performCycleMaintenance(int[] counter, int cycleNum,
            int verbosity, PrintStream out) {
        // Default buildings do not need per-cycle maintenance.
    }

    /**
     * Selects the source with the fewest queued orders that can produce
     * {@code ingredient}.
     * Ties broken by position in the sources list (earliest wins).
     *
     * @param ingredient the ingredient to source
     * @return the selected source, or {@code null} if none can produce it
     */
    protected Building selectSource(String ingredient) {
        Building best = null;
        int bestCount = Integer.MAX_VALUE;
        for (Building source : sources) {
            if (source.canProduce(ingredient)) {
                int count = source.getQueueSize();
                if (count < bestCount) {
                    best = source;
                    bestCount = count;
                }
            }
        }
        return best;
    }
}
