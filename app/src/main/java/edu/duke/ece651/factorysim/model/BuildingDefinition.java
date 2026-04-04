package edu.duke.ece651.factorysim.model;

import java.util.List;
import java.util.Objects;

/**
 * Input-side building definition.
 */
public final class BuildingDefinition {
    private final String name;
    private final String typeName;
    private final String mineOutput;
    private final String stores;
    private final Integer capacity;
    private final Double priority;
    private final Integer x;
    private final Integer y;
    private final List<String> sources;

    /**
     * Creates a phase-1 style building definition.
     *
     * @param name is the building name
     * @param typeName is the factory type name, if this is a factory
     * @param mineOutput is the mined item name, if this is a mine
     * @param sources are the upstream building names
     */
    public BuildingDefinition(String name, String typeName, String mineOutput, List<String> sources) {
        this(name, typeName, mineOutput, null, null, null, null, null, sources);
    }

    /**
     * Creates a building definition.
     *
     * @param name is the building name
     * @param typeName is the factory type name, if this is a factory
     * @param mineOutput is the mined item name, if this is a mine
     * @param stores is the stored item name, if this is a storage building
     * @param capacity is the storage capacity, if this is a storage building
     * @param priority is the storage priority, if this is a storage building
     * @param x is the x coordinate, if provided
     * @param y is the y coordinate, if provided
     * @param sources are the upstream building names
     */
    public BuildingDefinition(String name, String typeName, String mineOutput,
                              String stores, Integer capacity, Double priority,
                              Integer x, Integer y, List<String> sources) {
        this.name = name;
        this.typeName = typeName;
        this.mineOutput = mineOutput;
        this.stores = stores;
        this.capacity = capacity;
        this.priority = priority;
        this.x = x;
        this.y = y;
        this.sources = sources;
    }

    /**
     * Gets the building name.
     *
     * @return the building name
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the factory type name.
     *
     * @return the type name
     */
    public String getTypeName() {
        return typeName;
    }

    /**
     * Gets the mined item name.
     *
     * @return the mined item name
     */
    public String getMineOutput() {
        return mineOutput;
    }

    /**
     * Gets the stored item name.
     *
     * @return the stored item name
     */
    public String getStores() {
        return stores;
    }

    /**
     * Gets the storage capacity.
     *
     * @return the storage capacity
     */
    public Integer getCapacity() {
        return capacity;
    }

    /**
     * Gets the storage priority.
     *
     * @return the storage priority
     */
    public Double getPriority() {
        return priority;
    }

    /**
     * Gets the x coordinate.
     *
     * @return the x coordinate
     */
    public Integer getX() {
        return x;
    }

    /**
     * Gets the y coordinate.
     *
     * @return the y coordinate
     */
    public Integer getY() {
        return y;
    }

    /**
     * Gets the upstream source building names.
     *
     * @return the source building name list
     */
    public List<String> getSources() {
        return sources;
    }

    /**
     * Checks whether this definition is for a factory.
     *
     * @return true if the building has a factory type
     */
    public boolean isFactory() {
        return typeName != null;
    }

    /**
     * Checks whether this definition is for a mine.
     *
     * @return true if the building has a mine output
     */
    public boolean isMine() {
        return mineOutput != null;
    }

    /**
     * Checks whether this definition is for a storage building.
     *
     * @return true if the building stores an item
     */
    public boolean isStorage() {
        return stores != null;
    }

    /**
     * Checks whether this definition has explicit coordinates.
     *
     * @return true if both x and y are present
     */
    public boolean hasLocation() {
        return x != null && y != null;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        BuildingDefinition other = (BuildingDefinition) obj;
        return Objects.equals(name, other.name)
                && Objects.equals(typeName, other.typeName)
                && Objects.equals(mineOutput, other.mineOutput)
                && Objects.equals(stores, other.stores)
                && Objects.equals(capacity, other.capacity)
                && Objects.equals(priority, other.priority)
                && Objects.equals(x, other.x)
                && Objects.equals(y, other.y)
                && Objects.equals(sources, other.sources);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, typeName, mineOutput, stores, capacity, priority, x, y, sources);
    }

    @Override
    public String toString() {
        return "BuildingDefinition{"
                + "name='" + name + '\''
                + ", typeName='" + typeName + '\''
                + ", mineOutput='" + mineOutput + '\''
                + ", stores='" + stores + '\''
                + ", capacity=" + capacity
                + ", priority=" + priority
                + ", x=" + x
                + ", y=" + y
                + ", sources=" + sources
                + '}';
    }
}
