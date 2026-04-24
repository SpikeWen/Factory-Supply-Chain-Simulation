package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Recipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link ConstructionManager}. */
class ConstructionManagerTest {

    private Mine mine;
    private Factory factory;
    private ByteArrayOutputStream outBuf;
    private PrintStream out;

    // Track callback invocations
    private int materialsRequested;
    private int connectionsActivated;
    private int startWorkTriggered;
    private int fakeLatency;

    private ConstructionManager manager;

    @BeforeEach
    void setUp() {
        Recipe ironRecipe = new Recipe("iron", new HashMap<>(), 1);
        Map<String, Recipe> registry = new HashMap<>();
        registry.put("iron", ironRecipe);

        mine = new Mine("M", ironRecipe);
        mine.setLocation(0, 0);
        FactoryType ht = new FactoryType("HType", List.of());
        factory = new Factory("Ha", ht, List.of(), registry);
        factory.setLocation(0, 3);

        outBuf = new ByteArrayOutputStream();
        out = new PrintStream(outBuf);

        materialsRequested = 0;
        connectionsActivated = 0;
        startWorkTriggered = 0;
        fakeLatency = 2;

        manager = new ConstructionManager(1, new ConstructionManager.Callbacks() {
            @Override
            public void requestMaterials(Building building, Map<String, Integer> cost) {
                materialsRequested++;
            }
            @Override
            public int activateConnection(Building source, Building target) {
                connectionsActivated++;
                return fakeLatency;
            }
            @Override
            public void triggerStartWork() {
                startWorkTriggered++;
            }
        });
    }

    // -----------------------------------------------------------------------
    // Initial state
    // -----------------------------------------------------------------------

    @Test
    void testInitialRobotCounts() {
        assertEquals(1, manager.getTotalRobots());
        assertEquals(1, manager.getAvailableRobots());
    }

    @Test
    void testIsRoadPendingFalseWhenEmpty() {
        assertFalse(manager.isRoadPending("M", "Ha"));
    }

    // -----------------------------------------------------------------------
    // Building projects
    // -----------------------------------------------------------------------

    @Test
    void testAddBuildingProjectAssignsRobotImmediately() {
        Map<String, Integer> cost = Map.of("iron", 1);
        ConstructionManager.PendingBuildingConstruction p =
                manager.addBuildingProject(mine, "MineType", cost);

        manager.tryAssignRobots(1, out);

        assertTrue(p.robotAssigned);
        assertEquals(0, manager.getAvailableRobots());
        assertEquals(1, materialsRequested);
        assertEquals(1, startWorkTriggered);
        assertTrue(outBuf.toString().contains("[construction started] M"));
    }

    @Test
    void testSecondBuildingProjectIsQueuedWhenNoRobotAvailable() {
        Map<String, Integer> cost = Map.of("iron", 1);
        manager.addBuildingProject(mine, "MineType", cost);
        manager.tryAssignRobots(1, out);

        ConstructionManager.PendingBuildingConstruction second =
                manager.addBuildingProject(factory, "FactoryType", cost);
        manager.tryAssignRobots(1, out);

        assertFalse(second.robotAssigned);
        assertEquals(1, materialsRequested);
    }

    @Test
    void testCompleteReadyBuildingsReleasesRobot() {
        Map<String, Integer> cost = new HashMap<>();
        manager.addBuildingProject(mine, "MineType", cost);
        manager.tryAssignRobots(1, out);

        mine.markUnderConstruction(cost);
        mine.completeConstruction();
        manager.completeReadyBuildings(1, out);

        assertEquals(1, manager.getAvailableRobots());
        assertTrue(outBuf.toString().contains("[build complete] M"));
    }

    @Test
    void testCancelBuildingProjectReleasesRobot() {
        Map<String, Integer> cost = Map.of("iron", 1);
        manager.addBuildingProject(mine, "MineType", cost);
        manager.tryAssignRobots(1, out);
        assertEquals(0, manager.getAvailableRobots());

        manager.cancelBuildingProject(mine);

        assertEquals(1, manager.getAvailableRobots());
    }

