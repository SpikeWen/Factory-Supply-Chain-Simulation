package edu.duke.ece651.factorysim.model;

import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

/**
 * A factory produces items defined by its {@link FactoryType} using a demand-pull model.
 * On each request it enqueues an order, then depth-first requests each ingredient unit
 * from the best source (fewest-queue-items, file-order tie-breaking).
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

    @Override
    protected boolean canAcceptAnyRequest() {
        for (String recipeName : type.getRecipeNames()) {
            if (canAcceptRequest(recipeName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@inheritDoc}
     *
     * <p>A factory can produce an item if its {@link FactoryType}'s recipe name list
     * contains {@code itemName}.
     */
    @Override
    public boolean canProduce(String itemName) {
        return !isUnderConstruction() && type.getRecipeNames().contains(itemName);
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
     * Logs the assignment at verbosity >= 1, enqueues the order, then depth-first
     * requests each ingredient unit from the chosen source.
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

        if (verbosity >= 2) {
            out.println("[source selection]: " + name + " ("
                    + getSourcePolicy().getDisplayName() + ") has request for "
                    + itemName + " on " + cycleNum);
        }

        // Depth-first: request each unit of each ingredient from the best source
        int ingredientIdx = 0;
        for (Map.Entry<String, Integer> entry : recipe.getIngredients().entrySet()) {
            String ingredient = entry.getKey();
            int quantity = entry.getValue();
            for (int i = 0; i < quantity; i++) {
                SourceSelectionDecision decision = selectSourceWithScores(ingredient);
                if (verbosity >= 2) {
                    out.println("[" + name + ":" + itemName + ":" + ingredientIdx
                            + "] For ingredient " + ingredient);
                    for (SourceScore score : decision.getScores()) {
                        out.println(score.getSource().getName() + ":" + score.getScore());
                    }
                }
                Building source = decision.getSelectedSource();
                if (verbosity >= 2 && source != null) {
                    out.println("Selecting " + source.getName());
                }
                if (source == null) {
                    return;
                }
                source.processRequest(ingredient, this, counter, cycleNum, verbosity, out);
                ingredientIdx++;
            }
        }
    }
}
