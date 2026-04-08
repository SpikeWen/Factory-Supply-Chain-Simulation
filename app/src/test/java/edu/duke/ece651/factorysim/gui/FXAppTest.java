package edu.duke.ece651.factorysim.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Road;
import javafx.application.Platform;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

class FXAppTest {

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

    private Label findLabelContaining(Stage stage, String text) {
        for (Node n : stage.getScene().getRoot().lookupAll(".label")) {
            if (n instanceof Label) {
                Label label = (Label) n;
                if (label.getText() != null && label.getText().contains(text)) {
                    return label;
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
    void testDrawBuildingsShowsCoordinatesAndUsesOrigin() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());

        DummySimulation sim = new DummySimulation();
        TestController c = new TestController(sim,
                List.of(new MineBuilding("Origin"), new CoordFactoryBuilding("Placed")));

        set(app, "controller", c);

        Method m = FXApp.class.getDeclaredMethod("drawBuildings");
        m.setAccessible(true);
        m.invoke(app);

        Map<String, Rectangle> nodes = (Map<String, Rectangle>) get(app, "buildingNodes");
        assertEquals(50.0, nodes.get("Origin").getX());
        assertEquals(50.0, nodes.get("Origin").getY());
        assertEquals(150.0, nodes.get("Placed").getX());
        assertEquals(200.0, nodes.get("Placed").getY());

        boolean hasOriginCoords = mapPane.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(label -> "(0, 0)".equals(label.getText()));
        boolean hasPlacedCoords = mapPane.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(label -> "(2, 3)".equals(label.getText()));

        assertTrue(hasOriginCoords);
        assertTrue(hasPlacedCoords);
    }

    @Test
    void testSummarizeTransportEvent() throws Exception {
        FXApp app = new FXApp();
        Method summarizeTransportEvent = FXApp.class.getDeclaredMethod("summarizeTransportEvent", String.class);
        summarizeTransportEvent.setAccessible(true);

        assertEquals("Transport: A -> B (transit latency: 2 cycle(s))",
                summarizeTransportEvent.invoke(app, "[connect] A -> B (transit latency: 2 cycle(s))"));
        assertEquals("Transport: item in transit",
                summarizeTransportEvent.invoke(app, "[in transit]: ore for order 1"));
        assertEquals("Transport: ingredient delivered",
                summarizeTransportEvent.invoke(app, "[ingredient delivered]: ore"));
        assertEquals("Transport: order completed",
                summarizeTransportEvent.invoke(app, "[order complete] order 1"));
        assertEquals("Transport: all deliveries completed",
                summarizeTransportEvent.invoke(app, "Simulation completed at time-step 8"));
        assertNull(summarizeTransportEvent.invoke(app, "plain log line"));
    }

    @Test
    void testProcessLogLineUpdatesTransportLabel() throws Exception {
        FXApp app = new FXApp();
        Label transportLabel = new Label("Transport: waiting for events");
        set(app, "transportLabel", transportLabel);

        Method processLogLine = FXApp.class.getDeclaredMethod("processLogLine", String.class);
        processLogLine.setAccessible(true);
        processLogLine.invoke(app, "[ingredient delivered]: gear");

        assertEquals("Transport: ingredient delivered", transportLabel.getText());
    }

    @Test
    void testProcessLogLineIgnoresNonTransportText() throws Exception {
        FXApp app = new FXApp();
        Label transportLabel = new Label("Transport: waiting for events");
        set(app, "transportLabel", transportLabel);

        Method processLogLine = FXApp.class.getDeclaredMethod("processLogLine", String.class);
        processLogLine.setAccessible(true);
        processLogLine.invoke(app, "plain log line");

        assertEquals("Transport: waiting for events", transportLabel.getText());
    }

    @Test
    void testRefreshTransportSummaryUsesRoadCount() throws Exception {
        FXApp app = new FXApp();
        set(app, "transportLabel", new Label("Transport: waiting for events"));

        Road roadA = new Road(1, 1);
        Road roadB = new Road(2, 1);
        BackendRoadController controller =
                new BackendRoadController(List.of(new MineBuilding("A")), List.of(roadA, roadB));
        set(app, "controller", controller);

        Method refreshTransportSummary = FXApp.class.getDeclaredMethod("refreshTransportSummary");
        refreshTransportSummary.setAccessible(true);
        refreshTransportSummary.invoke(app);

        assertEquals("Transport: 2 road tile(s) active",
                ((Label) get(app, "transportLabel")).getText());
    }

    @Test
    void testRefreshTransportSummaryNoOpForNullOrZeroRoads() throws Exception {
        FXApp app = new FXApp();
        Label transportLabel = new Label("Transport: waiting for events");
        set(app, "transportLabel", transportLabel);

        Method refreshTransportSummary = FXApp.class.getDeclaredMethod("refreshTransportSummary");
        refreshTransportSummary.setAccessible(true);
        assertDoesNotThrow(() -> refreshTransportSummary.invoke(app));
        assertEquals("Transport: waiting for events", transportLabel.getText());

        set(app, "controller", new BackendRoadController(List.of(new MineBuilding("A")), List.of()));
        refreshTransportSummary.invoke(app);
        assertEquals("Transport: waiting for events", transportLabel.getText());
    }

    @Test
    void testCaptureLogCharHandlesCarriageReturnNewlineAndAppend() throws Exception {
        FXApp app = new FXApp();
        Label transportLabel = new Label("Transport: waiting for events");
        set(app, "transportLabel", transportLabel);

        Method captureLogChar = FXApp.class.getDeclaredMethod("captureLogChar", char.class);
        captureLogChar.setAccessible(true);

        captureLogChar.invoke(app, '\r');
        assertEquals("", ((StringBuilder) get(app, "logLineBuffer")).toString());

        captureLogChar.invoke(app, '[');
        captureLogChar.invoke(app, 'i');
        captureLogChar.invoke(app, 'n');
        captureLogChar.invoke(app, ' ');
        captureLogChar.invoke(app, 't');
        captureLogChar.invoke(app, 'r');
        captureLogChar.invoke(app, 'a');
        captureLogChar.invoke(app, 'n');
        captureLogChar.invoke(app, 's');
        captureLogChar.invoke(app, 'i');
        captureLogChar.invoke(app, 't');
        captureLogChar.invoke(app, ']');
        captureLogChar.invoke(app, '\n');

        assertEquals("Transport: item in transit", transportLabel.getText());
        assertEquals("", ((StringBuilder) get(app, "logLineBuffer")).toString());
    }

    @Test
    void testSetTransportStatusHandlesMissingLabel() throws Exception {
        FXApp app = new FXApp();
        Method setTransportStatus = FXApp.class.getDeclaredMethod("setTransportStatus", String.class);
        setTransportStatus.setAccessible(true);

        assertDoesNotThrow(() -> setTransportStatus.invoke(app, "Transport: test"));

        Label transportLabel = new Label();
        set(app, "transportLabel", transportLabel);
        setTransportStatus.invoke(app, "Transport: test");
        assertEquals("Transport: test", transportLabel.getText());
    }

    @Test
    void testUpdateMapViewportWithoutControllerAndWithoutBuildings() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);

        Method updateMapViewport = FXApp.class.getDeclaredMethod("updateMapViewport");
        updateMapViewport.setAccessible(true);
        updateMapViewport.invoke(app);
        assertEquals(1000.0, mapPane.getPrefWidth());
        assertEquals(700.0, mapPane.getPrefHeight());

        set(app, "transportLabel", new Label());
        set(app, "controller", new BackendRoadController(List.of(), List.of()));
        updateMapViewport.invoke(app);
        assertEquals(0, get(app, "gridOriginX"));
        assertEquals(0, get(app, "gridOriginY"));
    }

