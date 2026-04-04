package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Storage}.
 */
class StorageTest {
    private Storage storage;
    private Mine boltMine;
    private ByteArrayOutputStream outBuf;
    private PrintStream out;

    @BeforeEach
    void setUp() {
        boltMine = new Mine("Bolt Mine", new Recipe("bolt", new HashMap<>(), 1));
        storage = new Storage("Bolt Storage", "bolt", 100, 1.5, List.of(boltMine));
        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);
    }

    @Test
    void testGetters() {
        assertEquals("bolt", storage.getStoredItem());
        assertEquals(100, storage.getCapacity());
        assertEquals(1.5, storage.getPriority());
        assertEquals(List.of(boltMine), storage.getSources());
    }

    @Test
    void testCanProduceMatchingItem() {
        assertTrue(storage.canProduce("bolt"));
    }

    @Test
    void testCanProduceNonMatchingItem() {
        assertFalse(storage.canProduce("gear"));
    }

    @Test
    void testGetRecipeForReturnsNull() {
        assertNull(storage.getRecipeFor("bolt"));
    }

    @Test
    void testProcessRequestAddsOrder() {
        int[] counter = {0};
        storage.processRequest("bolt", null, counter, 0, 0, out);

        assertEquals(1, counter[0]);
        assertEquals(1, storage.getQueueSize());
        assertEquals("bolt", storage.getOrderQueue().get(0).getItemName());
    }

    @Test
    void testProcessRequestPrintsAssignmentForRequester() {
        int[] counter = {0};
        storage.processRequest("bolt", boltMine, counter, 0, 1, out);

        assertTrue(outBuf.toString().contains("[ingredient assignment]: bolt assigned to Bolt Storage"));
        assertTrue(outBuf.toString().contains("to deliver to Bolt Mine"));
    }

    @Test
    void testProcessRequestWrongItemThrows() {
        int[] counter = {0};
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> storage.processRequest("gear", null, counter, 0, 0, out));
        assertEquals("Storage 'Bolt Storage' cannot provide 'gear'", exception.getMessage());
    }
}
