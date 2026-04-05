package edu.duke.ece651.factorysim.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoadTest {

    @Test
    void testGetXGetY() {
        Road r = new Road(3, 5);
        assertEquals(3, r.getX());
        assertEquals(5, r.getY());
    }

    @Test
    void testAddExitAndHasExitTrue() {
        Road r = new Road(0, 0);
        r.addExit(1, 0);
        assertTrue(r.hasExitTo(1, 0));
    }

    @Test
    void testHasExitFalse() {
        Road r = new Road(0, 0);
        assertFalse(r.hasExitTo(1, 0));
    }

    @Test
    void testGetExitsContainsAdded() {
        Road r = new Road(0, 0);
        r.addExit(0, 1);
        r.addExit(1, 0);
        assertEquals(2, r.getExits().size());
        assertTrue(r.getExits().contains("0,1"));
        assertTrue(r.getExits().contains("1,0"));
    }

    @Test
    void testGetExitsIsUnmodifiable() {
        Road r = new Road(0, 0);
        assertThrows(UnsupportedOperationException.class,
                () -> r.getExits().add("9,9"));
    }
}
