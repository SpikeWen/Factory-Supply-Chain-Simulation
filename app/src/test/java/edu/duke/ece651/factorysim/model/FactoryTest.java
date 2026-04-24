package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Factory}.
 *
 * The tests use a simple door-making scenario:
 * 
 *   iron mine  →  handle factory  →  door factory
 *   wood mine
 * 
 * door requires: 1 wood, 1 handle (latency 12)
 * handle requires: 1 iron (latency 5)
 * wood / iron are raw resources (latency 1)
 */
class FactoryTest {

    //Recipes 
    private Recipe woodRecipe;
    private Recipe ironRecipe;
    private Recipe handleRecipe;
    private Recipe doorRecipe;

    //Registry 
    private Map<String, Recipe> registry;

    // Buildings 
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
    // canProduce / getRecipeFor / getType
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

    // processRequest – structure and order numbering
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

   
    // Source selection，chhoose a shortest queue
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
    // tickWork / tryStartWork integration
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

  @Test
  public void testFactorySelectionPrint() {
    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe recipe = new Recipe("tool", ing, 1);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("tool", recipe);
    FactoryType ft = new FactoryType("toolType", List.of("tool"));
    Recipe mineRecipe = new Recipe("iron", new HashMap<>(), 1);
    Mine mine = new Mine("M", mineRecipe);
    Factory factory = new Factory("F", ft, List.of(mine), registry);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(out);
    int[] counter = {0};
    factory.processRequest("tool", null, counter, 0, 2, ps);
    String output = out.toString();
    assertTrue(output.contains("[source selection]"));
  }

  @Test
  public void testFactorySelectionSourceFilter() {
    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe recipe = new Recipe("tool", ing, 1);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("tool", recipe);
    FactoryType ft = new FactoryType("toolType", List.of("tool"));
    Mine mineIron = new Mine("MI", new Recipe("iron", new HashMap<>(), 1));
    Mine mineWood = new Mine("MW", new Recipe("wood", new HashMap<>(), 1));
    Factory factory = new Factory("F", ft, List.of(mineIron, mineWood), registry);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(out);
    int[] counter = {0};
    factory.processRequest("tool", null, counter, 0, 2, ps);
    String output = out.toString();
    assertTrue(output.contains("MI:0"));
    assertFalse(output.contains("MW:"));
  }

  @Test
  void testSourceSelectionSimpleLatencyUsesRemainingWork() {
    Map<String, Integer> handleIngr = new HashMap<>();
    handleIngr.put("iron", 1);
    Recipe handle = new Recipe("handle", handleIngr, 5);

    Map<String, Integer> doorIngr = new HashMap<>();
    doorIngr.put("handle", 1);
    Recipe door = new Recipe("door", doorIngr, 1);

    Map<String, Recipe> reg = new HashMap<>();
    reg.put("iron", ironRecipe);
    reg.put("handle", handle);
    reg.put("door", door);

    FactoryType handleType = new FactoryType("HT", List.of("handle"));
    Factory h1 = new Factory("H1", handleType, List.of(ironMine), reg);
    Factory h2 = new Factory("H2", handleType, List.of(ironMine), reg);

    Order inProgress = new Order(0, "handle", null, handleIngr, 5);
    h1.orderQueue.add(inProgress);
    h1.currentWork = inProgress;
    inProgress.startWorking();
    for (int i = 0; i < 4; i++) {
      inProgress.tick();
    }

    Order waiting = new Order(1, "handle", null, handleIngr, 5);
    h2.orderQueue.add(waiting);

    Factory requesterFactory = new Factory("D3",
            new FactoryType("DT", List.of("door")),
            List.of(h2, h1),
            reg);
    requesterFactory.setExplicitSourcePolicy(SourcePolicy.SIMPLE_LAT);

    int[] counter = {2};
    requesterFactory.processRequest("door", null, counter, 0, 0, out);

    assertEquals(2, h1.getQueueSize());
    assertEquals(1, h2.getQueueSize());
  }

  @Test
  void testSourceSelectionRecursiveLatencyUsesSupplierEstimate() {
    Mine ironMine2 = new Mine("M2", ironRecipe);

    Map<String, Integer> handleIngr = new HashMap<>();
    handleIngr.put("iron", 1);
    Recipe handle = new Recipe("handle", handleIngr, 5);

    Map<String, Integer> doorIngr = new HashMap<>();
    doorIngr.put("handle", 1);
    Recipe door = new Recipe("door", doorIngr, 1);

    Map<String, Recipe> reg = new HashMap<>();
    reg.put("iron", ironRecipe);
    reg.put("handle", handle);
    reg.put("door", door);

    FactoryType handleType = new FactoryType("HT", List.of("handle"));
    Factory h1 = new Factory("H1", handleType, List.of(ironMine), reg);
    Factory h2 = new Factory("H2", handleType, List.of(ironMine2), reg);

    int[] preloadCounter = {0};
    ironMine2.processRequest("iron", null, preloadCounter, 0, 0, out);
    ironMine2.processRequest("iron", null, preloadCounter, 0, 0, out);
    ironMine2.processRequest("iron", null, preloadCounter, 0, 0, out);

    Factory requesterFactory = new Factory("D4",
            new FactoryType("DT", List.of("door")),
            List.of(h2, h1),
            reg);
    requesterFactory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    requesterFactory.processRequest("door", null, preloadCounter, 0, 2, ps);

    assertEquals(1, h1.getQueueSize());
    assertEquals(0, h2.getQueueSize());
    assertTrue(buf.toString().contains("[source selection]: D4 (recursivelat)"));
    assertTrue(buf.toString().contains("H2:9"));
    assertTrue(buf.toString().contains("H1:6"));
    assertTrue(buf.toString().contains("Selecting H1"));
  }

