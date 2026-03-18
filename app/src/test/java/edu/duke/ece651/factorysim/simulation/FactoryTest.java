package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Factory}.
 *
 * <p>The tests use a simple door-making scenario:
 * <pre>
 *   iron mine  →  handle factory  →  door factory
 *   wood mine  ─────────────────────────────────────
 * </pre>
 * door requires: 1 wood, 1 handle (latency 12)
 * handle requires: 1 iron (latency 5)
 * wood / iron are raw resources (latency 1)
 */
class FactoryTest {

    // --- Recipes ---
    private Recipe woodRecipe;
    private Recipe ironRecipe;
    private Recipe handleRecipe;
    private Recipe doorRecipe;

    // --- Registry ---
    private Map<String, Recipe> registry;

    // --- Buildings ---
    private Mine woodMine;
    private Mine ironMine;
    private Factory handleFactory;
    private Factory doorFactory;

    private PrintStream out;
    private ByteArrayOutputStream outBuf;

    @BeforeEach
    void setUp() {
        woodRecipe  = new Recipe("wood",   new HashMap<>(),         1);
        ironRecipe  = new Recipe("iron",   new HashMap<>(),         1);

        Map<String, Integer> handleIngr = new HashMap<>();
        handleIngr.put("iron", 1);
        handleRecipe = new Recipe("handle", handleIngr, 5);

        Map<String, Integer> doorIngr = new HashMap<>();
        doorIngr.put("wood",   1);
        doorIngr.put("handle", 1);
        doorRecipe = new Recipe("door", doorIngr, 12);

        registry = new HashMap<>();
        registry.put("wood",   woodRecipe);
        registry.put("iron",   ironRecipe);
        registry.put("handle", handleRecipe);
        registry.put("door",   doorRecipe);

        woodMine = new Mine("W", woodRecipe);
        ironMine = new Mine("M", ironRecipe);

        FactoryType handleType = new FactoryType("HandleType", List.of("handle"));
        handleFactory = new Factory("Ha", handleType, List.of(ironMine), registry);

        FactoryType doorType = new FactoryType("DoorType", List.of("door"));
        doorFactory = new Factory("D", doorType, List.of(woodMine, handleFactory), registry);

        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);
    }

    // ------------------------------------------------------------------
    // canProduce / getRecipeFor / getType
    // ------------------------------------------------------------------

    @Test
    void testCanProduceKnownRecipe() {
        assertTrue(doorFactory.canProduce("door"));
    }

    @Test
    void testCanProduceUnknownRecipe() {
        assertFalse(doorFactory.canProduce("iron"));
    }

    @Test
    void testGetRecipeForKnown() {
        assertSame(doorRecipe, doorFactory.getRecipeFor("door"));
    }

    @Test
    void testGetRecipeForUnknown() {
        assertNull(doorFactory.getRecipeFor("iron"));
    }

    @Test
    void testGetType() {
        assertEquals("DoorType", doorFactory.getType().getName());
    }

    // ------------------------------------------------------------------
    // processRequest – structure and order numbering
    // ------------------------------------------------------------------

    @Test
    void testUserRequestCreatesCorrectNumberOfOrders() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);

        // door(0), wood(1), handle(2), iron(3)  → 4 orders total
        assertEquals(4, counter[0]);
    }

    @Test
    void testUserRequestNoIngredientAssignmentOutput() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 1, out);

        String output = outBuf.toString();
        // Top-level door order should NOT appear in [ingredient assignment] lines
        // All sub-orders SHOULD appear
        assertFalse(output.contains("door assigned to D"),
                "Top-level user request should not print an assignment for itself");
        assertTrue(output.contains("wood assigned to W to deliver to D"));
        assertTrue(output.contains("handle assigned to Ha to deliver to D"));
        assertTrue(output.contains("iron assigned to M to deliver to Ha"));
    }

    @Test
    void testDFSOrderingOfSubRequests() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);

        // D's queue has door (order 0)
        Order doorOrder = doorFactory.orderQueue.peekFirst();
        assertNotNull(doorOrder);
        assertEquals(0, doorOrder.getOrderNum());
        assertEquals("door", doorOrder.getItemName());

        // W's queue has wood (order 1)
        Order woodOrder = woodMine.orderQueue.peekFirst();
        assertNotNull(woodOrder);
        assertEquals(1, woodOrder.getOrderNum());
        assertEquals("wood", woodOrder.getItemName());

        // Ha's queue has handle (order 2)
        Order handleOrder = handleFactory.orderQueue.peekFirst();
        assertNotNull(handleOrder);
        assertEquals(2, handleOrder.getOrderNum());
        assertEquals("handle", handleOrder.getItemName());

        // M's queue has iron (order 3)
        Order ironOrder = ironMine.orderQueue.peekFirst();
        assertNotNull(ironOrder);
        assertEquals(3, ironOrder.getOrderNum());
        assertEquals("iron", ironOrder.getItemName());
    }

    @Test
    void testProcessRequestWrongItemThrows() {
        int[] counter = {0};
        assertThrows(IllegalArgumentException.class,
                () -> doorFactory.processRequest("gold", null, counter, 0, 0, out));
    }

    // ------------------------------------------------------------------
    // Source selection – fewest-queue-items policy
    // ------------------------------------------------------------------

    @Test
    void testSourceSelectionTieBreakByFileOrder() {
        // Two mines both with empty queues; woodMine is listed first → should win
        Mine woodMine2 = new Mine("W2", woodRecipe);
        FactoryType dt = new FactoryType("DT", List.of("door"));
        Map<String, Integer> doorIngr = new HashMap<>();
        doorIngr.put("wood", 1);
        doorIngr.put("handle", 1);
        Recipe dr2 = new Recipe("door", doorIngr, 12);
        Map<String, Recipe> reg2 = new HashMap<>(registry);
        reg2.put("door", dr2);
        Factory f = new Factory("D2", dt, List.of(woodMine, woodMine2, handleFactory), reg2);

        int[] counter = {0};
        f.processRequest("door", null, counter, 0, 0, out);

        // wood should go to woodMine (listed first, same queue size 0)
        assertEquals(1, woodMine.getQueueSize(),  "First-listed mine should receive the wood request");
        assertEquals(0, woodMine2.getQueueSize(), "Second-listed mine should not receive anything");
    }

    @Test
    void testSourceSelectionFewerQueueWins() {
        // Pre-load woodMine with one extra request so woodMine2 wins
        Mine woodMine2 = new Mine("W2", woodRecipe);
        FactoryType dt = new FactoryType("DT", List.of("door"));
        Map<String, Integer> doorIngr = new HashMap<>();
        doorIngr.put("wood", 1);
        doorIngr.put("handle", 1);
        Recipe dr2 = new Recipe("door", doorIngr, 12);
        Map<String, Recipe> reg2 = new HashMap<>(registry);
        reg2.put("door", dr2);
        Factory f = new Factory("D2", dt, List.of(woodMine, woodMine2, handleFactory), reg2);

        // Pre-load woodMine with a request so its queue is longer
        int[] c0 = {0};
        woodMine.processRequest("wood", null, c0, 0, 0, out);

        int[] counter = {c0[0]};
        f.processRequest("door", null, counter, 0, 0, out);

        // woodMine already had 1 → woodMine2 (0) should be chosen
        assertEquals(1, woodMine.getQueueSize(),  "woodMine should still have only its pre-loaded request");
        assertEquals(1, woodMine2.getQueueSize(), "woodMine2 should have received the new wood request");
    }

    // ------------------------------------------------------------------
    // tickWork / tryStartWork integration
    // ------------------------------------------------------------------

    @Test
    void testFactoryStartsWhenIngredientsAvailable() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);

        // Simulate delivery: add wood and handle to D's storage
        doorFactory.receiveItem("wood", 1);
        doorFactory.receiveItem("handle", 1);

        doorFactory.tryStartWork(0, 0, out);
        assertNotNull(doorFactory.currentWork, "Factory should start working");
        assertEquals("door", doorFactory.currentWork.getItemName());
    }

    @Test
    void testFactoryDoesNotStartWithMissingIngredients() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);

        doorFactory.receiveItem("wood", 1);
        // handle not delivered

        doorFactory.tryStartWork(0, 0, out);
        assertNull(doorFactory.currentWork, "Factory should not start with missing ingredients");
    }

    @Test
    void testIngredientConsumedOnStart() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);

        doorFactory.receiveItem("wood", 2);
        doorFactory.receiveItem("handle", 1);
        doorFactory.tryStartWork(0, 0, out);

        // door recipe consumes 1 wood and 1 handle
        assertEquals(1, doorFactory.storage.getOrDefault("wood", 0),
                "Excess wood should remain");
        assertEquals(0, doorFactory.storage.getOrDefault("handle", 0),
                "Handle should be consumed");
    }

    @Test
    void testTickWorkCompletesAfterLatency() {
        int[] counter = {0};
        doorFactory.processRequest("door", null, counter, 0, 0, out);
        doorFactory.receiveItem("wood", 1);
        doorFactory.receiveItem("handle", 1);
        doorFactory.tryStartWork(0, 0, out);

        Order completed = null;
        for (int i = 0; i < doorRecipe.getLatency(); i++) {
            completed = doorFactory.tickWork();
            if (i < doorRecipe.getLatency() - 1) {
                assertNull(completed, "Should not complete before latency is exhausted");
            }
        }
        assertNotNull(completed);
        assertEquals("door", completed.getItemName());
    }
}
