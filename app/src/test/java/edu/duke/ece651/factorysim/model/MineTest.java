package edu.duke.ece651.factorysim.model;

import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Order;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Mine} (and indirectly {@link Building}).
 */
class MineTest {

    private Recipe ironRecipe;
    private Mine ironMine;
    private PrintStream out;
    private ByteArrayOutputStream outBuf;

    @BeforeEach
    void setUp() {
        ironRecipe = new Recipe("iron", new HashMap<>(), 1);
        ironMine = new Mine("iron mine", ironRecipe);
        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);
    }

    // canProduce / getRecipeFor / getRecipe
    @Test
    void testCanProduceMatchingItem() {
        assertTrue(ironMine.canProduce("iron"));
    }

    @Test
    void testCanProduceNonMatchingItem() {
        assertFalse(ironMine.canProduce("gold"));
    }

    @Test
    void testGetRecipeForMatchingItem() {
        assertSame(ironRecipe, ironMine.getRecipeFor("iron"));
    }

    @Test
    void testGetRecipeForNonMatchingItem() {
        assertNull(ironMine.getRecipeFor("gold"));
    }

    @Test
    void testGetRecipe() {
        assertSame(ironRecipe, ironMine.getRecipe());
    }

    // processRequest ,null means from user
    @Test
    void testProcessRequestUserNoOutput() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 1, out);

        String output = outBuf.toString();
        assertTrue(output.isEmpty(),
                "Top-level user request should not produce [ingredient assignment] output");
        assertEquals(1, counter[0], "Counter should have advanced by 1");
    }

    @Test
    void testProcessRequestAddsOrderToQueue() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out);

        assertEquals(1, ironMine.getQueueSize());
    }
    // processRequest – ingredient request ,requester != null

    @Test
    void testProcessRequestIngredientPrintsAssignment() {
        Mine coalMine = new Mine("coal mine", new Recipe("coal", new HashMap<>(), 2));
        Mine requesterMine = new Mine("dummy", ironRecipe); // stand-in requester

        int[] counter = { 5 };
        ironMine.processRequest("iron", requesterMine, counter, 0, 1, out);

        String output = outBuf.toString().trim();
        assertTrue(output.contains("[ingredient assignment]:"),
                "Should print assignment line at verbosity 1");
        assertTrue(output.contains("iron"), "Output should mention item name");
        assertTrue(output.contains("iron mine"), "Output should mention producer");
        assertTrue(output.contains("dummy"), "Output should mention requester");
        assertEquals(6, counter[0]);
    }

    @Test
    void testProcessRequestIngredientVerbosity0NoOutput() {
        Mine requester = new Mine("dummy", ironRecipe);
        int[] counter = { 0 };
        ironMine.processRequest("iron", requester, counter, 0, 0, out);

        assertTrue(outBuf.toString().isEmpty(),
                "Verbosity 0 should produce no assignment output");
    }

    @Test
    void testProcessRequestWrongItemThrows() {
        int[] counter = { 0 };
        assertThrows(IllegalArgumentException.class,
                () -> ironMine.processRequest("gold", null, counter, 0, 0, out));
    }

    // tickWork / tryStartWork – single order
    @Test
    void testSingleOrderLifecycle() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out);

        assertEquals(1, ironMine.getQueueSize());
        assertNull(ironMine.tickWork(), "Should be null before startWork");

        ironMine.tryStartWork(0, 0, out);
        assertNotNull(ironMine.currentWork, "Should have started work");

        Order completed = ironMine.tickWork(); // latency = 1, completes now
        assertNotNull(completed);
        assertEquals("iron", completed.getItemName());
        assertEquals(0, ironMine.getQueueSize());
    }

    @Test
    void testMultipleOrdersQueued() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out);
        ironMine.processRequest("iron", null, counter, 0, 0, out);

        assertEquals(2, ironMine.getQueueSize());

        ironMine.tryStartWork(0, 0, out);
        // latency = 1, so one tick completes the first
        Order first = ironMine.tickWork();
        assertNotNull(first);
        assertEquals(0, first.getOrderNum());

        // second order still in queue, not started
        assertEquals(1, ironMine.getQueueSize());
        ironMine.tryStartWork(1, 0, out);
        Order second = ironMine.tickWork();
        assertNotNull(second);
        assertEquals(1, second.getOrderNum());
    }
    // receiveItem / storage

    @Test
    void testReceiveItem() {
        ironMine.receiveItem("iron", 3);
        assertEquals(3, ironMine.storage.getOrDefault("iron", 0));
        ironMine.receiveItem("iron", 2);
        assertEquals(5, ironMine.storage.getOrDefault("iron", 0));
    }

    // getReadyOrderReports
    @Test
    void testGetReadyOrderReportsEmpty() {
        assertTrue(ironMine.getReadyOrderReports().isEmpty());
    }

    @Test
    void testGetReadyOrderReportsMineOrderAlwaysReady() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out);

        List<String> reports = ironMine.getReadyOrderReports();
        assertEquals(1, reports.size());
        assertTrue(reports.get(0).contains("iron"));
        assertTrue(reports.get(0).contains("is ready"));
    }

    // getName / getSources / getQueueSize
    @Test
    void testGetName() {
        assertEquals("iron mine", ironMine.getName());
    }

    @Test
    void testGetSources() {
        assertEquals(Collections.emptyList(), ironMine.getSources());
    }

    @Test
    void testAddSource() {
        Mine sourceMine = new Mine("source mine", new Recipe("coal", new HashMap<>(), 1));
        ironMine.addSource(sourceMine);
        assertEquals(List.of(sourceMine), ironMine.getSources());
    }

    @Test
    void testGetQueueSizeEmpty() {
        assertEquals(0, ironMine.getQueueSize());
    }

    @Test
    void testTryStartWorkEmptyQueueDoesNothing() {
        // queue is empty → early return, no crash
        ironMine.tryStartWork(0, 0, out);
        assertNull(ironMine.currentWork);
    }

    @Test
    void testTryStartWorkAlreadyWorkingDoesNothing() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out);
        ironMine.tryStartWork(0, 0, out);
        assertNotNull(ironMine.currentWork);

        // call again while already working → early return, currentWork unchanged
        Order previous = ironMine.currentWork;
        ironMine.tryStartWork(1, 0, out);
        assertSame(previous, ironMine.currentWork);
    }

    /** Covers Mine line 39 true branch: canAcceptAnyRequest returns true when mine is operational. */
    @Test
    void testMineIsViableWhenOperational() {
        assertTrue(ironMine.isViable());
    }

    /** Covers Mine line 39 false branch: canAcceptAnyRequest returns false when pending removal. */
    @Test
    void testMineIsNotViableWhenPendingRemoval() {
        ironMine.markPendingRemoval();
        assertFalse(ironMine.isViable()); // canAcceptAnyRequest() → !false && !true → false
    }

    @Test
    void testGetReadyOrderReportsSkipsActiveOrder() {
        int[] counter = { 0 };
        ironMine.processRequest("iron", null, counter, 0, 0, out); // order 0
        ironMine.processRequest("iron", null, counter, 0, 0, out); // order 1
        ironMine.tryStartWork(0, 0, out); // start order 0 → currentWork = order 0

        List<String> reports = ironMine.getReadyOrderReports();
        // order 0 is currentWork → skipped; order 1 (mine, no ingredients) → ready
        assertEquals(1, reports.size());
        assertTrue(reports.get(0).contains("1:"), "Report index should be 1 (queue position)");
        assertTrue(reports.get(0).contains("is ready"));
    }
}
