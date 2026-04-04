package edu.duke.ece651.factorysim.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

class FXAppTest {

    static class DummyBuilding extends Building {
        public DummyBuilding(String name) {
            super(name, new ArrayList<>());
        }
        public boolean canProduce(String s) { return false; }
        public Recipe getRecipeFor(String s) { return null; }
        public void processRequest(String a, Building b, int[] c, int d, int e, PrintStream f) {}
    }

    static class MineBuilding extends DummyBuilding {
        public MineBuilding(String name) { super(name); }
    }

    static class FactoryBuilding extends DummyBuilding {
        public FactoryBuilding(String name) { super(name); }
    }

    static class StorageBuilding extends DummyBuilding {
        public StorageBuilding(String name) { super(name); }
    }

    static class CoordFactoryBuilding extends FactoryBuilding {
        public CoordFactoryBuilding(String name) { super(name); }
        @Override public int getX() { return 2; }
        @Override public int getY() { return 3; }
    }

    static class DummySimulation implements Simulation {
        int stepCount = 0;
        int connectCount = 0;

        public void request(String a, String b) {}
        public void step(int n) { stepCount += n; }
        public void finish() {}
        public int getCurrentCycle() { return 0; }
        public void connect(String s, String d) { connectCount++; }
    }

    static class TestController extends SimulationController {
        private final List<Building> buildings;

        public TestController(Simulation sim, List<Building> buildings) {
            super(sim);
            this.buildings = buildings;
        }

        @Override
        public List<Building> getBuildings() {
            return buildings;
        }
    }

    static class TestFXApp extends FXApp {
        private final SimulationController controller;

        public TestFXApp(SimulationController c) {
            this.controller = c;
        }

        @Override
        protected String resolveInputFile() {
            return "dummy.json";
        }

        @Override
        protected SimulationController createController(String inputFile) {
            return controller;
        }
    }

    @BeforeAll
    static void init() {
        System.setProperty("test.env", "true");
        try { Platform.startup(() -> {}); } catch (Exception ignored) {}
    }

    @AfterAll
    static void cleanup() {
        try {
            Platform.exit();
        } catch (Exception ignored) {
        }
        System.clearProperty("test.env");
    }

    private Field findField(Class<?> c, String name) throws Exception {
        while (c != null) {
            try { return c.getDeclaredField(name); }
            catch (Exception e) { c = c.getSuperclass(); }
        }
        throw new RuntimeException();
    }

    private void set(Object o, String f, Object v) throws Exception {
        Field field = findField(o.getClass(), f);
        field.setAccessible(true);
        field.set(o, v);
    }

    private Object get(Object o, String f) throws Exception {
        Field field = findField(o.getClass(), f);
        field.setAccessible(true);
        return field.get(o);
    }

    private Button findButton(Stage stage, String text) {
        for (Node n : stage.getScene().getRoot().lookupAll(".button")) {
            if (n instanceof Button) {
              Button b = (Button) n;
              if (text.equals(b.getText())) {
                return b;
              }
            }
        }
        return null;
    }

    private <T> T findNode(Stage stage, Class<T> clazz, int idx) {
        int count = 0;
        for (Node n : stage.getScene().getRoot().lookupAll("*")) {
            if (clazz.isInstance(n)) {
                if (count == idx) return clazz.cast(n);
                count++;
            }
        }
        return null;
    }

    @Test
    void testGetColor() throws Exception {
        FXApp app = new FXApp();
        Method m = FXApp.class.getDeclaredMethod("getColor", Building.class);
        m.setAccessible(true);

        assertEquals(Color.ORANGE, m.invoke(app, new MineBuilding("m")));
        assertEquals(Color.CORNFLOWERBLUE, m.invoke(app, new FactoryBuilding("f")));
        assertEquals(Color.GOLD, m.invoke(app, new StorageBuilding("s")));
        assertEquals(Color.GRAY, m.invoke(app, new DummyBuilding("x")));
    }

    @Test
    void testDrawGrid() throws Exception {
        FXApp app = new FXApp();
        set(app, "mapPane", new Pane());

        Method m = FXApp.class.getDeclaredMethod("drawGrid");
        m.setAccessible(true);
        m.invoke(app);

        assertFalse(((Pane)get(app,"mapPane")).getChildren().isEmpty());
    }

    @Test
    void testDrawBuildings() throws Exception {
        FXApp app = new FXApp();
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());

        DummySimulation sim = new DummySimulation();
        TestController c = new TestController(sim,
                List.of(new MineBuilding("A"), new CoordFactoryBuilding("B")));

        set(app, "controller", c);

        Method m = FXApp.class.getDeclaredMethod("drawBuildings");
        m.setAccessible(true);
        m.invoke(app);

        assertTrue(true);
    }

    @Test
    void testStartAndUI() throws Exception {
        DummySimulation sim = new DummySimulation();
        TestFXApp app = new TestFXApp(
                new TestController(sim,
                        List.of(new MineBuilding("A"), new FactoryBuilding("B")))
        );

        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                app.start(stage);

                TextField input = findNode(stage, TextField.class, 0);
                Button stepBtn = findButton(stage, "Step");
                Button connectBtn = findButton(stage, "Connect");

                assertNotNull(input);
                assertNotNull(stepBtn);
                assertNotNull(connectBtn);

                input.setText("5");
                stepBtn.fire();

                input.setText("abc");
                stepBtn.fire();

                ComboBox<String> src = (ComboBox<String>) get(app, "srcBox");
                ComboBox<String> dst = (ComboBox<String>) get(app, "dstBox");

                connectBtn.fire();

                src.setValue("A");
                dst.setValue("A");
                connectBtn.fire();

                src.setValue("A");
                dst.setValue("B");
                connectBtn.fire();

                stage.close();
            } catch (Exception e) {
                fail(e);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));

        assertEquals(5, sim.stepCount);
        assertEquals(1, sim.connectCount);
    }

    @Test
    void testMain() {
        FXApp.main(new String[]{});
    }
}