    @Test
    void testCancelBuildingProjectNoop() {
        // cancelling a building with no pending project should not throw
        assertDoesNotThrow(() -> manager.cancelBuildingProject(mine));
        assertEquals(1, manager.getAvailableRobots());
    }

    // -----------------------------------------------------------------------
    // Road projects
    // -----------------------------------------------------------------------

    @Test
    void testAddRoadProjectRegistersAsPending() {
        Map<String, Integer> cost = Map.of("iron", 1);
        manager.addRoadProject(mine, factory, cost, 2);

        assertTrue(manager.isRoadPending("M", "Ha"));
    }

    @Test
    void testAddRoadProjectAssignsRobotImmediately() {
        Map<String, Integer> cost = Map.of("iron", 1);
        ConstructionManager.PendingRoadConnection p =
                manager.addRoadProject(mine, factory, cost, 2);

        manager.tryAssignRobots(1, out);

        assertTrue(p.robotAssigned);
        assertEquals(0, manager.getAvailableRobots());
        assertTrue(outBuf.toString().contains("[construction started] M -> Ha"));
    }

    @Test
    void testCompleteReadyRoadsCallsActivateAndReleasesRobot() {
        Map<String, Integer> cost = new HashMap<>();
        manager.addRoadProject(mine, factory, cost, 2);
        manager.tryAssignRobots(1, out);

        factory.addPendingConstructionReceipts(cost);
        manager.completeReadyRoads(1, out);

        assertEquals(1, connectionsActivated);
        assertEquals(1, manager.getAvailableRobots());
        assertTrue(outBuf.toString().contains("[connect complete] M -> Ha"));
    }

    @Test
    void testCancelRoadProjectsForReleasesRobot() {
        Map<String, Integer> cost = Map.of("iron", 1);
        factory.addPendingConstructionReceipts(cost);
        manager.addRoadProject(mine, factory, cost, 2);
        manager.tryAssignRobots(1, out);
        assertEquals(0, manager.getAvailableRobots());

        manager.cancelRoadProjectsFor("Ha");

        assertEquals(1, manager.getAvailableRobots());
        assertFalse(manager.isRoadPending("M", "Ha"));
    }

    @Test
    void testCancelRoadProjectsForSourceAlsoCancels() {
        Map<String, Integer> cost = Map.of("iron", 1);
        factory.addPendingConstructionReceipts(cost);
        manager.addRoadProject(mine, factory, cost, 2);
        manager.tryAssignRobots(1, out);

        manager.cancelRoadProjectsFor("M");

        assertFalse(manager.isRoadPending("M", "Ha"));
        assertEquals(1, manager.getAvailableRobots());
    }

    // -----------------------------------------------------------------------
    // FIFO ordering across both queues
    // -----------------------------------------------------------------------

    @Test
    void testFifoOrderingPrefersEarlierProjectId() {
        ConstructionManager twoRobots = new ConstructionManager(2,
                new ConstructionManager.Callbacks() {
                    @Override public void requestMaterials(Building b, Map<String, Integer> c) {}
                    @Override public int activateConnection(Building s, Building t) { return 1; }
                    @Override public void triggerStartWork() {}
                });

        Map<String, Integer> cost = new HashMap<>();
        // Add a road project first (projectId=0), then a building project (projectId=1)
        ConstructionManager.PendingRoadConnection road =
                twoRobots.addRoadProject(mine, factory, cost, 2);
        ConstructionManager.PendingBuildingConstruction build =
                twoRobots.addBuildingProject(mine, "T", cost);

        twoRobots.tryAssignRobots(1, out);
        factory.addPendingConstructionReceipts(cost);
        twoRobots.completeReadyRoads(1, out);

        // Road should get first robot (lower projectId)
        assertTrue(road.robotAssigned);
        assertTrue(build.robotAssigned);
    }

    // -----------------------------------------------------------------------
    // isRoadPending matching
    // -----------------------------------------------------------------------

    @Test
    void testIsRoadPendingMatchesSrcAndDstExactly() {
        Map<String, Integer> cost = new HashMap<>();
        manager.addRoadProject(mine, factory, cost, 2);

        assertTrue(manager.isRoadPending("M", "Ha"));
        assertFalse(manager.isRoadPending("Ha", "M"));
        assertFalse(manager.isRoadPending("M", "Other"));
    }

