package edu.duke.ece651.factorysim.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Represents a directed road tile in the simulation world.
 * Roads are 1x1 tiles with directed exits to adjacent cells.
 * Building-to-road connections are bidirectional; road-to-road connections
 * are directed (items may only flow in directions exits are added).
 */
public class Road {

    private final int x;
    private final int y;

    /** Exit destinations stored as "x,y" keys. */
    private final Set<String> exits;

    public Road(int x, int y) {
        this.x = x;
        this.y = y;
        this.exits = new HashSet<>();
    }

    public int getX() { return x; }
    public int getY() { return y; }

    /**
     * Adds a directed exit from this road tile toward (toX, toY).
     */
    public void addExit(int toX, int toY) {
        exits.add(toX + "," + toY);
    }

    /**
     * Returns true if this road tile has a directed exit to (toX, toY).
     */
    public boolean hasExitTo(int toX, int toY) {
        return exits.contains(toX + "," + toY);
    }

    public Set<String> getExits() {
        return Collections.unmodifiableSet(exits);
    }
}