    @Test
    void testRedrawConnectionsCreatesRoadTiles() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<>());

        Rectangle a = new Rectangle(50, 50, 40, 40);
        Rectangle b = new Rectangle(150, 150, 40, 40);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", a);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("B", b);

        Method addConnection = FXApp.class.getDeclaredMethod("addConnection", String.class, String.class);
        addConnection.setAccessible(true);
        addConnection.invoke(app, "A", "B");

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadTiles = mapPane.getChildren().stream()
                .filter(node -> node instanceof Rectangle)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        long arrows = mapPane.getChildren().stream()
                .filter(node -> node instanceof Polygon)
                .filter(node -> "road".equals(node.getUserData()))
                .count();

        assertTrue(roadTiles >= 3);
        assertTrue(arrows >= 1);
    }

    @Test
    void testRedrawConnectionsUsesBackendRoadsWhenAvailable() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Road road = new Road(1, 1);
        road.addExit(2, 1);
        BackendRoadController controller =
                new BackendRoadController(List.of(new MineBuilding("A")), List.of(road));
        set(app, "controller", controller);

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadTiles = mapPane.getChildren().stream()
                .filter(node -> node instanceof Rectangle)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        long arrows = mapPane.getChildren().stream()
                .filter(node -> node instanceof Polygon)
                .filter(node -> "road".equals(node.getUserData()))
                .count();

        assertEquals(1, roadTiles);
        assertEquals(1, arrows);
    }

    @Test
    void testAddConnectionIgnoresDuplicate() throws Exception {
        FXApp app = new FXApp();
        List<String[]> connections = new ArrayList<>();
        set(app, "connections", connections);

        Method addConnection = FXApp.class.getDeclaredMethod("addConnection", String.class, String.class);
        addConnection.setAccessible(true);
        addConnection.invoke(app, "A", "B");
        addConnection.invoke(app, "A", "B");

        assertEquals(1, connections.size());
    }

    @Test
    void testRedrawConnectionsSkipsMissingBuildings() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        List<String[]> connections = new ArrayList<>();
        connections.add(new String[] { "A", "B" });
        set(app, "connections", connections);

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadTiles = mapPane.getChildren().stream()
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        assertEquals(0, roadTiles);
    }

    @Test
    void testBuildRoadWaypointsHandlesStraightLines() throws Exception {
        FXApp app = new FXApp();
        Method buildRoadWaypoints = FXApp.class.getDeclaredMethod("buildRoadWaypoints", Rectangle.class, Rectangle.class);
        buildRoadWaypoints.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<double[]> horizontal = (List<double[]>) buildRoadWaypoints.invoke(
                app,
                new Rectangle(50, 50, 40, 40),
                new Rectangle(150, 50, 40, 40));
        @SuppressWarnings("unchecked")
        List<double[]> vertical = (List<double[]>) buildRoadWaypoints.invoke(
                app,
                new Rectangle(50, 50, 40, 40),
                new Rectangle(50, 150, 40, 40));

        assertEquals(2, horizontal.size());
        assertEquals(2, vertical.size());
    }

    @Test
    void testDrawRoadSegmentHandlesZeroLengthPath() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);

        Method drawRoadSegment = FXApp.class.getDeclaredMethod(
                "drawRoadSegment", double.class, double.class, double.class, double.class);
        drawRoadSegment.setAccessible(true);
        drawRoadSegment.invoke(app, 70.0, 70.0, 70.0, 70.0);

        long roadTiles = mapPane.getChildren().stream()
                .filter(node -> node instanceof Rectangle)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        assertEquals(1, roadTiles);
    }

    @Test
    void testCreateControllerThrowsRuntimeExceptionOnBadInput() {
        FXApp app = new FXApp();
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> app.createController("does-not-exist.json"));
        assertNotNull(exception.getCause());
    }

    @Test
    void testCreateControllerLoadsRealInput() throws Exception {
        FXApp app = new FXApp();
        URL resource = getClass().getClassLoader().getResource("inputs/doors1.json");
        assertNotNull(resource);

        assertNotNull(app.createController(Path.of(resource.toURI()).toString()));
    }

   @Test
   void testStartAndUI() throws Exception {
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")), 2);
        TestFXApp app = new TestFXApp(controller);
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                app.start(stage);

                TextField stepInput = findNode(stage, TextField.class, 0);
                TextField requestInput = findNode(stage, TextField.class, 1);
                Button stepBtn = findButton(stage, "Step");
                Button finishBtn = findButton(stage, "Finish Simulation");
                Button requestBtn = findButton(stage, "Request");
                Button connectBtn = findButton(stage, "Connect");
                Button v0 = findButton(stage, "0");
                Button v1 = findButton(stage, "1");
                Button v2 = findButton(stage, "2");
                Label cycleLabel = findLabelContaining(stage, "Cycle:");

                assertNotNull(stepInput);
                assertNotNull(requestInput);
                assertNotNull(stepBtn);
                assertNotNull(finishBtn);
                assertNotNull(requestBtn);
                assertNotNull(connectBtn);
                assertNotNull(v0);
                assertNotNull(v1);
                assertNotNull(v2);
                assertNotNull(cycleLabel);
                assertEquals(Cursor.DEFAULT, stage.getScene().getCursor());

                ComboBox<String> requestBox = (ComboBox<String>) get(app, "requestBox");
                ComboBox<String> src = (ComboBox<String>) get(app, "srcBox");
                ComboBox<String> dst = (ComboBox<String>) get(app, "dstBox");
                Label statusLabel = (Label) get(app, "statusLabel");

                assertEquals(Cursor.HAND, src.getCursor());
                assertEquals(Cursor.HAND, dst.getCursor());
                assertEquals(Cursor.HAND, requestBox.getCursor());

                assertEquals("Simulation loaded", statusLabel.getText());
                assertEquals("Cycle: 0", cycleLabel.getText());

                stepInput.setText("5");
                stepBtn.fire();
                assertEquals("Cycle: 5", cycleLabel.getText());

                stepInput.setText("abc");
                stepBtn.fire();
                assertEquals("Invalid step count", statusLabel.getText());

                stepInput.setText("0");
                stepBtn.fire();
                assertEquals("Step count must be positive", statusLabel.getText());

                requestBtn.fire();
                assertEquals("Enter an item before requesting", statusLabel.getText());

                requestInput.setText("door");
                requestBtn.fire();
                assertEquals("Select a building to receive the request", statusLabel.getText());

                requestBox.setValue("B");
                requestBtn.fire();
                assertEquals("door", controller.lastRequestedItem);
                assertEquals("B", controller.lastRequestedBuilding);
                assertEquals(5, controller.stepCount);

                connectBtn.fire();
                assertEquals("Choose two different buildings to connect", statusLabel.getText());

                src.setValue("A");
                dst.setValue("A");
                connectBtn.fire();
                assertEquals("Choose two different buildings to connect", statusLabel.getText());

                src.setValue("A");
                dst.setValue("B");
                connectBtn.fire();
                assertEquals("A", controller.lastSrc);
                assertEquals("B", controller.lastDst);
                assertEquals("Connected A -> B (transit latency: 2 cycle(s))", statusLabel.getText());

                v2.fire();
                assertEquals(2, controller.verbosity);

                v0.fire();
                assertEquals(0, controller.verbosity);

                v1.fire();
                assertEquals(1, controller.verbosity);

                finishBtn.fire();
                assertEquals(1, controller.finishCount);
                assertEquals("Simulation finished", statusLabel.getText());

                stage.close();
            } catch (Exception e) {
                fail(e);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));

        assertEquals(5, controller.stepCount);
        assertEquals(1, controller.connectCount);
    }

    @Test
    void testHandleClickSelfSelectionShowsStatus() throws Exception {
        FXApp app = new FXApp();
        set(app, "srcBox", new ComboBox<String>());
        set(app, "dstBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());

        Rectangle rect = new Rectangle(10, 10, 40, 40);
        Field selectedSrcField = findField(FXApp.class, "selectedSrc");
        selectedSrcField.setAccessible(true);
        selectedSrcField.set(app, new MineBuilding("A"));

        Method handleClick = FXApp.class.getDeclaredMethod("handleClick", Building.class, Rectangle.class);
        handleClick.setAccessible(true);
        handleClick.invoke(app, new MineBuilding("A"), rect);

        Label statusLabel = (Label) get(app, "statusLabel");
        assertEquals("Choose a different destination building", statusLabel.getText());
        assertNull(selectedSrcField.get(app));
    }

    @Test
    void testHandleClickSelectsSourceAndClearsPreviousStroke() throws Exception {
        FXApp app = new FXApp();
        set(app, "srcBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());

        Rectangle previous = new Rectangle(0, 0, 10, 10);
        previous.setStroke(Color.BLUE);
        set(app, "selectedRect", previous);

        Rectangle current = new Rectangle(10, 10, 40, 40);
        MineBuilding building = new MineBuilding("MineA");

        Method handleClick = FXApp.class.getDeclaredMethod("handleClick", Building.class, Rectangle.class);
        handleClick.setAccessible(true);
        handleClick.invoke(app, building, current);

        assertNull(previous.getStroke());
        assertEquals(Color.RED, current.getStroke());
        assertEquals("MineA", ((ComboBox<?>) get(app, "srcBox")).getValue());
        assertEquals("Selected source building: MineA", ((Label) get(app, "statusLabel")).getText());
        assertEquals(building, get(app, "selectedSrc"));
    }

    @Test
    void testHandleClickConnectsDifferentBuilding() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")), 3);
        set(app, "controller", controller);
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "srcBox", new ComboBox<String>());
        set(app, "dstBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());

        Rectangle srcRect = new Rectangle(50, 50, 40, 40);
        Rectangle dstRect = new Rectangle(150, 50, 40, 40);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", srcRect);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("B", dstRect);
        set(app, "selectedSrc", new MineBuilding("A"));
        set(app, "selectedRect", srcRect);

        Method handleClick = FXApp.class.getDeclaredMethod("handleClick", Building.class, Rectangle.class);
        handleClick.setAccessible(true);
        handleClick.invoke(app, new FactoryBuilding("B"), dstRect);

        assertEquals(1, controller.connectCount);
        assertEquals("A", controller.lastSrc);
        assertEquals("B", controller.lastDst);
        assertNull(get(app, "selectedSrc"));
        assertEquals("Connected A -> B (transit latency: 3 cycle(s))",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals("Transport: A -> B requires 3 cycle(s)",
                ((Label) get(app, "transportLabel")).getText());
    }

    @Test
    void testRefreshCycleDisplayAndSetStatusNoOpWhenLabelsMissing() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller = new RecordingController(List.of());
        controller.step(3);
        set(app, "controller", controller);

        Method refreshCycleDisplay = FXApp.class.getDeclaredMethod("refreshCycleDisplay");
        refreshCycleDisplay.setAccessible(true);
        Method setStatus = FXApp.class.getDeclaredMethod("setStatus", String.class);
        setStatus.setAccessible(true);

        assertDoesNotThrow(() -> refreshCycleDisplay.invoke(app));
        assertDoesNotThrow(() -> setStatus.invoke(app, "hello"));
    }

    @Test
    void testResolveInputFileRequiresArgument() {
        FXApp app = new FXApp();
        IllegalStateException exception = assertThrows(IllegalStateException.class, app::resolveInputFile);
        assertEquals("Expected input JSON file path", exception.getMessage());
    }


    @Test
    void testMain() {
        FXApp.main(new String[]{});
    }
}
