package edu.duke.ece651.factorysim.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** A directed road tile at grid position (x, y) with exits to adjacent cells. */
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

    /** Adds a directed exit toward (toX, toY). */
    public void addExit(int toX, int toY) {
        exits.add(toX + "," + toY);
    }

    /** Returns true if this tile has an exit to (toX, toY). */
    public boolean hasExitTo(int toX, int toY) {
        return exits.contains(toX + "," + toY);
    }

    public Set<String> getExits() {
        return Collections.unmodifiableSet(exits);
    }
}
