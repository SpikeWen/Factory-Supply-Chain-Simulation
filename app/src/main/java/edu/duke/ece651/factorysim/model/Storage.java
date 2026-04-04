package edu.duke.ece651.factorysim.model;

import java.io.PrintStream;
import java.util.Collections;
import java.util.List;

/**
 * A storage building supplies one configured item and can also act as a source.
 *
 * <p>This phase-2 runtime hook stores the item name, capacity, and priority so
 * the loader and GUI can work with storage buildings. For now it behaves like a
 * simple one-cycle supplier of its configured item.
 */
public class Storage extends Building {
    private final String storedItem;
    private final int capacity;
    private final double priority;

    /**
     * Creates a storage building.
     *
     * @param name is the unique building name
     * @param storedItem is the item stored by this storage building
     * @param capacity is the storage capacity
     * @param priority is the storage priority
     * @param sources is the ordered source list
     */
    public Storage(String name, String storedItem, int capacity,
                   double priority, List<Building> sources) {
        super(name, sources);
        this.storedItem = storedItem;
        this.capacity = capacity;
        this.priority = priority;
    }

    /**
     * Gets the stored item name.
     *
     * @return the stored item name
     */
    public String getStoredItem() {
        return storedItem;
    }

    /**
     * Gets the storage capacity.
     *
     * @return the storage capacity
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Gets the storage priority.
     *
     * @return the storage priority
     */
    public double getPriority() {
        return priority;
    }

    /**
     * {@inheritDoc}
     *
     * <p>A storage building can only supply its configured stored item.
     */
    @Override
    public boolean canProduce(String itemName) {
        return storedItem.equals(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Storage does not own a production recipe, so this always returns {@code null}.
     */
    @Override
    public Recipe getRecipeFor(String itemName) {
        return null;
    }

    /**
     * {@inheritDoc}
     *
     * <p>For the current phase-2 runtime hook, storage behaves like a simple
     * one-cycle supplier of its configured item.
     */
    @Override
    public void processRequest(String itemName, Building requester,
                               int[] counter, int cycleNum,
                               int verbosity, PrintStream out) {
        if (!canProduce(itemName)) {
            throw new IllegalArgumentException(
                    "Storage '" + name + "' cannot provide '" + itemName + "'");
        }

        if (verbosity >= 1 && requester != null) {
            out.println("[ingredient assignment]: " + itemName
                    + " assigned to " + name
                    + " to deliver to " + requester.getName());
        }

        Order order = new Order(counter[0]++, itemName, requester,
                Collections.emptyMap(), 1);
        orderQueue.add(order);
    }
}
