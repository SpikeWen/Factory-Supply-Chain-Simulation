package edu.duke.ece651.factorysim.model;

import java.util.List;
import java.util.Objects;

/**
 * Input-side factory type definition.
 */
public final class FactoryType {
    private final String name;
    private final List<String> recipeNames;

    /**
     * Creates a factory type.
     *
     * @param name is the type name
     * @param recipeNames are the recipe names this type can produce
     */
    public FactoryType(String name, List<String> recipeNames) {
        this.name = name;
        this.recipeNames = recipeNames;
    }

    /**
     * Gets the type name.
     *
     * @return the type name
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the recipe names this type can produce.
     *
     * @return the recipe name list
     */
    public List<String> getRecipeNames() {
        return recipeNames;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        FactoryType other = (FactoryType) obj;
        return Objects.equals(name, other.name)
                && Objects.equals(recipeNames, other.recipeNames);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, recipeNames);
    }

    @Override
    public String toString() {
        return "FactoryType{"
                + "name='" + name + '\''
                + ", recipeNames=" + recipeNames
                + '}';
    }
}
