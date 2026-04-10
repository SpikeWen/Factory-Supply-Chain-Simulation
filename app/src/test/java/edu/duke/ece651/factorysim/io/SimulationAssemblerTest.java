package edu.duke.ece651.factorysim.io;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildingDefinition;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.ProductionDefinition;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Storage;
import edu.duke.ece651.factorysim.simulation.ProductionSimulation;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationAssemblerTest {
        private final SimulationAssembler assembler = new SimulationAssembler();

        @Test
        void test_assembleRejectsNullInputs() {
                IllegalArgumentException nullDefinition = assertThrows(
                                IllegalArgumentException.class,
                                () -> assembler.assemble(null, new PrintStream(new ByteArrayOutputStream())));
                assertEquals("Missing required field: definition", nullDefinition.getMessage());

                ProductionDefinition definition = new ProductionDefinition(List.of(), List.of(), List.of());
                IllegalArgumentException nullOut = assertThrows(
                                IllegalArgumentException.class,
                                () -> assembler.assemble(definition, null));
                assertEquals("Missing required field: out", nullOut.getMessage());
        }

        @Test
        void test_assemble() {
                ProductionDefinition definition = new ProductionDefinition(
                                List.of(
                                                new Recipe("door", Map.of("wood", 1), 2),
                                                new Recipe("wood", Map.of(), 1)),
                                List.of(new FactoryType("door", List.of("door"))),
                                List.of(
                                                new BuildingDefinition("D", "door", null, null, null, null, 10, 8,
                                                                List.of("W")),
                                                new BuildingDefinition("W", null, "wood", null, null, null, 15, 13,
                                                                List.of())));

                ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
                ProductionSimulation simulation = assembler.assemble(definition, new PrintStream(outBuf));

                assertNotNull(simulation);
                simulation.request("door", "D");
                simulation.finish();
                assertTrue(outBuf.toString().contains("[order complete]"));
                assertTrue(outBuf.toString().contains("door"));
        }

        @Test
        void test_assembleAppliesRuntimeLocations() {
                ProductionDefinition definition = new ProductionDefinition(
                                List.of(
                                                new Recipe("door", Map.of("wood", 1), 2),
                                                new Recipe("wood", Map.of(), 1)),
                                List.of(new FactoryType("door", List.of("door"))),
                                List.of(
                                                new BuildingDefinition("D", "door", null, null, null, null, 10, 8,
                                                                List.of("W")),
                                                new BuildingDefinition("W", null, "wood", null, null, null, 15, 13,
                                                                List.of())));

                ProductionSimulation simulation = assembler.assemble(definition,
                                new PrintStream(new ByteArrayOutputStream()));

                List<Building> buildings = simulation.getBuildings();
                assertEquals(2, buildings.size());
                assertEquals(definition.getBuildings().get(0).getX(), buildings.get(0).getX());
                assertEquals(definition.getBuildings().get(0).getY(), buildings.get(0).getY());
                assertEquals(definition.getBuildings().get(1).getX(), buildings.get(1).getX());
                assertEquals(definition.getBuildings().get(1).getY(), buildings.get(1).getY());
        }

        @Test
        void test_assembleCreatesRuntimeStorage() {
                ProductionDefinition definition = new ProductionDefinition(
                                List.of(new Recipe("bolt", Map.of(), 1)),
                                List.of(),
                                List.of(
                                                new BuildingDefinition("Bolt Storage", null, null,
                                                                "bolt", 100, 1.7, 4, 3, List.of("Bolt Mine")),
                                                new BuildingDefinition("Bolt Mine", null, "bolt",
                                                                null, null, null, 10, 8, List.of())));

                ProductionSimulation simulation = assembler.assemble(definition,
                                new PrintStream(new ByteArrayOutputStream()));

                List<Building> buildings = simulation.getBuildings();
                assertEquals(2, buildings.size());
                Storage storage = assertInstanceOf(Storage.class, buildings.get(0));
                assertEquals("Bolt Storage", storage.getName());
                assertEquals("bolt", storage.getStoredItem());
                assertEquals(100, storage.getCapacity());
                assertEquals(1.7, storage.getPriority());
                assertEquals(4, storage.getX());
                assertEquals(3, storage.getY());
                assertEquals(1, storage.getSources().size());
                assertEquals("Bolt Mine", storage.getSources().get(0).getName());
        }
}
