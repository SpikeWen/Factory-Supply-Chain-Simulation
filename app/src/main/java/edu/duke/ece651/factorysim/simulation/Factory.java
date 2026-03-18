package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

/**
 * Represents a factory building in the factory simulation.
 *
 * <p>A factory produces items according to recipes defined by its {@link FactoryType}.
 * It operates on a demand-pull model: ingredients are requested only when a
 * production order arrives.
 *
 * <p>When {@link #processRequest} is called, the factory:
 * <ol>
 *   <li>Enqueues an {@link Order} for the requested item.</li>
 *   <li>Walks through the recipe's ingredients depth-first, selecting the best
 *       source building for each unit of each ingredient (fewest-queue-items
 *       policy, file-order tie-breaking) and recursively calling
 *       {@link Building#processRequest} on that source.</li>
 * </ol>
 */
public class Factory extends Building {

    /** The type of this factory, which names the recipes it can produce. */
    private final FactoryType type;

    /**
     * Registry mapping recipe output name → {@link Recipe} object.
     * Populated by the simulation loader from the JSON input file.
     * This factory only uses entries whose names appear in {@link #type}.
     */
    private final Map<String, Recipe> recipeRegistry;

    /**
     * Constructs a Factory building.
     *
     * @param name           the unique name of this factory; must not contain {@code '}
     * @param type           the factory type specifying which recipe names are available
     * @param sources        the ordered list of source buildings (file-declaration order
     *                       for tie-breaking)
     * @param recipeRegistry the global recipe registry keyed by output name
     */
    public Factory(String name, FactoryType type, List<Building> sources,
                   Map<String, Recipe> recipeRegistry) {
        super(name, sources);
        this.type = type;
        this.recipeRegistry = recipeRegistry;
    }

    /**
     * Returns the {@link FactoryType} associated with this factory.
     *
     * @return the factory type
     */
    public FactoryType getType() {
        return type;
    }

    /**
     * {@inheritDoc}
     *
     * <p>A factory can produce an item if its {@link FactoryType}'s recipe name list
     * contains {@code itemName}.
     */
    @Override
    public boolean canProduce(String itemName) {
        return type.getRecipeNames().contains(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Looks up {@code itemName} in the recipe registry, returning the {@link Recipe}
     * only if it is also listed in this factory's type.  Returns {@code null} otherwise.
     */
    @Override
    public Recipe getRecipeFor(String itemName) {
        if (!canProduce(itemName)) {
            return null;
        }
        return recipeRegistry.get(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Processes an incoming request by:
     * <ol>
     *   <li>Printing {@code [ingredient assignment]} at verbosity &ge; 1 (skipped when
     *       {@code requester} is {@code null}, i.e., a top-level user request).</li>
     *   <li>Enqueueing a new {@link Order}.</li>
     *   <li>Iterating over recipe ingredients in declaration order.  For each unit
     *       of each ingredient, selects the fewest-queue-items source and calls
     *       {@link Building#processRequest} on it recursively (depth-first).</li>
     * </ol>
     *
     * @throws IllegalArgumentException if this factory cannot produce {@code itemName}
     */
    @Override
    public void processRequest(String itemName, Building requester,
                               int[] counter, int cycleNum,
                               int verbosity, PrintStream out) {
        Recipe recipe = getRecipeFor(itemName);
        if (recipe == null) {
            throw new IllegalArgumentException(
                    "Factory '" + name + "' cannot produce '" + itemName + "'");
        }

        if (verbosity >= 1 && requester != null) {
            out.println("[ingredient assignment]: " + itemName
                    + " assigned to " + name
                    + " to deliver to " + requester.getName());
        }

        Order order = new Order(counter[0]++, itemName, requester,
                recipe.getIngredients(), recipe.getLatency());
        orderQueue.add(order);

        // Depth-first: request each unit of each ingredient from the best source
        for (Map.Entry<String, Integer> entry : recipe.getIngredients().entrySet()) {
            String ingredient = entry.getKey();
            int quantity = entry.getValue();
            for (int i = 0; i < quantity; i++) {
                Building source = selectSource(ingredient);
                // source is guaranteed non-null by input validation
                source.processRequest(ingredient, this, counter, cycleNum, verbosity, out);
            }
        }
    }
}
