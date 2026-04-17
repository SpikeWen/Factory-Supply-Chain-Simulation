package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CostItemTest {
    @Test
    void testGettersEqualsHashCodeAndToString() {
        CostItem cost = new CostItem("wood", 2);
        CostItem same = new CostItem("wood", 2);
        CostItem differentItem = new CostItem("iron", 2);
        CostItem differentCount = new CostItem("wood", 3);

        assertEquals("wood", cost.getItem());
        assertEquals(2, cost.getCount());
        assertEquals(cost, cost);
        assertEquals(cost, same);
        assertEquals(cost.hashCode(), same.hashCode());
        assertNotEquals(cost, differentItem);
        assertNotEquals(cost, differentCount);
        assertNotEquals(cost, null);
        assertNotEquals(cost, "wood");
        assertTrue(cost.toString().contains("wood"));
        assertTrue(cost.toString().contains("2"));
    }
}
