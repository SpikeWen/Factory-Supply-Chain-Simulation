package edu.duke.ece651.factorysim.model;

import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.Collections;

/**
 * A mine produces a single raw resource with no ingredients and never runs out.
 * It has no source buildings; incoming requests are simply enqueued with no sub-requests.
 */
public class Mine extends Building {

    /** The recipe this mine produces (always a raw-resource recipe). */
    private final Recipe recipe;

    /**
     * Constructs a Mine building.
     *
     * @param name   the unique name of this mine; must not contain {@code '}
     * @param recipe the recipe this mine produces; must be a raw-resource recipe
     *               (i.e., {@link Recipe#isRawResource()} must return {@code true})
     */
    public Mine(String name, Recipe recipe) {
        super(name, Collections.emptyList());
        this.recipe = recipe;
    }

    /**
     * Returns the recipe associated with this mine.
     *
     * @return the mine's production recipe
     */
    public Recipe getRecipe() {
        return recipe;
    }

    @Override
    protected boolean canAcceptAnyRequest() {
        return !isUnderConstruction() && !isPendingRemoval();
    }

    /**
     * {@inheritDoc}
     *
     * <p>A mine can only produce the single resource specified by its recipe.
     */
    @Override
    public boolean canProduce(String itemName) {
        return !isUnderConstruction() && recipe.getOutput().equals(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns this mine's recipe if it matches {@code itemName}; otherwise {@code null}.
     */
    @Override
    public Recipe getRecipeFor(String itemName) {
        return canProduce(itemName) ? recipe : null;
    }

    /**
     * {@inheritDoc}
     * Logs the assignment at verbosity >= 1, enqueues the order, and makes no sub-requests.
     *
     * @throws IllegalArgumentException if {@code itemName} does not match this mine's recipe
     */
    @Override
    public void processRequest(String itemName, Building requester,
                               int[] counter, int cycleNum,
                               int verbosity, PrintStream out) {
        if (!canProduce(itemName)) {
            throw new IllegalArgumentException(
                    "Mine '" + name + "' cannot produce '" + itemName + "'");
        }
        if (!canAcceptRequest(itemName)) {
            return;
        }

        if (verbosity >= 1 && requester != null) {
            out.println("[ingredient assignment]: " + itemName
                    + " assigned to " + name
                    + " to deliver to " + requester.getName());
        }

        Order order = new Order(counter[0]++, itemName, requester,
                recipe.getIngredients(), recipe.getLatency());
        orderQueue.add(order);
        // No sub-ingredient requests (mine recipe has no ingredients)
    }
}
