package edu.duke.ece651.factorysim.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single production order in the factory simulation.
 *
 * <p>An order tracks what item is to be produced, who requested it (a
 * building or the user), and the current production state. Orders are
 * created during the depth-first ingredient-assignment traversal triggered
 * by a {@code request} command.
 *
 * <p>Order numbers are assigned globally (starting at 0) in the order the
 * orders are created during the DFS traversal, including sub-ingredient orders.
 */
public class Order {

    private final int orderNum;
    private final String itemName;
    private final Building requester; // null → user-requested
    private final Map<String, Integer> ingredients;
    private final int totalLatency;
    private int remainingLatency;
    private boolean working;

    /**
     * Constructs a new Order.
     *
     * @param orderNum    the globally unique order number assigned at creation time
     * @param itemName    the name of the item to produce
     * @param requester   the building that needs this item delivered, or {@code null}
     *                    if this is a top-level user request
     * @param ingredients a copy of the recipe's ingredient requirements
     * @param latency     the number of time steps required once production begins
     */
    public Order(int orderNum, String itemName, Building requester,
                 Map<String, Integer> ingredients, int latency) {
        this.orderNum = orderNum;
        this.itemName = itemName;
        this.requester = requester;
        this.ingredients = Collections.unmodifiableMap(new LinkedHashMap<>(ingredients));
        this.totalLatency = latency;
        this.remainingLatency = latency;
        this.working = false;
    }

    /**
     * Returns the globally unique order number.
     *
     * @return the order number (0-based)
     */
    public int getOrderNum() {
        return orderNum;
    }

    /**
     * Returns the name of the item this order will produce.
     *
     * @return the item name
     */
    public String getItemName() {
        return itemName;
    }

    /**
     * Returns the building that requested this order, or {@code null} if this
     * order was placed directly by the user.
     *
     * @return the requesting building, or {@code null} for user requests
     */
    public Building getRequester() {
        return requester;
    }

    /**
     * Returns {@code true} if this order was placed directly by the user.
     *
     * @return true for user-originated orders
     */
    public boolean isUserRequested() {
        return requester == null;
    }

    /**
     * Returns the ingredient requirements for this order as an unmodifiable,
     * insertion-ordered map.
     *
     * @return ingredient name → quantity required
     */
    public Map<String, Integer> getIngredients() {
        return ingredients;
    }

    /**
     * Returns the total latency (time steps) of this order's recipe.
     *
     * @return total production latency
     */
    public int getLatency() {
        return totalLatency;
    }

    /**
     * Returns the remaining latency before this order finishes once started.
     *
     * @return remaining time steps
     */
    public int getRemainingLatency() {
        return remainingLatency;
    }

    /**
     * Returns {@code true} if this order is currently being worked on.
     *
     * @return true if production has begun
     */
    public boolean isWorking() {
        return working;
    }

    /**
     * Marks this order as started, beginning the production countdown.
     * Should only be called once per order.
     */
    public void startWorking() {
        this.working = true;
    }

    /**
     * Advances production by one time step.
     *
     * @return {@code true} if the order has now completed (remaining latency
     *         reached 0); {@code false} if not yet started or still in progress
     */
    public boolean tick() {
        if (!working) {
            return false;
        }
        remainingLatency--;
        return remainingLatency <= 0;
    }

    /**
     * Checks whether all ingredients required by this order are present in the
     * given storage map.
     *
     * <p>An order with no ingredients (e.g. a mine recipe) is always ready.
     *
     * @param storage the current storage of the building holding this order
     * @return {@code true} if every required ingredient is available in sufficient quantity
     */
    public boolean isReady(Map<String, Integer> storage) {
        for (Map.Entry<String, Integer> entry : ingredients.entrySet()) {
            int available = storage.getOrDefault(entry.getKey(), 0);
            if (available < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns a map of ingredients still missing from the given storage.
     * The map preserves ingredient order from the recipe.
     *
     * @param storage the current storage of the building holding this order
     * @return ingredient name → quantity still needed (empty if all present)
     */
    public Map<String, Integer> getMissingIngredients(Map<String, Integer> storage) {
        Map<String, Integer> missing = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : ingredients.entrySet()) {
            int available = storage.getOrDefault(entry.getKey(), 0);
            int need = entry.getValue();
            if (available < need) {
                missing.put(entry.getKey(), need - available);
            }
        }
        return missing;
    }
}
