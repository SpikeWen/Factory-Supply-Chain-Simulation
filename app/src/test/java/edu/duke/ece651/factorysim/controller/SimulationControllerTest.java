package edu.duke.ece651.factorysim.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import edu.duke.ece651.factorysim.simulation.Simulation;

public class SimulationControllerTest {

    @Test
    public void testSetVerbosity_withProductionSimulation() {
        ProductionSimulation sim = mock(ProductionSimulation.class);
        SimulationController controller = new SimulationController(sim);

        controller.setVerbosity(3);

        verify(sim).setVerbosity(3);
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
}