  /** Covers Factory lines 51-58: canAcceptAnyRequest returns false when all sources unavailable. */
  @Test
  void testCanAcceptAnyRequestReturnsFalseWhenAllSourcesUnavailable() {
    // Mark ironMine under construction → handleFactory's only source can't accept iron
    // → canAcceptRequest("handle") = false → canAcceptAnyRequest() loops through all
    //   recipes, all fail, returns false at line 58
    ironMine.markUnderConstruction(Map.of("coal", 1));
    assertFalse(handleFactory.isViable());
  }

  /** Covers Factory lines 54-55: canAcceptAnyRequest returns true as soon as one recipe is viable. */
  @Test
  void testCanAcceptAnyRequestReturnsTrueWhenRecipeIsViable() {
    assertTrue(handleFactory.isViable());
  }

  @Test
  void testProcessRequestRejectedWhenPendingRemoval() {
    handleFactory.markPendingRemoval();
    int queueBefore = handleFactory.getQueueSize();
    int[] counter = {100};

    handleFactory.processRequest("handle", null, counter, 0, 0, out);

    assertEquals(queueBefore, handleFactory.getQueueSize());
  }

  @Test
  void testProcessRequestAbortsWhenIngredientHasNoAvailableSource() {
    // Build a factory whose recipe needs iron, but configure a registry
    // where no declared source can actually produce iron.  The factory
    // should enqueue its own order but break out of the ingredient loop
    // once selectSourceWithScores returns a null source.
    Recipe solidIronRecipe = new Recipe("solidIron", Map.of("iron", 1), 4);
    Map<String, Recipe> localRegistry = new HashMap<>(registry);
    localRegistry.put("solidIron", solidIronRecipe);

    // Sources exist but none can produce "iron" (only wood).
    Factory orphanFactory = new Factory("Orphan",
        new FactoryType("OrphanType", List.of("solidIron")),
        List.of(woodMine),
        localRegistry);

    int[] counter = {0};
    int woodQueueBefore = woodMine.getQueueSize();

    orphanFactory.processRequest("solidIron", null, counter, 0, 0, out);

    // Non-viable requests are now rejected before the order is queued.
    assertEquals(0, orphanFactory.getQueueSize());
    assertEquals(woodQueueBefore, woodMine.getQueueSize());
  }

  @Test
  void testProcessRequestWithVerbosity2AndNoSourceLogsNoSelection() {
    // Same no-source scenario, but non-viable requests are rejected
    // before source-selection logging occurs.
    Recipe solidIronRecipe = new Recipe("solidIron", Map.of("iron", 1), 4);
    Map<String, Recipe> localRegistry = new HashMap<>(registry);
    localRegistry.put("solidIron", solidIronRecipe);
    Factory orphanFactory = new Factory("Orphan",
        new FactoryType("OrphanType", List.of("solidIron")),
        List.of(woodMine),
        localRegistry);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] counter = {0};

    orphanFactory.processRequest("solidIron", null, counter, 0, 2, ps);

    String text = buf.toString();
    assertEquals(0, orphanFactory.getQueueSize());
    assertFalse(text.contains("[Orphan:solidIron:0] For ingredient iron"));
    assertFalse(text.contains("Selecting "));
  }

  /** A test helper that bypasses pre-check viability to hit the null-source guard in Factory.processRequest. */
  static class GuardBypassFactory extends Factory {
    GuardBypassFactory(String name, FactoryType type, List<Building> sources, Map<String, Recipe> recipeRegistry) {
      super(name, type, sources, recipeRegistry);
    }

    @Override
    public boolean canAcceptRequest(String itemName) {
      return true;
    }
  }

  /** Covers Factory lines 140-141: processRequest returns early when source selection yields null. */
  @Test
  void testProcessRequestReturnsWhenNoSourceSelected() {
    Recipe needsIron = new Recipe("tool", Map.of("iron", 1), 1);
    Map<String, Recipe> localRegistry = new HashMap<>();
    localRegistry.put("tool", needsIron);
    FactoryType type = new FactoryType("ToolType", List.of("tool"));
    Factory noSourceFactory = new GuardBypassFactory("NoSrc", type, List.of(), localRegistry);

    int[] counter = {0};
    noSourceFactory.processRequest("tool", null, counter, 0, 0, out);

    assertEquals(1, counter[0]);
    assertEquals(1, noSourceFactory.getQueueSize());
  }
}