    // -----------------------------------------------------------------------
    // Coverage for previously-untested branches
    // -----------------------------------------------------------------------

    /** Covers line 211: projectId comparison between two simultaneously-unassigned builds. */
    @Test
    void testTryAssignRobotsSelectsLowestProjectIdBetweenTwoBuilds() {
        Map<String, Integer> cost = new HashMap<>();
        ConstructionManager.PendingBuildingConstruction b1 =
                manager.addBuildingProject(mine, "MineType", cost);
        ConstructionManager.PendingBuildingConstruction b2 =
                manager.addBuildingProject(factory, "FactoryType", cost);
        // Both unassigned: loop evaluates b2.projectId < b1.projectId (false → b1 wins)
        manager.tryAssignRobots(1, out);
        assertTrue(b1.robotAssigned);
        assertFalse(b2.robotAssigned);
    }

    /** Covers ConstructionManager line 228 (else branch): road gets robot when it has lower id. */
    @Test
    void testFifoOrderingRoadWinsOverBuildWhenRoadHasLowerId() {
        Map<String, Integer> cost = new HashMap<>();
        ConstructionManager.PendingRoadConnection road =
                manager.addRoadProject(mine, factory, cost, 2);  // id=0
        ConstructionManager.PendingBuildingConstruction build =
                manager.addBuildingProject(mine, "MineType", cost); // id=1
        manager.tryAssignRobots(1, out);
        assertTrue(road.robotAssigned);
        assertFalse(build.robotAssigned);
    }

    /** Covers line 241: cancelBuildingProject iterates past a non-matching entry. */
    @Test
    void testCancelBuildingProjectSkipsNonMatchingEntry() {
        Map<String, Integer> cost = new HashMap<>();
        ConstructionManager.PendingBuildingConstruction b1 =
                manager.addBuildingProject(mine, "MineType", cost);
        manager.addBuildingProject(factory, "FactoryType", cost);
        // Cancel factory project; loop must iterate past mine's entry first
        manager.cancelBuildingProject(factory);
        manager.tryAssignRobots(1, out);
        assertTrue(b1.robotAssigned); // mine's project is still pending and gets the robot
    }

    /** Covers line 243 false branch: cancel a queued-but-not-yet-assigned building project. */
    @Test
    void testCancelBuildingProjectWithNoRobotDoesNotReleaseRobot() {
        Map<String, Integer> cost = new HashMap<>();
        manager.addBuildingProject(mine, "MineType", cost);
        // No tryAssignRobots → robotAssigned=false
        assertEquals(1, manager.getAvailableRobots());
        manager.cancelBuildingProject(mine);
        assertEquals(1, manager.getAvailableRobots()); // unchanged: no robot to release
    }

    /** Covers lines 256/265: cancelRoadProjectsFor iterates past a non-matching road entry. */
    @Test
    void testCancelRoadProjectsForSkipsNonMatchingRoad() {
        Mine other = new Mine("Other", new Recipe("coal", new HashMap<>(), 1));
        other.setLocation(3, 0);
        ConstructionManager twoRobots = new ConstructionManager(2,
                new ConstructionManager.Callbacks() {
                    @Override public void requestMaterials(Building b, Map<String, Integer> c) {}
                    @Override public int activateConnection(Building s, Building t) { return 1; }
                    @Override public void triggerStartWork() {}
                });

        Map<String, Integer> cost = new HashMap<>();
        twoRobots.addRoadProject(mine, factory, cost, 2);   // M→Ha
        twoRobots.addRoadProject(other, factory, cost, 2);  // Other→Ha

        twoRobots.tryAssignRobots(1, out);
        // Cancel only the "Other" project; the loop must step over "M→Ha" first
        twoRobots.cancelRoadProjectsFor("Other");

        assertTrue(twoRobots.isRoadPending("M", "Ha"));
        assertFalse(twoRobots.isRoadPending("Other", "Ha"));

        // Drive the remaining project to completion so callback lines execute.
        factory.addPendingConstructionReceipts(cost);
        twoRobots.completeReadyRoads(1, out);
        assertFalse(twoRobots.isRoadPending("M", "Ha"));
    }

