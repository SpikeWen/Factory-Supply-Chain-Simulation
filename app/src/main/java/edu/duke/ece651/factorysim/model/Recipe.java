package edu.duke.ece651.factorysim.model;

import java.util.Map;
import java.util.Objects;

/**
 * Input-side recipe definition.
 */
public final class Recipe {
    private final String output;
    private final Map<String, Integer> ingredients;
    private final int latency;

    /**
     * Creates a recipe.
     *
     * @param output is the produced item name
     * @param ingredients are the required inputs
     * @param latency is the production time in cycles
     */
    public Recipe(String output, Map<String, Integer> ingredients, int latency) {
        this.output = output;
        this.ingredients = ingredients;
        this.latency = latency;
    }

    /**
     * Gets the produced item name.
     *
     * @return the output name
     */
    public String getOutput() {
        return output;
    }

    /**
     * Gets the required ingredients.
     *
     * @return the ingredient map
     */
    public Map<String, Integer> getIngredients() {
        return ingredients;
    }

    /**
     * Gets the production latency.
     *
     * @return the latency in cycles
     */
    public int getLatency() {
        return latency;
    }

    /**
     * Checks whether this recipe has no inputs.
     *
     * @return true if this is a raw-resource recipe
     */
    public boolean isRawResource() {
        return ingredients.isEmpty();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Recipe other = (Recipe) obj;
        return latency == other.latency
                && Objects.equals(output, other.output)
                && Objects.equals(ingredients, other.ingredients);
    }

    @Override
    public int hashCode() {
        return Objects.hash(output, ingredients, latency);
    }

    @Override
    public String toString() {
        return "Recipe{"
                + "output='" + output + '\''
                + ", ingredients=" + ingredients
                + ", latency=" + latency
                + '}';
    }
}