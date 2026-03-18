package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.Collections;

/**
 * Represents a mine building in the factory simulation.
 *
 * <p>Mines produce raw resources with no required ingredients and never run out.
 * Each mine is associated with a single {@link Recipe} whose ingredients list
 * is empty ({@link Recipe#isRawResource()} returns {@code true}).
 *
 * <p>Mines have no source buildings.  When a production request arrives, the
 * mine simply enqueues the order – there are no sub-ingredient requests.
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

    /**
     * {@inheritDoc}
     *
     * <p>A mine can only produce the single resource specified by its recipe.
     */
    @Override
    public boolean canProduce(String itemName) {
        return recipe.getOutput().equals(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns this mine's recipe if it matches {@code itemName}; otherwise {@code null}.
     */
    @Override
    public Recipe getRecipeFor(String itemName) {
        return recipe.getOutput().equals(itemName) ? recipe : null;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Mine recipes have no ingredients, so this method only:
     * <ol>
     *   <li>Prints the {@code [ingredient assignment]} log line at verbosity &ge; 1
     *       when {@code requester} is not {@code null}.</li>
     *   <li>Creates an {@link Order} and appends it to the queue.</li>
     * </ol>
     * No recursive sub-requests are made.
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
