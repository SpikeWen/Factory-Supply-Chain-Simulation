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
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for group-of-3 storage behavior.
 */
class StorageTest {
    private Storage storage;
    private Mine boltMine;
    private Mine requester;
    private ByteArrayOutputStream outBuf;
    private PrintStream out;

    @BeforeEach
    void setUp() {
        boltMine = new Mine("Bolt Mine", new Recipe("bolt", new HashMap<>(), 1));
        requester = new Mine("Requester", new Recipe("gear", new HashMap<>(), 1));
        storage = new Storage("Bolt Storage", "bolt", 4, 1.0, List.of(boltMine));
        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);
    }

    @Test
    void testGetters() {
        assertEquals("bolt", storage.getStoredItem());
        assertEquals(4, storage.getCapacity());
        assertEquals(1.0, storage.getPriority());
        assertEquals(0, storage.getStockCount());
        assertEquals(0, storage.getOutstandingSourceRequests());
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
    void testProcessRequestWithoutStockQueuesAndRequestsSource() {
        int[] counter = { 0 };

        storage.processRequest("bolt", requester, counter, 0, 1, out);

        assertEquals(2, counter[0]);
        assertEquals(1, storage.getOrderQueue().size());
        assertEquals(1, storage.getWaitingRequestCount());
        assertEquals(1, storage.getQueueSize());
        assertEquals(1, storage.getOutstandingSourceRequests());
        assertEquals(1, boltMine.getQueueSize());
        assertTrue(outBuf.toString().contains("[ingredient assignment]: bolt assigned to Bolt Storage"));
    }

    @Test
    void testProcessRequestWithoutAnySourceLeavesRequestQueued() {
        Storage noSourceStorage = new Storage("No Source", "bolt", 4, 1.0, List.of());
        int[] counter = { 0 };

        noSourceStorage.processRequest("bolt", requester, counter, 0, 0, out);

        assertEquals(0, counter[0]);
        assertEquals(0, noSourceStorage.getOrderQueue().size());
        assertEquals(0, noSourceStorage.getWaitingRequestCount());
        assertEquals(0, noSourceStorage.getOutstandingSourceRequests());
    }

    @Test
    void testReceiveItemBecomesAvailableNextCycle() {
        storage.receiveItem("bolt", 2, 3);

        storage.onCycleStart(3);
        assertEquals(0, storage.getStockCount());

        storage.onCycleStart(4);
        assertEquals(2, storage.getStockCount());
        assertEquals(-2, storage.getQueueSize());
    }

    @Test
    void testReceiveItemUsingCurrentCycleOverload() {
        storage.onCycleStart(5);
        storage.receiveItem("bolt", 2);

        storage.onCycleStart(5);
        assertEquals(0, storage.getStockCount());

        storage.onCycleStart(6);
        assertEquals(2, storage.getStockCount());
    }

    @Test
    void testRequestFromStockShipsOnNextCycle() {
        int[] counter = { 0 };
        storage.receiveItem("bolt", 1, 0);
        storage.onCycleStart(1);

        storage.processRequest("bolt", requester, counter, 1, 0, out);

        assertEquals(0, storage.getStockCount());
        assertEquals(0, storage.getWaitingRequestCount());
        assertEquals(1, storage.getOrderQueue().size());

        storage.onCycleStart(2);
        List<Order> completed = storage.tickCompletedOrders();

        assertEquals(1, completed.size());
        assertEquals("bolt", completed.get(0).getItemName());
        assertEquals(requester, completed.get(0).getRequester());
        assertEquals(0, storage.getOrderQueue().size());
    }

    @Test
    void testWaitingRequestShipsWhenArrivalMatures() {
        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        storage.receiveItem("bolt", 1, 1);

        storage.onCycleStart(2);
        List<Order> completed = storage.tickCompletedOrders();

        assertEquals(1, completed.size());
        assertEquals(0, storage.getOrderQueue().size());
        assertEquals(0, storage.getStockCount());
    }

    @Test
    void testMultipleRequestsCanShipSameCycle() {
        int[] counter = { 0 };
        storage.receiveItem("bolt", 3, 0);
        storage.onCycleStart(1);

        storage.processRequest("bolt", requester, counter, 1, 0, out);
        storage.processRequest("bolt", requester, counter, 1, 0, out);
        storage.processRequest("bolt", requester, counter, 1, 0, out);

        storage.onCycleStart(2);
        List<Order> completed = storage.tickCompletedOrders();

        assertEquals(3, completed.size());
        assertEquals(0, storage.getOrderQueue().size());
        assertEquals(0, storage.getStockCount());
    }

    @Test
    void testOnCycleStartSkipsAlreadyScheduledOrders() {
        int[] counter = { 0 };
        storage.receiveItem("bolt", 2, 0);
        storage.onCycleStart(1);
        storage.processRequest("bolt", requester, counter, 1, 0, out);
        storage.receiveItem("bolt", 1, 1);

        storage.onCycleStart(2);
        List<Order> completed = storage.tickCompletedOrders();

        assertEquals(1, completed.size());
        assertEquals(2, storage.getStockCount());
        assertEquals(0, storage.getOrderQueue().size());
    }

    @Test
    void testPeriodicRefillUsesFrequencyRule() {
        int[] counter = { 0 };

        storage.performCycleMaintenance(counter, 3, 0, out);
        assertEquals(0, boltMine.getQueueSize());

        storage.performCycleMaintenance(counter, 4, 0, out);
        assertEquals(1, storage.getOutstandingSourceRequests());
        assertEquals(1, boltMine.getQueueSize());
    }

    @Test
    void testPeriodicRefillDoesNothingWithoutSources() {
        Storage noSourceStorage = new Storage("No Source", "bolt", 4, 1.0, List.of());
        int[] counter = { 0 };

        noSourceStorage.performCycleMaintenance(counter, 4, 0, out);

        assertEquals(0, noSourceStorage.getOutstandingSourceRequests());
        assertEquals(0, noSourceStorage.getOrderQueue().size());
    }

    @Test
    void testPeriodicRefillDoesNothingWhenRemainingSpaceIsZero() {
        int[] counter = { 0 };
        storage.receiveItem("bolt", 4, 0);
        storage.onCycleStart(1);

        storage.performCycleMaintenance(counter, 4, 0, out);

        assertEquals(4, storage.getStockCount());
        assertEquals(0, storage.getOutstandingSourceRequests());
        assertEquals(0, boltMine.getQueueSize());
    }

    @Test
    void testTotalQueuedLatencyUsesStockAndFallsBackToQueue() {
        storage.receiveItem("bolt", 2, 0);
        storage.onCycleStart(1);

        assertEquals(-2, storage.getTotalQueuedLatency());

        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 1, 0, out);
        storage.processRequest("bolt", requester, counter, 1, 0, out);

        assertEquals(2, storage.getTotalQueuedLatency());
    }

    @Test
    void testStorageEstimateUsesStockAndSourceFallback() {
        Building.PlanningState stockedState = new Building.PlanningState();
        storage.receiveItem("bolt", 1, 0);
        storage.onCycleStart(1);

        assertEquals(-1, storage.getEstimatedQueueSize(stockedState));
        assertEquals(-1, storage.getSimpleLatencyScore("bolt", stockedState));
        Building.EstimateResult stockedResult =
                storage.estimateProductionLatency("bolt", stockedState, new java.util.HashSet<>());
        assertEquals(0, stockedResult.getEstimatedLatency());

        Storage emptyStorage = new Storage("Empty Storage", "bolt", 4, 1.0, List.of(boltMine));
        Building.PlanningState emptyState = new Building.PlanningState();
        Building.EstimateResult fallbackResult =
                emptyStorage.estimateProductionLatency("bolt", emptyState, new java.util.HashSet<>());

        assertEquals(1, fallbackResult.getEstimatedLatency());
        assertEquals(1, emptyStorage.getEstimatedQueueSize(fallbackResult.getNextState()));
    }

    @Test
    void testStorageEstimateRejectsWrongItemAndUnderConstruction() {
        Building.PlanningState state = new Building.PlanningState();

        assertTrue(storage.estimateProductionLatency(
                "gear", state, new java.util.HashSet<>()).isUnreachable());

        storage.markUnderConstruction(Map.of("wood", 1));
        assertTrue(storage.estimateProductionLatency(
                "bolt", state, new java.util.HashSet<>()).isUnreachable());
    }

    @Test
    void testReadyReportsAlwaysEmpty() {
        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);

        assertTrue(storage.getReadyOrderReports().isEmpty());
    }

    @Test
    void testTryStartWorkDoesNothing() {
        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);

        storage.tryStartWork(0, 2, out);

        assertEquals(1, storage.getOrderQueue().size());
    }

    @Test
    void testUnderConstructionStorageSkipsNormalStorageBehavior() {
        int[] counter = { 0 };
        storage.markUnderConstruction(Map.of("wood", 1));

        assertFalse(storage.canProduce("bolt"));
        assertThrows(IllegalArgumentException.class,
                () -> storage.processRequest("bolt", requester, counter, 0, 0, out));

        storage.receiveItem("gear", 1, 0);
        assertTrue(storage.hasItems(Map.of("gear", 1)));

        storage.onCycleStart(1);
        assertEquals(0, storage.getStockCount());

        assertTrue(storage.tickCompletedOrders().isEmpty());
        storage.performCycleMaintenance(counter, 4, 0, out);
        assertEquals(0, storage.getOutstandingSourceRequests());
        assertEquals(0, boltMine.getQueueSize());
    }

    @Test
    void testProcessRequestWrongItemThrows() {
        int[] counter = { 0 };
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> storage.processRequest("gear", null, counter, 0, 0, out));
        assertEquals("Storage 'Bolt Storage' cannot provide 'gear'", exception.getMessage());
    }

    @Test
    void testReceiveWrongItemThrows() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> storage.receiveItem("gear", 1, 0));
        assertEquals("Storage 'Bolt Storage' cannot receive 'gear'", exception.getMessage());
    }

    @Test
    void testStorageStockPreferredBySimpleLatencyPolicy() {
        Recipe widgetRecipe = new Recipe("widget", Map.of("bolt", 1), 1);
        Map<String, Recipe> registry = new HashMap<>();
        registry.put("bolt", new Recipe("bolt", new HashMap<>(), 1));
        registry.put("widget", widgetRecipe);

        Factory requesterFactory = new Factory("Widget Factory",
                new FactoryType("WidgetType", List.of("widget")),
                List.of(boltMine, storage),
                registry);
        requesterFactory.setExplicitSourcePolicy(SourcePolicy.SIMPLE_LAT);

        storage.receiveItem("bolt", 1, 0);
        storage.onCycleStart(1);

        int[] counter = { 0 };
        requesterFactory.processRequest("widget", null, counter, 1, 0, out);

        assertEquals(0, boltMine.getQueueSize());
        assertEquals(0, storage.getStockCount());
        assertEquals(1, storage.getOrderQueue().size());
    }

    @Test
    void testStorageStockPreferredByRecursiveLatencyPolicy() {
        Recipe widgetRecipe = new Recipe("widget", Map.of("bolt", 1), 1);
        Map<String, Recipe> registry = new HashMap<>();
        registry.put("bolt", new Recipe("bolt", new HashMap<>(), 1));
        registry.put("widget", widgetRecipe);

        Factory requesterFactory = new Factory("Widget Factory",
                new FactoryType("WidgetType", List.of("widget")),
                List.of(boltMine, storage),
                registry);
        requesterFactory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

        storage.receiveItem("bolt", 1, 0);
        storage.onCycleStart(1);

        int[] counter = { 0 };
        requesterFactory.processRequest("widget", null, counter, 1, 0, out);

        assertEquals(0, boltMine.getQueueSize());
        assertEquals(0, storage.getStockCount());
        assertEquals(1, storage.getOrderQueue().size());
    }

    @Test
    void testCanRemoveNowFalseWhenQueueNotEmpty() {
        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        storage.markPendingRemoval();

        assertFalse(storage.canRemoveNow());
    }

    @Test
    void testCanRemoveNowTrueWhenAllConditionsMet() {
        storage.markPendingRemoval();

        assertTrue(storage.canRemoveNow());
    }

    @Test
    void testPerformCycleMaintenanceNoOpWhenPendingRemoval() {
        storage.markPendingRemoval();
        int[] counter = { 0 };

        storage.performCycleMaintenance(counter, 1, 0, out);

        assertEquals(0, boltMine.getQueueSize());
    }

    @Test
    void testProcessRequestRejectedWhenDrainingAndStockEmpty() {
        storage.markPendingRemoval();
        int[] counter = { 0 };
        int sizeBefore = storage.getQueueSize();

        storage.processRequest("bolt", requester, counter, 0, 0, out);

        assertEquals(sizeBefore, storage.getQueueSize());
    }

    // ---------------------------------------------------------------------
    // Coverage for Storage.java edge paths
    // ---------------------------------------------------------------------

    @Test
    void testSimpleLatencyScoreFallsBackToSuperWhenStockEmpty() {
        // No stock: the stock-based shortcut should not apply,
        // so Storage must defer to Building's queue-latency computation.
        Building.PlanningState state = new Building.PlanningState();

        int score = storage.getSimpleLatencyScore("bolt", state);

        // Queue is empty → total queued latency 0 → super returns 0.
        assertEquals(0, score);

        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        Building.PlanningState fresh = new Building.PlanningState();
        int scoreAfter = storage.getSimpleLatencyScore("bolt", fresh);

        // With one waiting request, fallback should still return a
        // non-negative queue-based score (not the -stock shortcut).
        assertTrue(scoreAfter >= 0, "fallback score should be non-negative, was " + scoreAfter);
    }

    @Test
    void testEstimateMarksResultUnreachableWhenNoSourceCanProduce() {
        // A mine for a different item can never satisfy "bolt", so the
        // storage's recursive estimator should report unreachable.
        Mine wrongMine = new Mine("WrongMine",
                new Recipe("gear", new HashMap<>(), 1));
        Storage lonely = new Storage("Lonely", "bolt", 4, 1.0, List.of(wrongMine));

        Building.EstimateResult result = lonely.estimateProductionLatency(
                "bolt", new Building.PlanningState(), new java.util.HashSet<>());

        assertTrue(result.isUnreachable());
    }

    @Test
    void testEstimateUnitLatencyFallsBackToOneWhenSourceHasNoRecipe() {
        // Chain two storages so the outer one's "source" is another Storage
        // whose getRecipeFor(...) always returns null.  estimateUnitLatency
        // should therefore hit the `return 1` fallback rather than using a
        // source recipe's latency.
        Storage upstream = new Storage("Upstream", "bolt", 4, 1.0, List.of());
        Storage outer = new Storage("Outer", "bolt", 4, 1.0, List.of(upstream));
        outer.receiveItem("bolt", 2, 0);
        outer.onCycleStart(1);

        // At this point stock == 2 and estimateUnitLatency must loop all
        // sources, find no recipe, and fall back to 1.
        int score = outer.getSimpleLatencyScore(
                "bolt", new Building.PlanningState());

        // Score = -estimateUnitLatency * effectiveStock = -1 * 2 = -2.
        assertEquals(-2, score);
    }

    // -----------------------------------------------------------------------
    // Coverage for previously-untested branches
    // -----------------------------------------------------------------------

    /** Covers Storage line 107: canAcceptAnyRequest delegates to canAcceptRequest(storedItem). */
    @Test
    void testIsViableWhenSourceCanAccept() {
        assertTrue(storage.isViable()); // canAcceptAnyRequest() → canAcceptRequest("bolt") → true
    }

    /** Covers Storage line 107 false path: storage is not viable when it cannot accept a request. */
    @Test
    void testIsNotViableWhenSourceIsUnavailable() {
        boltMine.markUnderConstruction(Map.of("iron", 1));
        assertFalse(storage.isViable());
    }

    /** Covers Storage line 129: canAcceptRequest returns true when a source can accept. */
    @Test
    void testCanAcceptRequestTrueWhenSourceIsAvailable() {
        // 0 stock, no arrivals, no outstanding requests → delegated to source check (line 129)
        assertTrue(storage.canAcceptRequest("bolt"));
    }

    /** Covers Storage lines 123-124: cycle detection halts infinite recursion. */
    @Test
    void testCanAcceptRequestCycleDetectionPreventsInfiniteLoop() {
        Storage a = new Storage("CycleA", "bolt", 4, 1.0, new java.util.ArrayList<>());
        Storage b = new Storage("CycleB", "bolt", 4, 1.0, new java.util.ArrayList<>());
        a.sources.add(b);
        b.sources.add(a);
        // a→b→a: second entry for "CycleA|bolt" triggers lines 123-124 → return false
        assertFalse(a.canAcceptRequest("bolt"));
    }

    /** Covers Storage lines 234-235: processRequest aborts early when pending removal but
     *  outstanding source requests keep canAcceptRequest returning true. */
    @Test
    void testProcessRequestAbortsAtPendingRemovalCheckWhenOutstandingRequestsExist() {
        int[] counter = { 0 };
        // First request: no stock → requestOneFromSource called → outstandingSourceRequests=1
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        assertEquals(1, storage.getOutstandingSourceRequests());

        storage.markPendingRemoval();

        // canAcceptRequest passes (outstanding > 0), enqueues, no stock → checks isPendingRemoval
        // → returns at lines 234-235 without calling requestOneFromSource again
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        assertEquals(1, boltMine.getQueueSize()); // mine received only 1 request
    }

    /** Covers Storage lines 394-395: requestOneFromSource returns silently when source is null. */
    @Test
    void testRequestOneFromSourceNoopsWhenNoViableSourceExists() {
        // Bump outstandingSourceRequests so canAcceptRequest stays true on the second call
        int[] counter = { 0 };
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        assertEquals(1, boltMine.getQueueSize());

        // Mark mine as under construction → selectSourceWithScores returns null selected source
        boltMine.markUnderConstruction(Map.of("iron", 1));

        // canAcceptRequest passes (outstanding=1 > 0), but selectSourceWithScores → null
        // → return at lines 394-395 without incrementing outstandingSourceRequests further
        storage.processRequest("bolt", requester, counter, 0, 0, out);
        assertEquals(1, boltMine.getQueueSize()); // mine was NOT asked again
    }

    @Test
    void testCanRemoveNowReflectsPendingArrivalsAndEmptyState() {
        // Freshly-built storage with nothing queued and no stock: safe to
        // remove immediately.
        Storage empty = new Storage("Empty", "bolt", 4, 1.0, List.of());
        assertTrue(empty.canRemoveNow());

        // Scheduling a future arrival populates arrivalsByCycle, which must
        // flip canRemoveNow back to false even though stockCount is still 0
        // and no orders are queued.  This exercises the arrivalsByCycle
        // short-circuit in Storage.canRemoveNow().
        empty.receiveItem("bolt", 1, 10);
        assertFalse(empty.canRemoveNow());
    }
}
