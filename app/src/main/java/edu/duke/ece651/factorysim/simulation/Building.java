package edu.duke.ece651.factorysim.simulation;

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
 *
 * <p>A building maintains:
 * <ul>
 *   <li>A FIFO queue of pending {@link Order}s.</li>
 *   <li>A storage map of completed items waiting to be consumed.</li>
 *   <li>A reference to the order currently being produced.</li>
 * </ul>
 *
 * <p>Concrete subclasses:
 * <ul>
 *   <li>{@link Mine}    – produces raw resources with no sub-ingredient requests.</li>
 *   <li>{@link Factory} – produces items from ingredients sourced from other buildings.</li>
 * </ul>
 *
 * <p>Each time step the simulation calls, in order:
 * <ol>
 *   <li>{@link #tickWork()} on every building to advance active production.</li>
 *   <li>Deliver completed items to requesters (managed by {@link ProductionSimulation}).</li>
 *   <li>{@link #tryStartWork(int, int, PrintStream)} on every building to begin new work.</li>
 * </ol>
 */
public abstract class Building {

    /** The unique name of this building. */
    protected final String name;

    /**
     * Source buildings in input-file order.  Order matters for tie-breaking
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
     * ingredients.  Maps item name → count available.
     */
    protected final Map<String, Integer> storage;

    /**
     * The order currently being produced, or {@code null} when idle.
     * Always equal to {@code orderQueue.peekFirst()} during active production.
     */
    protected Order currentWork;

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

    /**
     * Returns the total number of orders in this building's queue,
     * including any order that is actively being worked on.
     *
     * <p>Used by the "fewest-queue-items" source-selection policy.
     *
     * @return total queue length (active + waiting)
     */
    public int getQueueSize() {
        return orderQueue.size();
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
     * Processes an incoming production request for {@code itemName}.
     *
     * <p>Steps performed:
     * <ol>
     *   <li>Prints {@code [ingredient assignment]} (verbosity &ge; 1, only when
     *       {@code requester} is not {@code null}).</li>
     *   <li>Creates an {@link Order} and appends it to the queue.</li>
     *   <li>Recursively requests each sub-ingredient from the best source
     *       (depth-first, in recipe declaration order).
     *       {@link Mine} subclasses skip this step.</li>
     * </ol>
     *
     * @param itemName  the item to produce
     * @param requester the building that needs the item, or {@code null} for
     *                  a top-level user request
     * @param counter   one-element mutable counter; {@code counter[0]} is the
     *                  next order number to assign
     * @param cycleNum  current simulation cycle (for log output)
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
     * Advances the active production order by one time step.
     *
     * <p>If the active order completes, it is removed from the queue and
     * returned so the simulation can handle delivery and user notification.
     *
     * @return the completed {@link Order}, or {@code null} if idle or
     *         still in progress
     */
    public Order tickWork() {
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
     * Attempts to begin working on the next eligible order (FIFO policy).
     *
     * <p>Work starts only when the building is idle <em>and</em> the oldest
     * order in the queue has all its ingredients in storage.
     * When work begins, the required ingredients are consumed from storage.
     *
     * @param cycleNum  current simulation cycle
     * @param verbosity current verbosity level
     * @param out       output stream for log messages
     */
    public void tryStartWork(int cycleNum, int verbosity, PrintStream out) {
        if (currentWork != null || orderQueue.isEmpty()) {
            return;
        }
        Order front = orderQueue.peekFirst();
        if (front != null && front.isReady(storage)) {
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
     * Returns descriptions of pending orders (excluding the active order) that
     * are currently ready given the building's storage.
     *
     * <p>Format: {@code "   <queueIndex>: <itemName> is ready"}.
     * Used for verbosity 1 output after an ingredient is delivered.
     *
     * @return list of ready-order description strings (may be empty)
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
     * Selects the best source building for {@code ingredient} using the default
     * "fewest-queue-items" policy.
     *
     * <p>Ties are broken by position in the sources list (earliest wins).
     *
     * @param ingredient the ingredient to source
     * @return the selected source building, or {@code null} if none can produce it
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
