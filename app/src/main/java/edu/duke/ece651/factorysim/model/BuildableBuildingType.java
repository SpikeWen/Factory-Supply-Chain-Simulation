package edu.duke.ece651.factorysim.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Phase-3 definition of a building type users can construct at runtime.
 */
public final class BuildableBuildingType {
    public static final String FACTORY = "factory";
    public static final String MINE = "mine";
    public static final String STORAGE = "storage";

    private final String name;
    private final String kind;
    private final List<String> recipeNames;
    private final String mineOutput;
    private final String stores;
    private final Integer capacity;
    private final Double priority;
    private final List<CostItem> cost;

    public BuildableBuildingType(String name, String kind, List<String> recipeNames,
                                 String mineOutput, String stores,
                                 Integer capacity, Double priority,
                                 List<CostItem> cost) {
        this.name = name;
        this.kind = kind;
        this.recipeNames = new ArrayList<>(recipeNames);
        this.mineOutput = mineOutput;
        this.stores = stores;
        this.capacity = capacity;
        this.priority = priority;
        this.cost = new ArrayList<>(cost);
    }

    public String getName() {
        return name;
    }

    public String getKind() {
        return kind;
    }

    public List<String> getRecipeNames() {
        return new ArrayList<>(recipeNames);
    }

    public String getMineOutput() {
        return mineOutput;
    }

    public String getStores() {
        return stores;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public Double getPriority() {
        return priority;
    }

    public List<CostItem> getCost() {
        return new ArrayList<>(cost);
    }

    public boolean isFactory() {
        return FACTORY.equals(kind);
    }

    public boolean isMine() {
        return MINE.equals(kind);
    }

    public boolean isStorage() {
        return STORAGE.equals(kind);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        BuildableBuildingType other = (BuildableBuildingType) obj;
        return Objects.equals(name, other.name)
                && Objects.equals(kind, other.kind)
                && Objects.equals(recipeNames, other.recipeNames)
                && Objects.equals(mineOutput, other.mineOutput)
                && Objects.equals(stores, other.stores)
                && Objects.equals(capacity, other.capacity)
                && Objects.equals(priority, other.priority)
                && Objects.equals(cost, other.cost);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, kind, recipeNames, mineOutput, stores, capacity, priority, cost);
    }

    @Override
    public String toString() {
        return "BuildableBuildingType{"
                + "name='" + name + '\''
                + ", kind='" + kind + '\''
                + ", recipeNames=" + recipeNames
                + ", mineOutput='" + mineOutput + '\''
                + ", stores='" + stores + '\''
                + ", capacity=" + capacity
                + ", priority=" + priority
                + ", cost=" + cost
                + '}';
    }
}
