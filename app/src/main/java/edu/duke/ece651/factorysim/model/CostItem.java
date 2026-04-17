package edu.duke.ece651.factorysim.model;

import java.util.Objects;

/**
 * One resource/count pair used for phase-3 construction costs.
 */
public final class CostItem {
    private final String item;
    private final int count;

    public CostItem(String item, int count) {
        this.item = item;
        this.count = count;
    }

    public String getItem() {
        return item;
    }

    public int getCount() {
        return count;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        CostItem other = (CostItem) obj;
        return count == other.count
                && Objects.equals(item, other.item);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, count);
    }

    @Override
    public String toString() {
        return "CostItem{"
                + "item='" + item + '\''
                + ", count=" + count
                + '}';
    }
}