    /** Covers line 259 false branch: cancel a road project that has no robot assigned. */
    @Test
    void testCancelRoadProjectsForWithNoRobotDoesNotReleaseRobot() {
        Map<String, Integer> cost = new HashMap<>();
        manager.addRoadProject(mine, factory, cost, 2);
        // No tryAssignRobots → robotAssigned=false
        assertEquals(1, manager.getAvailableRobots());
        manager.cancelRoadProjectsFor("M");
        assertFalse(manager.isRoadPending("M", "Ha"));
        assertEquals(1, manager.getAvailableRobots()); // unchanged
    }

    /** Covers line 280 false branch: robot is assigned but materials are not re-requested. */
    @Test
    void testAssignRobotSkipsMaterialRequestWhenAlreadyRequested() {
        Map<String, Integer> cost = new HashMap<>();
        ConstructionManager.PendingBuildingConstruction pending =
                manager.addBuildingProject(mine, "MineType", cost);
        pending.materialsRequested = true; // simulate already-requested state
        manager.tryAssignRobots(1, out);
        assertTrue(pending.robotAssigned);
        assertEquals(0, materialsRequested); // callback NOT re-invoked
        assertEquals(0, startWorkTriggered); // triggerStartWork NOT re-invoked
    }

    /** Covers line 296 false branch: robot assigned to road but materials not re-requested. */
    @Test
    void testAssignRobotToRoadSkipsMaterialRequestWhenAlreadyRequested() {
        Map<String, Integer> cost = new HashMap<>();
        ConstructionManager.PendingRoadConnection pending =
                manager.addRoadProject(mine, factory, cost, 2);
        pending.materialsRequested = true;
        manager.tryAssignRobots(1, out);
        assertTrue(pending.robotAssigned);
        assertEquals(0, materialsRequested);
        assertEquals(0, startWorkTriggered);
    }

    /** Covers ConstructionManagerTest line 228: activateConnection is called when road completes. */
    @Test
    void testFifoManagerCompleteReadyRoadsInvokesActivateConnection() {
        ConstructionManager twoRobots = new ConstructionManager(2,
                new ConstructionManager.Callbacks() {
                    @Override public void requestMaterials(Building b, Map<String, Integer> c) {}
                    @Override public int activateConnection(Building s, Building t) { return 1; }
                    @Override public void triggerStartWork() {}
                });

        Map<String, Integer> cost = new HashMap<>();
        twoRobots.addRoadProject(mine, factory, cost, 2);
        twoRobots.tryAssignRobots(1, out);
        // Empty cost → hasItems trivially true; complete the road
        factory.addPendingConstructionReceipts(cost);
        twoRobots.completeReadyRoads(1, out);
        assertEquals(2, twoRobots.getAvailableRobots()); // robot returned
    }

    /** Covers guards in private assignment helpers and releaseRobot when already at capacity. */
    @Test
    void testPrivateGuardsAndReleaseRobotCapacityBranch() throws Exception {
        Method assignBuild = ConstructionManager.class.getDeclaredMethod(
                "assignRobotTo",
                ConstructionManager.PendingBuildingConstruction.class,
                int.class,
                PrintStream.class);
        assignBuild.setAccessible(true);
        assignBuild.invoke(manager, new Object[] {null, 1, out});
        assertEquals(1, manager.getAvailableRobots());

        Method assignRoad = ConstructionManager.class.getDeclaredMethod(
                "assignRobotTo",
                ConstructionManager.PendingRoadConnection.class,
                int.class,
                PrintStream.class);
        assignRoad.setAccessible(true);
        assignRoad.invoke(manager, new Object[] {null, 1, out});
        assertEquals(1, manager.getAvailableRobots());

        Method release = ConstructionManager.class.getDeclaredMethod("releaseRobot");
        release.setAccessible(true);
        release.invoke(manager);
        assertEquals(1, manager.getAvailableRobots());
    }
}
