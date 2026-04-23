package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.CostItem;
import edu.duke.ece651.factorysim.model.Order;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Storage;
import edu.duke.ece651.factorysim.model.SourcePolicy;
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
        assertEquals(false, sim.wasLastConnectSuccessful());
    }

    @Test
    void testConnectUnknownDstPrintsError() {
        sim.connect("M", "no-such");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testConnectUnknownSourcePrintsError() {
        sim.connect("missing", "Ha");
        assertTrue(outBuf.toString().contains("Error: building 'missing' not found."));
    }

    @Test
    void testConnectUnknownDestinationPrintsError() {
        sim.connect("M", "missing");
        assertTrue(outBuf.toString().contains("Error: building 'missing' not found."));
    }

    // connect – valid

    @Test
    void testConnectValidPrintsSuccessMessage() {
        sim.connect("M", "Ha");
        assertTrue(outBuf.toString().contains("[connect]"));
        assertTrue(outBuf.toString().contains("M -> Ha"));
        assertTrue(sim.wasLastConnectSuccessful());
    }

    @Test
    void testConnectSuccessPrintsConnectionMessage() {
        sim.connect("M", "Ha");
        assertTrue(outBuf.toString().contains("[connect] M -> Ha"));
    }

    @Test
    void testConnectAddsSourceToTargetSources() {
        // Ha initially has ironMine as its only source.
        // Create a second mine and connect it to Ha via connect().
        Mine ironMine2 = new Mine("M2", ironRecipe);
        FactoryType ht = new FactoryType("HType", List.of("handle"));
        Factory factory2 = new Factory("Ha2", ht, List.of(), registry);

        ProductionSimulation sim2 = new ProductionSimulation(
                List.of(ironMine, ironMine2, factory2), registry, out);

        // Before connect: Ha2 has no sources.
        assertTrue(factory2.getSources().isEmpty());

        sim2.connect("M2", "Ha2");

        // After connect: M2 must appear in Ha2's sources list.
        assertTrue(factory2.getSources().contains(ironMine2));
    }

    @Test
    void testConnectDoesNotDuplicateSource() {
        // Calling connect twice for the same pair should not add the source twice.
        ProductionSimulation sim2 = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);

        sim2.connect("M", "Ha");
        int countAfterFirst = handleFactory.getSources().size();
        sim2.connect("M", "Ha");
        assertEquals(countAfterFirst, handleFactory.getSources().size());
    }

    @Test
    void testGetRoadsReturnsRoadsAfterConnect() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        List<Road> roads = farSim.getRoads();
        assertFalse(roads.isEmpty());
    }

    @Test
    void testConnectImpossiblePathPrintsError() {
        Mine wall1 = new Mine("w1", ironRecipe); wall1.setLocation(-1, 0);
        Mine wall2 = new Mine("w2", ironRecipe); wall2.setLocation( 1, 0);
        Mine wall3 = new Mine("w3", ironRecipe); wall3.setLocation( 0,-1);
        Mine wall4 = new Mine("w4", ironRecipe); wall4.setLocation( 0, 1);

        FactoryType ft = new FactoryType("T", List.of("handle"));
        Factory iso = new Factory("Iso", ft, List.of(), registry);
        iso.setLocation(5, 0);

        ProductionSimulation blockedSim = new ProductionSimulation(
                List.of(ironMine, iso, wall1, wall2, wall3, wall4), registry, out);

        outBuf.reset();
        blockedSim.connect("M", "Iso");
        assertTrue(outBuf.toString().contains("Error: cannot connect"));
    }

    // transit latency

    @Test
    void testTransitLatencyDelaysDelivery() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);

        farSim.setVerbosity(1);
        farSim.request("handle", "Ha");

        farSim.step(2);
        assertFalse(outBuf.toString().contains("[ingredient delivered]"));

        farSim.step(1);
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
        farSim.step(1);
        assertTrue(outBuf.toString().contains("[in transit]"));
    }

    @Test
    void testGetTransitLatencyBetweenNoConnection() {
        // No road planned → should return 0.
        assertEquals(0, sim.getTransitLatencyBetween("M", "Ha"));
    }

    @Test
    void testGetTransitLatencyBetweenAfterConnect() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        // Two intermediate road tiles → latency = 2.
        assertEquals(2, farSim.getTransitLatencyBetween("M", "Ha"));
    }

    @Test
    void testReverseConnectBuildsAdditionalRoadInsteadOfOverlayingOriginalPath() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        int roadsAfterForwardConnect = farSim.getRoads().size();

        farSim.connect("Ha", "M");

        assertTrue(farSim.getRoads().size() > roadsAfterForwardConnect);
    }

    @Test
    void testLastConnectMessageTracksFailureAndSuccess() {
        sim.connect("missing", "Ha");
        assertTrue(sim.getLastConnectMessage().contains("missing"));
        assertEquals(false, sim.wasLastConnectSuccessful());

        outBuf.reset();
        sim.connect("M", "Ha");
        assertTrue(sim.getLastConnectMessage().contains("[connect] M -> Ha"));
        assertTrue(sim.wasLastConnectSuccessful());
    }

    @Test
    void testConnectWithRoadCostWaitsForMaterialsBeforeActivating() {
        ironMine.setLocation(0, 0);
        Factory target = new Factory("Ha2",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target.setLocation(0, 3);
        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, target), registry, List.of(),
                List.of(new CostItem("iron", 1)), out);

        roadSim.connect("M", "Ha2");

        assertTrue(roadSim.wasLastConnectSuccessful());
        assertTrue(roadSim.getLastConnectMessage().contains("under construction"));
        assertTrue(target.getSources().isEmpty());
        assertTrue(roadSim.getRoads().isEmpty());

        roadSim.step(3);

        assertTrue(target.getSources().contains(ironMine));
        assertEquals(2, roadSim.getRoads().size());
        assertTrue(outBuf.toString().contains("[connect complete] M -> Ha2"));
    }

    @Test
    void testConnectWithRoadCostRejectsUnavailableResources() {
        ironMine.setLocation(0, 0);
        Factory target = new Factory("Ha2",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target.setLocation(0, 3);
        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, target), registry, List.of(),
                List.of(new CostItem("wood", 1)), out);

        roadSim.connect("M", "Ha2");

        assertFalse(roadSim.wasLastConnectSuccessful());
        assertTrue(roadSim.getLastConnectMessage().contains("not currently obtainable"));
        assertTrue(target.getSources().isEmpty());
        assertTrue(roadSim.getRoads().isEmpty());
    }

    @Test
    void testConstructionRobotQueuesSecondRoadConnectionUntilFirstCompletes() {
        ironMine.setLocation(0, 0);
        Factory target1 = new Factory("Ha2",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target1.setLocation(0, 3);
        Factory target2 = new Factory("Ha3",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target2.setLocation(3, 0);
        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, target1, target2), registry, List.of(),
                List.of(new CostItem("iron", 1)), 1, out);

        roadSim.connect("M", "Ha2");
        int queuedAfterFirstConnect = ironMine.getQueueSize();
        roadSim.connect("M", "Ha3");

        assertTrue(roadSim.wasLastConnectSuccessful());
        assertTrue(roadSim.getLastConnectMessage().contains("queued for construction robot"));
        assertEquals(queuedAfterFirstConnect, ironMine.getQueueSize());
        assertEquals(0, roadSim.getAvailableConstructionRobots());

        roadSim.step(3);

        assertTrue(target1.getSources().contains(ironMine));
        assertFalse(target2.getSources().contains(ironMine));
        assertTrue(outBuf.toString().contains("[construction started] M -> Ha3 assigned a construction robot"));

        roadSim.step(3);

        assertTrue(target2.getSources().contains(ironMine));
        assertEquals(1, roadSim.getAvailableConstructionRobots());
    }

    @Test
    void testBuildBuildingImmediateAddsNewBuilding() {
        BuildableBuildingType mineType = new BuildableBuildingType(
                "IronMineType", "mine", List.of(), "iron",
                null, null, null, List.of());
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(mineType), List.of(), out);

        buildSim.buildBuilding("M2", "IronMineType", 5, 5);

        assertTrue(buildSim.wasLastBuildSuccessful());
        assertEquals("M2", buildSim.getBuildings().get(1).getName());
        assertEquals(5, buildSim.getBuildings().get(1).getX());
        assertTrue(outBuf.toString().contains("[build] M2 built as IronMineType"));
    }

    @Test
    void testBuildBuildingWithCostCompletesAfterMaterialsArrive() {
        BuildableBuildingType factoryType = new BuildableBuildingType(
                "HandleFactoryType", "factory", List.of("handle"),
                null, null, null, null, List.of(new CostItem("iron", 1)));
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(factoryType), List.of(), out);

        buildSim.buildBuilding("Ha2", "HandleFactoryType", 5, 5);

        Building built = buildSim.getBuildings().get(1);
        assertTrue(buildSim.wasLastBuildSuccessful());
        assertTrue(built.isUnderConstruction());

        buildSim.step(2);

        assertFalse(built.isUnderConstruction());
        assertTrue(outBuf.toString().contains("[build complete] Ha2 completed"));
    }

    @Test
    void testConstructionRobotQueuesSecondBuildingUntilFirstCompletes() {
        BuildableBuildingType factoryType = new BuildableBuildingType(
                "HandleFactoryType", "factory", List.of("handle"),
                null, null, null, null, List.of(new CostItem("iron", 1)));
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(factoryType), List.of(), 1, out);

        buildSim.buildBuilding("Ha2", "HandleFactoryType", 5, 5);
        int queuedAfterFirstBuild = ironMine.getQueueSize();
        buildSim.buildBuilding("Ha3", "HandleFactoryType", 6, 5);

        assertTrue(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getLastBuildMessage().contains("queued for construction robot"));
        assertEquals(queuedAfterFirstBuild, ironMine.getQueueSize());
        assertEquals(0, buildSim.getAvailableConstructionRobots());

        buildSim.step(1);

        Building first = buildSim.getBuildings().stream()
                .filter(b -> b.getName().equals("Ha2"))
                .findFirst()
                .orElseThrow();
        Building second = buildSim.getBuildings().stream()
                .filter(b -> b.getName().equals("Ha3"))
                .findFirst()
                .orElseThrow();
        assertFalse(first.isUnderConstruction());
        assertTrue(second.isUnderConstruction());
        assertTrue(outBuf.toString().contains("[construction started] Ha3 assigned a construction robot"));

        buildSim.step(1);

        assertFalse(second.isUnderConstruction());
        assertEquals(1, buildSim.getAvailableConstructionRobots());
    }

    @Test
    void testConnectRoadCostToStorageTargetAcceptsConstructionMaterials() {
        Recipe woodRecipe = new Recipe("wood", new HashMap<>(), 1);
        registry.put("wood", woodRecipe);
        Mine woodMine = new Mine("W", woodRecipe);
        woodMine.setLocation(0, 0);

        Storage storageTarget = new Storage("S", "gear", 4, 1.0, List.of());
        storageTarget.setLocation(0, 3);

        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(woodMine, storageTarget), registry, List.of(),
                List.of(new CostItem("wood", 1)), out);

        assertDoesNotThrow(() -> roadSim.connect("W", "S"));
        roadSim.step(3);

        assertTrue(storageTarget.getSources().contains(woodMine));
        assertTrue(outBuf.toString().contains("[connect complete] W -> S"));
    }

    @Test
    void testRequestRejectedForBuiltFactoryWithoutSources() {
        Map<String, Integer> gearIngr = new HashMap<>();
        gearIngr.put("iron", 1);
        Recipe gearRecipe = new Recipe("gear", gearIngr, 2);
        registry.put("gear", gearRecipe);

        BuildableBuildingType factoryType = new BuildableBuildingType(
                "GearFactoryType", "factory", List.of("gear"),
                null, null, null, null, List.of(new CostItem("iron", 1)));
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(factoryType), List.of(), out);

        buildSim.buildBuilding("G2", "GearFactoryType", 5, 5);
        buildSim.step(2);
        outBuf.reset();

        buildSim.request("gear", "G2");

        assertTrue(outBuf.toString().contains("cannot currently accept requests"));
        assertTrue(buildSim.getBuildings().stream()
                .filter(b -> b.getName().equals("G2"))
                .findFirst()
                .orElseThrow()
                .getOrderQueue()
                .isEmpty());
    }

    @Test
    void testBuildStorageBuildingImmediateAddsStorage() {
        BuildableBuildingType storageType = new BuildableBuildingType(
                "HandleStorageType", "storage", List.of(),
                null, "handle", 3, 2.0, List.of());
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(storageType), List.of(), out);

        buildSim.buildBuilding("S2", "HandleStorageType", 6, 7);

        assertTrue(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getBuildings().get(1) instanceof Storage);
        Storage built = (Storage) buildSim.getBuildings().get(1);
        assertEquals("handle", built.getStoredItem());
        assertEquals(3, built.getCapacity());
        assertEquals(2.0, built.getPriority());
    }

    @Test
    void testBuildBuildingRejectsDuplicateLocationAndUnknownType() {
        BuildableBuildingType mineType = new BuildableBuildingType(
                "IronMineType", "mine", List.of(), "iron",
                null, null, null, List.of());
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(mineType), List.of(), out);

        buildSim.buildBuilding("Bad", "MissingType", 5, 5);
        assertFalse(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getLastBuildMessage().contains("not found"));

        buildSim.buildBuilding("Bad", "IronMineType", 0, 0);
        assertFalse(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getLastBuildMessage().contains("already occupied"));

        buildSim.buildBuilding("M", "IronMineType", 5, 5);
        assertFalse(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getLastBuildMessage().contains("already exists"));
    }

    @Test
    void testDisconnectRemovesSourceFromTarget() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        assertTrue(handleFactory.getSources().contains(ironMine));

        farSim.disconnect("M", "Ha");

        assertFalse(handleFactory.getSources().contains(ironMine));
        assertTrue(outBuf.toString().contains("[disconnect] M -> Ha"));
    }

    @Test
    void testDisconnectCleansUpRoads() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        assertFalse(farSim.getRoads().isEmpty());

        farSim.disconnect("M", "Ha");

        assertTrue(farSim.getRoads().isEmpty());
    }

    @Test
    void testDisconnectUnknownSourcePrintsError() {
        sim.disconnect("noSuch", "Ha");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testDisconnectUnknownDestinationPrintsError() {
        sim.disconnect("M", "noSuch");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testDisconnectNoConnectionPrintsError() {
        Mine freshMine = new Mine("FM", ironRecipe);
        freshMine.setLocation(0, 0);
        FactoryType ft = new FactoryType("FHType", List.of("handle"));
        Factory freshFactory = new Factory("FH", ft, List.of(), registry);
        freshFactory.setLocation(5, 0);
        ProductionSimulation freshSim = new ProductionSimulation(
                List.of(freshMine, freshFactory), registry, out);
        outBuf.reset();
        freshSim.disconnect("FM", "FH");
        assertTrue(outBuf.toString().contains("no connection"));
    }

    @Test
    void testDisconnectUpdatesLatency() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        assertEquals(2, farSim.getTransitLatencyBetween("M", "Ha"));

        farSim.disconnect("M", "Ha");

        assertEquals(0, farSim.getTransitLatencyBetween("M", "Ha"));
    }

    @Test
    void testRemoveBuildingImmediatelyWhenQueueEmpty() {
        sim.removeBuilding("M");

        assertFalse(sim.getBuildings().stream().anyMatch(b -> b.getName().equals("M")));
        assertTrue(outBuf.toString().contains("[remove complete]"));
    }

    @Test
    void testRemoveBuildingUnknownNamePrintsError() {
        sim.removeBuilding("doesNotExist");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testRemoveBuildingWithQueueDrainsBeforeRemoval() {
        sim.request("iron", "M");
        assertEquals(1, ironMine.getQueueSize());

        sim.removeBuilding("M");

        assertTrue(ironMine.isPendingRemoval());
        assertTrue(outBuf.toString().contains("draining"));
        assertTrue(sim.getBuildings().stream().anyMatch(b -> b.getName().equals("M")));

        sim.step(1);
        assertFalse(sim.getBuildings().stream().anyMatch(b -> b.getName().equals("M")));
        assertTrue(outBuf.toString().contains("[remove complete]"));
    }

    @Test
    void testRemoveBuildingRejectsDuplicateRemoveRequest() {
        sim.request("iron", "M");
        sim.removeBuilding("M");
        outBuf.reset();
        sim.removeBuilding("M");
        assertTrue(outBuf.toString().contains("already pending removal"));
    }

    @Test
    void testRemovedBuildingNoLongerAcceptsRequests() {
        sim.removeBuilding("M");
        outBuf.reset();
        sim.request("iron", "M");
        assertTrue(outBuf.toString().contains("not found"));
    }

    @Test
    void testRemoveBuildingAlsoRemovesItsConnections() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");

        farSim.removeBuilding("M");

        assertFalse(handleFactory.getSources().contains(ironMine));
        assertTrue(farSim.getRoads().isEmpty());
    }

    @Test
    void testPendingRemovalMineRejectsNewRequests() {
        sim.request("iron", "M");
        sim.removeBuilding("M");
        outBuf.reset();
        ironMine.processRequest("iron", null, new int[] { 99 }, 0, 0, out);
        assertEquals(1, ironMine.getQueueSize());
    }

    @Test
    void testPendingRemovalSourceIsSkippedDuringSelection() {
        Mine secondMine = new Mine("M2", ironRecipe);
        FactoryType ht = new FactoryType("HType", List.of("handle"));
        Factory factory = new Factory("Ha2", ht, List.of(ironMine, secondMine), registry);
        ProductionSimulation sim2 = new ProductionSimulation(
                List.of(ironMine, secondMine, factory), registry, out);

        sim2.request("iron", "M");
        sim2.removeBuilding("M");
        sim2.setVerbosity(2);
        outBuf.reset();

        sim2.request("handle", "Ha2");

        String output = outBuf.toString();
        assertTrue(output.contains("Selecting M2"));
        assertFalse(output.contains("Selecting M\n"));
    }

    @Test
    void testConnectDuplicatePendingPrintsError() {
        ironMine.setLocation(0, 0);
        Factory target = new Factory("Ha2",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target.setLocation(0, 3);
        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, target), registry, List.of(),
                List.of(new CostItem("iron", 1)), out);

        roadSim.connect("M", "Ha2");
        assertTrue(roadSim.wasLastConnectSuccessful());

        outBuf.reset();
        roadSim.connect("M", "Ha2");
        assertFalse(roadSim.wasLastConnectSuccessful());
        assertTrue(roadSim.getLastConnectMessage().contains("already under construction"));
    }

    @Test
    void testDisconnectOneOfTwoConnectionsLeavesOtherIntact() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        FactoryType ft2 = new FactoryType("HType2", List.of("handle"));
        Factory factory2 = new Factory("Ha2", ft2, List.of(), registry);
        factory2.setLocation(3, 0);

        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory, factory2), registry, out);
        farSim.connect("M", "Ha");
        farSim.connect("M", "Ha2");

        farSim.disconnect("M", "Ha");

        assertEquals(2, farSim.getTransitLatencyBetween("M", "Ha2"));
    }

    @Test
    void testRemoveBuildingThatIsDestinationCleansLatencyMap() {
        ironMine.setLocation(0, 0);
        handleFactory.setLocation(0, 3);
        ProductionSimulation farSim = new ProductionSimulation(
                List.of(ironMine, handleFactory), registry, out);
        farSim.connect("M", "Ha");
        assertEquals(2, farSim.getTransitLatencyBetween("M", "Ha"));

        farSim.removeBuilding("Ha");

        assertEquals(0, farSim.getTransitLatencyBetween("M", "Ha"));
        assertFalse(farSim.getBuildings().stream().anyMatch(b -> b.getName().equals("Ha")));
        assertTrue(farSim.getRoads().isEmpty());
    }

    @Test
    void testBuildBuildingWithCostFailsWhenResourceNotObtainable() {
        BuildableBuildingType factoryType = new BuildableBuildingType(
                "HandleFactoryType", "factory", List.of("handle"),
                null, null, null, null, List.of(new CostItem("wood", 1)));
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry, List.of(factoryType), List.of(), out);

        buildSim.buildBuilding("Ha2", "HandleFactoryType", 5, 5);

        assertFalse(buildSim.wasLastBuildSuccessful());
        assertTrue(buildSim.getLastBuildMessage().contains("not currently obtainable"));
    }

    @Test
    void testCompleteRoadConnectionFailsWhenPathBlocked() {
        ironMine.setLocation(0, 0);
        Factory target = new Factory("Tgt",
                new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        target.setLocation(4, 0);

        BuildableBuildingType wallType = new BuildableBuildingType(
                "WallType", "mine", List.of(), "iron",
                null, null, null, List.of());

        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, target), registry,
                List.of(wallType),
                List.of(new CostItem("iron", 1)), out);

        roadSim.connect("M", "Tgt");
        assertTrue(roadSim.wasLastConnectSuccessful());

        roadSim.buildBuilding("W1", "WallType", 3, 0);
        roadSim.buildBuilding("W2", "WallType", 5, 0);
        roadSim.buildBuilding("W3", "WallType", 4, 1);
        roadSim.buildBuilding("W4", "WallType", 4, -1);

        outBuf.reset();
        roadSim.step(3);

        assertTrue(outBuf.toString().contains("Error: cannot complete connection"));
    }

    @Test
    void testIsRoadConnectionPendingFalseBranchWhenDstDoesNotMatch() {
        ironMine.setLocation(0, 0);
        Factory ha2 = new Factory("Ha2", new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        ha2.setLocation(0, 3);
        Factory ha3 = new Factory("Ha3", new FactoryType("HType", List.of("handle")),
                List.of(), registry);
        ha3.setLocation(3, 0);

        ProductionSimulation roadSim = new ProductionSimulation(
                List.of(ironMine, ha2, ha3), registry, List.of(),
                List.of(new CostItem("iron", 1)), out);

        roadSim.connect("M", "Ha2");
        assertTrue(roadSim.wasLastConnectSuccessful());

        roadSim.connect("M", "Ha3");
        assertTrue(roadSim.wasLastConnectSuccessful());
    }

    @Test
    void testGetBuildableBuildingTypesAndRoadCost() {
        BuildableBuildingType mineType = new BuildableBuildingType(
                "IronMineType", "mine", List.of(), "iron",
                null, null, null, List.of());
        ProductionSimulation buildSim = new ProductionSimulation(
                List.of(ironMine), registry,
                List.of(mineType),
                List.of(new CostItem("iron", 2)), out);

        List<BuildableBuildingType> types = buildSim.getBuildableBuildingTypes();
        assertEquals(1, types.size());
        assertEquals("IronMineType", types.get(0).getName());

        List<CostItem> cost = buildSim.getRoadCost();
        assertEquals(1, cost.size());
        assertEquals("iron", cost.get(0).getItem());
        assertEquals(2, cost.get(0).getCount());
    }

    @Test
    void testDefaultPoliciesPropagateToBuildingsUsingDefault() {
        sim.setDefaultRequestPolicy(RequestPolicy.READY);
        sim.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);

        assertEquals(RequestPolicy.READY, ironMine.getRequestPolicy());
        assertEquals(RequestPolicy.READY, handleFactory.getRequestPolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, ironMine.getSourcePolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, handleFactory.getSourcePolicy());
    }

    @Test
    void testExplicitPoliciesDoNotChangeWithLaterDefaultUpdates() {
        assertTrue(sim.setRequestPolicyForBuilding("Ha", RequestPolicy.SJF));
        assertTrue(sim.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT));

        sim.setDefaultRequestPolicy(RequestPolicy.READY);
        sim.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);

        assertEquals(RequestPolicy.SJF, handleFactory.getRequestPolicy());
        assertEquals(SourcePolicy.RECURSIVE_LAT, handleFactory.getSourcePolicy());
        assertEquals(RequestPolicy.READY, ironMine.getRequestPolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, ironMine.getSourcePolicy());
    }

    @Test
    void testResetPolicyRestoresCurrentDefault() {
        sim.setDefaultRequestPolicy(RequestPolicy.READY);
        sim.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);
        sim.setRequestPolicyForBuilding("Ha", RequestPolicy.SJF);
        sim.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT);

        assertTrue(sim.resetRequestPolicyForBuilding("Ha"));
        assertTrue(sim.resetSourcePolicyForBuilding("Ha"));

        assertEquals(RequestPolicy.READY, handleFactory.getRequestPolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, handleFactory.getSourcePolicy());
        assertTrue(handleFactory.usesDefaultRequestPolicy());
        assertTrue(handleFactory.usesDefaultSourcePolicy());
    }

    // ---------------------------------------------------------------------
    // Coverage for per-building / bulk policy helpers that were not
    // exercised elsewhere.
    // ---------------------------------------------------------------------

    @Test
    void testSetRequestPolicyForBuildingReturnsFalseWhenBuildingUnknown() {
        assertFalse(sim.setRequestPolicyForBuilding("Ghost", RequestPolicy.SJF));
    }

    @Test
    void testSetSourcePolicyForBuildingReturnsFalseWhenBuildingUnknown() {
        assertFalse(sim.setSourcePolicyForBuilding("Ghost", SourcePolicy.SIMPLE_LAT));
    }

    @Test
    void testResetRequestPolicyForBuildingReturnsFalseWhenBuildingUnknown() {
        assertFalse(sim.resetRequestPolicyForBuilding("Ghost"));
    }

    @Test
    void testResetSourcePolicyForBuildingReturnsFalseWhenBuildingUnknown() {
        assertFalse(sim.resetSourcePolicyForBuilding("Ghost"));
    }

    @Test
    void testSetAllRequestPoliciesAppliesToEveryBuilding() {
        sim.setAllRequestPolicies(RequestPolicy.READY);

        assertEquals(RequestPolicy.READY, ironMine.getRequestPolicy());
        assertEquals(RequestPolicy.READY, handleFactory.getRequestPolicy());
        assertFalse(ironMine.usesDefaultRequestPolicy());
        assertFalse(handleFactory.usesDefaultRequestPolicy());
    }

    @Test
    void testSetAllSourcePoliciesAppliesToEveryBuilding() {
        sim.setAllSourcePolicies(SourcePolicy.RECURSIVE_LAT);

        assertEquals(SourcePolicy.RECURSIVE_LAT, ironMine.getSourcePolicy());
        assertEquals(SourcePolicy.RECURSIVE_LAT, handleFactory.getSourcePolicy());
        assertFalse(ironMine.usesDefaultSourcePolicy());
        assertFalse(handleFactory.usesDefaultSourcePolicy());
    }

    @Test
    void testResetAllRequestPoliciesToDefaultReplacesExplicitChoices() {
        sim.setRequestPolicyForBuilding("M", RequestPolicy.SJF);
        sim.setRequestPolicyForBuilding("Ha", RequestPolicy.READY);
        sim.setDefaultRequestPolicy(RequestPolicy.FIFO);

        sim.resetAllRequestPoliciesToDefault();

        assertEquals(RequestPolicy.FIFO, ironMine.getRequestPolicy());
        assertEquals(RequestPolicy.FIFO, handleFactory.getRequestPolicy());
        assertTrue(ironMine.usesDefaultRequestPolicy());
        assertTrue(handleFactory.usesDefaultRequestPolicy());
    }

    @Test
    void testResetAllSourcePoliciesToDefaultReplacesExplicitChoices() {
        sim.setSourcePolicyForBuilding("M", SourcePolicy.SIMPLE_LAT);
        sim.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT);
        sim.setDefaultSourcePolicy(SourcePolicy.QLEN);

        sim.resetAllSourcePoliciesToDefault();

        assertEquals(SourcePolicy.QLEN, ironMine.getSourcePolicy());
        assertEquals(SourcePolicy.QLEN, handleFactory.getSourcePolicy());
        assertTrue(ironMine.usesDefaultSourcePolicy());
        assertTrue(handleFactory.usesDefaultSourcePolicy());
    }
}
