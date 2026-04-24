package edu.duke.ece651.factorysim.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;

public class SimulationControllerTest {

    @Test
    public void testDelegatesToSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.request("iron", "mineA");
        controller.step(3);
        controller.finish();
        controller.connect("mineA", "factoryB");
        controller.disconnect("mineA", "factoryB");
        controller.removeBuilding("factoryB");

        verify(sim).request("iron", "mineA");
        verify(sim).step(3);
        verify(sim).finish();
        verify(sim).connect("mineA", "factoryB");
        verify(sim).disconnect("mineA", "factoryB");
        verify(sim).removeBuilding("factoryB");
    }

    @Test
    public void testBuildBuilding_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.buildBuilding("B", "Type", 1, 2);

        verify(sim).buildBuilding("B", "Type", 1, 2);
    }

    @Test
    public void testBuildBuilding_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.buildBuilding("B", "Type", 1, 2);

        verifyNoMoreInteractions(sim);
    }

    @Test
    public void testSetRequestPolicy_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.setRequestPolicyForBuilding("F1", RequestPolicy.READY)).thenReturn(true);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setRequestPolicy("F1", RequestPolicy.READY, false, false, false));
        verify(sim).setRequestPolicyForBuilding("F1", RequestPolicy.READY);
    }

    @Test
    public void testSetRequestPolicy_defaultTargetUsesBuiltInDefault() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setRequestPolicy("default", null, true, true, false));
        verify(sim).setDefaultRequestPolicy(RequestPolicy.FIFO);
    }

    @Test
    public void testSetRequestPolicy_allTargetUsesExplicitPolicyAndSingleReset() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.resetRequestPolicyForBuilding("F1")).thenReturn(true);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setRequestPolicy("*", RequestPolicy.SJF, false, false, true));
        assertTrue(controller.setRequestPolicy("F1", null, true, false, false));

        verify(sim).setAllRequestPolicies(RequestPolicy.SJF);
        verify(sim).resetRequestPolicyForBuilding("F1");
    }

    @Test
    public void testSetSourcePolicy_allTargetUsesReset() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setSourcePolicy("*", null, true, false, true));
        verify(sim).resetAllSourcePoliciesToDefault();
    }

    @Test
    public void testSetSourcePolicy_defaultExplicitAllExplicitAndSingleReset() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.resetSourcePolicyForBuilding("F1")).thenReturn(true);
        when(sim.setSourcePolicyForBuilding("F2", SourcePolicy.SIMPLE_LAT)).thenReturn(true);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setSourcePolicy("default", SourcePolicy.RECURSIVE_LAT,
                false, true, false));
        assertTrue(controller.setSourcePolicy("*", SourcePolicy.QLEN, false, false, true));
        assertTrue(controller.setSourcePolicy("F1", null, true, false, false));
        assertTrue(controller.setSourcePolicy("F2", SourcePolicy.SIMPLE_LAT,
                false, false, false));

        verify(sim).setDefaultSourcePolicy(SourcePolicy.RECURSIVE_LAT);
        verify(sim).setAllSourcePolicies(SourcePolicy.QLEN);
        verify(sim).resetSourcePolicyForBuilding("F1");
        verify(sim).setSourcePolicyForBuilding("F2", SourcePolicy.SIMPLE_LAT);
    }

    @Test
    public void testSetPolicies_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        assertEquals(false, controller.setRequestPolicy(
                "F1", RequestPolicy.SJF, false, false, false));
        assertEquals(false, controller.setSourcePolicy(
                "F1", SourcePolicy.RECURSIVE_LAT, false, false, false));
        verifyNoMoreInteractions(sim);
    }

    @Test
    public void testGetCurrentCycleDelegatesToSimulation() {
        Simulation sim = mock(Simulation.class);
        when(sim.getCurrentCycle()).thenReturn(7);

        SimulationController controller = new SimulationController(sim);

        assertEquals(7, controller.getCurrentCycle());
        verify(sim).getCurrentCycle();
    }

    @Test
    public void testSetVerbosity_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.setVerbosity(3);

        verify(sim).setVerbosity(3);
    }

    @Test
    public void testSetVerbosity_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.setVerbosity(2);

        verifyNoMoreInteractions(sim);
    }

    @Test
    public void testGetBuildings_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        List<Building> mockList = List.of(mock(Building.class));
        when(sim.getBuildings()).thenReturn(mockList);

        List<Building> result = controller.getBuildings();

        assertEquals(1, result.size());
        verify(sim).getBuildings();
    }

    @Test
    public void testGetBuildings_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        List<Building> result = controller.getBuildings();

        assertTrue(result.isEmpty());
    }

    @Test
    public void testGetRoads_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        List<Road> mockList = List.of(new Road(1, 2));
        when(sim.getRoads()).thenReturn(mockList);

        List<Road> result = controller.getRoads();

        assertEquals(1, result.size());
        verify(sim).getRoads();
    }

    @Test
    public void testGetRoads_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        List<Road> result = controller.getRoads();

        assertTrue(result.isEmpty());
    }

    @Test
    public void testGetTransitLatencyBetween_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.getTransitLatencyBetween("M1", "F1")).thenReturn(5);

        SimulationController controller = new SimulationController(sim);

        assertEquals(5, controller.getTransitLatencyBetween("M1", "F1"));
        verify(sim).getTransitLatencyBetween("M1", "F1");
    }

    @Test
    public void testGetTransitLatencyBetween_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        assertEquals(0, controller.getTransitLatencyBetween("M1", "F1"));
    }

    @Test
    public void testLastConnectStatus_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.wasLastConnectSuccessful()).thenReturn(false);
        when(sim.getLastConnectMessage()).thenReturn("connect failed");

        SimulationController controller = new SimulationController(sim);

        assertEquals(false, controller.wasLastConnectSuccessful());
        assertEquals("connect failed", controller.getLastConnectMessage());
        verify(sim).wasLastConnectSuccessful();
        verify(sim).getLastConnectMessage();
    }

    @Test
    public void testLastConnectStatus_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.wasLastConnectSuccessful());
        assertEquals("", controller.getLastConnectMessage());
    }

    @Test
    public void testLastBuildStatus_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.wasLastBuildSuccessful()).thenReturn(false);
        when(sim.getLastBuildMessage()).thenReturn("build failed");

        SimulationController controller = new SimulationController(sim);

        assertEquals(false, controller.wasLastBuildSuccessful());
        assertEquals("build failed", controller.getLastBuildMessage());
        verify(sim).wasLastBuildSuccessful();
        verify(sim).getLastBuildMessage();
    }

    @Test
    public void testBuildableTypes_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        BuildableBuildingType type = new BuildableBuildingType(
                "T", "mine", List.of(), "iron", null, null, null, List.of());
        when(sim.getBuildableBuildingTypes()).thenReturn(List.of(type));

        SimulationController controller = new SimulationController(sim);

        assertEquals(1, controller.getBuildableBuildingTypes().size());
        verify(sim).getBuildableBuildingTypes();
    }

    @Test
    public void testBuildHelpers_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.wasLastBuildSuccessful());
        assertEquals("", controller.getLastBuildMessage());
        assertTrue(controller.getBuildableBuildingTypes().isEmpty());
    }

    // ---------------------------------------------------------------------
    // Coverage for the ternary branches in set{Request,Source}Policy when
    // defaultTarget==true.
    // ---------------------------------------------------------------------

    @Test
    public void testSetRequestPolicy_defaultTargetWithExplicitPolicyUsesThatPolicy() {
        // Covers the ternary's false branch (useDefaultPolicy == false):
        // the controller should pass the caller-supplied policy straight
        // through to setDefaultRequestPolicy.
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setRequestPolicy(
                "default", RequestPolicy.SJF, false, true, false));

        verify(sim).setDefaultRequestPolicy(RequestPolicy.SJF);
    }

    @Test
    public void testSetSourcePolicy_defaultTargetResetsToInitialDefault() {
        // Covers the ternary's true branch (useDefaultPolicy == true):
        // the controller should coerce back to the initial QLEN policy.
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setSourcePolicy(
                "default", null, true, true, false));

        verify(sim).setDefaultSourcePolicy(SourcePolicy.QLEN);
    }

    // ---------------------------------------------------------------------
    // Coverage for the non-ProductionSimulation branches of policy helpers
    // when allTargets is requested (previously the allTargets reset path
    // was only covered against a ProductionSimulation mock).
    // ---------------------------------------------------------------------

    @Test
    public void testSetRequestPolicy_allTargetsResetRestoresDefault() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        assertTrue(controller.setRequestPolicy("*", null, true, false, true));

        verify(sim).resetAllRequestPoliciesToDefault();
    }

    // ---------------------------------------------------------------------
    // Coverage for getTotalConstructionRobots / getAvailableConstructionRobots
    // (SimulationController lines 175-185 and ProductionSimulation lines 710-711)
    // ---------------------------------------------------------------------

    @Test
    public void testGetConstructionRobots_withProductionSimulationMock() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        when(sim.getTotalConstructionRobots()).thenReturn(4);
        when(sim.getAvailableConstructionRobots()).thenReturn(3);
        SimulationController controller = new SimulationController(sim);

        assertEquals(4, controller.getTotalConstructionRobots());
        assertEquals(3, controller.getAvailableConstructionRobots());
        verify(sim).getTotalConstructionRobots();
        verify(sim).getAvailableConstructionRobots();
    }

    @Test
    public void testGetConstructionRobots_withNonProductionSimulation() {
        Simulation sim = mock(Simulation.class);
        SimulationController controller = new SimulationController(sim);

        assertEquals(0, controller.getTotalConstructionRobots());
        assertEquals(0, controller.getAvailableConstructionRobots());
    }

    @Test
    public void testGetConstructionRobots_withRealProductionSimulation() {
        // Exercises ProductionSimulation.getTotalConstructionRobots (line 710-711)
        // and getAvailableConstructionRobots through a real (non-mocked) instance.
        ProductionSimulation sim = new ProductionSimulation(
                new ArrayList<>(), new HashMap<>(),
                new PrintStream(new ByteArrayOutputStream()));
        SimulationController controller = new SimulationController(sim);

        assertEquals(1, controller.getTotalConstructionRobots());
        assertEquals(1, controller.getAvailableConstructionRobots());
    }
}
