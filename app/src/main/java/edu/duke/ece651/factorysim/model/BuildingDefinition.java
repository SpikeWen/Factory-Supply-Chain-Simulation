package edu.duke.ece651.factorysim.model;

import java.util.List;

/**
 * Input-side building definition.
 */
public final class BuildingDefinition {
    private final String name;
    private final String typeName;
    private final String mineOutput;
    private final List<String> sources;

    /**
     * Creates a building definition.
     *
     * @param name is the building name
     * @param typeName is the factory type name, if this is a factory
     * @param mineOutput is the mined item name, if this is a mine
     * @param sources are the upstream building names
     */
    public BuildingDefinition(String name, String typeName, String mineOutput, List<String> sources) {
        this.name = name;
        this.typeName = typeName;
        this.mineOutput = mineOutput;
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
}
