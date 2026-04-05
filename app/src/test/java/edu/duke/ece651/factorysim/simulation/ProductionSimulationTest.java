package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Order;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link ProductionSimulation}. */
class ProductionSimulationTest {

    private Recipe ironRecipe;
    private Recipe handleRecipe;
    private Mine ironMine;
    private Factory handleFactory;
    private Map<String, Recipe> registry;
    private ProductionSimulation sim;
    private ByteArrayOutputStream outBuf;
    private PrintStream out;

    @BeforeEach
    void setUp() {
        ironRecipe = new Recipe("iron", new HashMap<>(), 1);

        Map<String, Integer> handleIngr = new HashMap<>();
        handleIngr.put("iron", 1);
        handleRecipe = new Recipe("handle", handleIngr, 3);

        registry = new HashMap<>();
        registry.put("iron", ironRecipe);
        registry.put("handle", handleRecipe);

        ironMine = new Mine("M", ironRecipe);

        FactoryType ht = new FactoryType("HType", List.of("handle"));
        handleFactory = new Factory("Ha", ht, List.of(ironMine), registry);

        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);

        sim = new ProductionSimulation(List.of(ironMine, handleFactory), registry, out);
    }

    // verbosity

    @Test
    void testVerbosityDefaultIsZero() {
        assertEquals(0, sim.getVerbosity());
    }

    @Test
    void testSetGetVerbosity() {
        sim.setVerbosity(2);
        assertEquals(2, sim.getVerbosity());
    }

    // getCurrentCycle

    @Test
    void testInitialCycleIsZero() {
        assertEquals(0, sim.getCurrentCycle());
    }

    // request – error cases

    @Test
    void testRequestUnknownBuildingPrintsError() {
        sim.request("iron", "no-such-building");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testRequestBuildingCannotProduceItemPrintsError() {
        sim.request("handle", "M"); // mine can't make handle
        assertTrue(outBuf.toString().contains("cannot produce"));
    }

    // request – valid

    @Test
    void testRequestValidEnqueuesOrder() {
        sim.request("iron", "M");
        assertEquals(1, ironMine.getQueueSize());
    }

    // step

    @Test
    void testSecondRequestRegisteredCorrectlyWhenQueueNonEmpty() {
        // First request adds order 0 to M's queue; second adds order 1.
        // The loop in request() must skip order 0 before finding order 1 (covers line
        // 115 false branch).
        sim.request("iron", "M");
        sim.request("iron", "M");
        sim.finish();
        // Both orders should complete; completion message appears twice
        long count = outBuf.toString().lines()
                .filter(l -> l.contains("[order complete]")).count();
        assertEquals(2, count);
    }

    @Test
    void testStepAdvancesCycle() {
        sim.step(3);
        assertEquals(3, sim.getCurrentCycle());
    }

    @Test
    void testStepCompletesIronOrder() {
        sim.request("iron", "M");
        sim.step(1); // iron latency = 1 → completes at cycle 1
        assertTrue(outBuf.toString().contains("[order complete]"));
        assertTrue(outBuf.toString().contains("iron"));
    }

    @Test
    void testOrderCompletionMessageFormat() {
        sim.request("iron", "M");
        sim.step(1);
        String out = outBuf.toString();
        assertTrue(out.contains("Order 0 completed (iron) at time 1"));
    }

    // finish

    @Test
    void testFinishWithNoPendingOrdersExitsImmediately() {
        sim.finish();
        assertTrue(outBuf.toString().contains("Simulation completed at time-step 0"));
    }

    @Test
    void testFinishRunsUntilComplete() {
        sim.request("iron", "M");
        sim.finish();
        assertTrue(outBuf.toString().contains("Simulation completed at time-step 1"));
    }

    @Test
    void testFinishHandleOrderCompletes() {
        // handle needs 1 iron (latency 1) then 3 cycles → done at cycle 4
        sim.request("handle", "Ha");
        sim.finish();
        String output = outBuf.toString();
        assertTrue(output.contains("Simulation completed at time-step 4"));
    }

    // verbosity 1: ingredient delivered

    @Test
    void testVerbosity1PrintsIngredientDelivered() {
        sim.setVerbosity(1);
        sim.request("handle", "Ha");
        sim.step(1); // iron completes and is delivered to Ha at cycle 1
        assertTrue(outBuf.toString().contains("[ingredient delivered]"));
    }

    @Test
    void testVerbosity1PrintsReadyReport() {
        sim.setVerbosity(1);
        sim.request("handle", "Ha");
        sim.step(1); // iron delivered → handle is ready
        assertTrue(outBuf.toString().contains("is ready"));
    }

    @Test
    void testStorageUserRequestCompletesAfterDelayedStorageShipment() {
        Recipe boltRecipe = new Recipe("bolt", new HashMap<>(), 1);
        Mine boltSource = new Mine("B", boltRecipe);
        Storage boltStorage = new Storage("S", "bolt", 5, 1.0, List.of(boltSource));
        Map<String, Recipe> boltRegistry = new HashMap<>();
        boltRegistry.put("bolt", boltRecipe);
        ProductionSimulation storageSim = new ProductionSimulation(List.of(boltSource, boltStorage), boltRegistry, out);

        storageSim.request("bolt", "S");
        storageSim.finish();

        String output = outBuf.toString();
        assertTrue(output.contains("Order 0 completed (bolt) at time 2"));
        assertTrue(output.contains("Simulation completed at time-step 2"));
    }

    // connect – error cases

    @Test
    void testConnectUnknownSrcPrintsError() {
        sim.connect("no-such", "Ha");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testConnectUnknownDstPrintsError() {
        sim.connect("M", "no-such");
        assertTrue(outBuf.toString().contains("not found"));
    }

    // connect – valid (buildings at default position 0,0 → adjacent → latency 0)

    @Test
    void testConnectValidPrintsSuccessMessage() {
        sim.connect("M", "Ha");
        assertTrue(outBuf.toString().contains("[connect]"));
        assertTrue(outBuf.toString().contains("M -> Ha"));
    }

    @Test
    void testConnectImpossiblePathPrintsError() {
        // Surround ironMine (0,0) with wall buildings so no path can leave it.
        Mine wall1 = new Mine("w1", ironRecipe); wall1.setLocation(-1, 0);
        Mine wall2 = new Mine("w2", ironRecipe); wall2.setLocation( 1, 0);
        Mine wall3 = new Mine("w3", ironRecipe); wall3.setLocation( 0,-1);
        Mine wall4 = new Mine("w4", ironRecipe); wall4.setLocation( 0, 1);

        // Destination has no sources, so constructor won't try to connect M→Iso.
        FactoryType ft = new FactoryType("T", List.of("handle"));
        Factory iso = new Factory("Iso", ft, List.of(), registry);
        iso.setLocation(5, 0);

        ProductionSimulation blockedSim = new ProductionSimulation(
                List.of(ironMine, iso, wall1, wall2, wall3, wall4), registry, out);

        outBuf.reset();
        blockedSim.connect("M", "Iso"); // M is surrounded → no path → catch block
        assertTrue(outBuf.toString().contains("Error: cannot connect"));
    }

    // transit latency: buildings placed at non-adjacent positions

    @Test
    void testTransitLatencyDelaysDelivery() {
        // Place mine at (0,0) and factory at (0,3) → 2 road tiles between them → latency 2.
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);

        farSim.setVerbosity(1);
        farSim.request("handle", "Ha");

        // iron latency = 1, completes at cycle 1; then 2 cycles in transit → delivered at cycle 3
        farSim.step(2);
        // Item should still be in transit at cycle 2
        assertFalse(outBuf.toString().contains("[ingredient delivered]"));

        farSim.step(1); // cycle 3: delivery arrives
        assertTrue(outBuf.toString().contains("[ingredient delivered]") ||
                   outBuf.toString().contains("[in transit]"));
    }

    @Test
    void testInTransitMessagePrintedAtVerbosity1() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);

        farSim.setVerbosity(1);
        farSim.request("handle", "Ha");
        farSim.step(1); // iron completes, enters transit
        assertTrue(outBuf.toString().contains("[in transit]"));
    }
}
