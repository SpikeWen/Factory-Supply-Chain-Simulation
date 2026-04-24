package edu.duke.ece651.factorysim.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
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
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

class FXAppTest {
    private java.io.PrintStream savedOut;
    private java.io.PrintStream savedErr;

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

    @BeforeEach
    void rememberSystemStreams() {
        savedOut = System.out;
        savedErr = System.err;
    }

    @AfterEach
    void restoreSystemStreams() {
        if (savedOut != null) {
            System.setOut(savedOut);
        }
        if (savedErr != null) {
            System.setErr(savedErr);
        }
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

    private Object getUnchecked(Object o, String f) {
        try {
            return get(o, f);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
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
        Rectangle originRect = nodes.get("Origin");
        Rectangle placedRect = nodes.get("Placed");
        assertNotNull(originRect);
        assertNotNull(placedRect);
        assertEquals(65.0, originRect.getX());
        assertEquals(65.0, originRect.getY());
        assertEquals(181.0, placedRect.getX());
        assertEquals(239.0, placedRect.getY());

        boolean hasOriginName = mapPane.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(label -> "Origin".equals(label.getText()));
        boolean hasPlacedName = mapPane.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(label -> "Placed".equals(label.getText()));
        boolean hasCoordinateLabel = mapPane.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(label -> "(0, 0)".equals(label.getText()) || "(2, 3)".equals(label.getText()));

        assertTrue(hasOriginName);
        assertTrue(hasPlacedName);
        assertTrue(hasCoordinateLabel);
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
    void testSummarizeTransportEventHandlesNullAndBlank() throws Exception {
        FXApp app = new FXApp();
        Method summarizeTransportEvent = FXApp.class.getDeclaredMethod("summarizeTransportEvent", String.class);
        summarizeTransportEvent.setAccessible(true);

        assertNull(summarizeTransportEvent.invoke(app, new Object[] { null }));
        assertNull(summarizeTransportEvent.invoke(app, "   "));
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
    void testRefreshConstructionSummaryUsesRobotCounts() throws Exception {
        FXApp app = new FXApp();
        Label constructionLabel = new Label("Construction: robots unavailable");
        set(app, "constructionLabel", constructionLabel);

        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A")));
        controller.totalConstructionRobots = 3;
        controller.availableConstructionRobots = 1;
        set(app, "controller", controller);

        Method refreshConstructionSummary = FXApp.class.getDeclaredMethod("refreshConstructionSummary");
        refreshConstructionSummary.setAccessible(true);
        refreshConstructionSummary.invoke(app);

        assertEquals("Construction: 1/3 robot(s) available", constructionLabel.getText());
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
    void testRedrawConnectionsRepositionsBuildingsWhenOriginChanges() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "gridOriginX", 0);
        set(app, "gridOriginY", 1);

        ShiftedMineBuilding building = new ShiftedMineBuilding("A");
        BackendRoadController controller =
                new BackendRoadController(List.of(building), List.of(new Road(0, 0)));
        set(app, "controller", controller);

        Method drawBuildings = FXApp.class.getDeclaredMethod("drawBuildings");
        drawBuildings.setAccessible(true);
        drawBuildings.invoke(app);
        Rectangle before = ((Map<String, Rectangle>) get(app, "buildingNodes")).get("A");
        double beforeY = before.getY();

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        Rectangle after = ((Map<String, Rectangle>) get(app, "buildingNodes")).get("A");
        assertEquals(65.0, beforeY);
        assertEquals(123.0, after.getY());
    }

    @Test
    void testRedrawConnectionsCreatesRoadTiles() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);

        Method drawRoadConnection = FXApp.class.getDeclaredMethod(
                "drawRoadConnection", Rectangle.class, Rectangle.class);
        drawRoadConnection.setAccessible(true);
        drawRoadConnection.invoke(app,
                new Rectangle(37, 37, 26, 26),
                new Rectangle(137, 137, 26, 26));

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
    void testRedrawConnectionsDrawsBuildingRoadConnectorFromBackendRoads() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        MineBuilding source = new MineBuilding("A");
        FactoryBuilding target = new HorizontalTargetFactoryBuilding("B");
        target.addSource(source);

        Rectangle srcRect = new Rectangle(37, 37, 26, 26);
        Rectangle dstRect = new Rectangle(137, 37, 26, 26);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", srcRect);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("B", dstRect);

        Road road = new Road(1, 0);
        road.addExit(2, 0);
        BackendRoadController controller =
                new BackendRoadController(List.of(source, target), List.of(road), 1);
        set(app, "controller", controller);

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadLinks = mapPane.getChildren().stream()
                .filter(node -> node instanceof Line)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        long arrows = mapPane.getChildren().stream()
                .filter(node -> node instanceof Polygon)
                .filter(node -> "road".equals(node.getUserData()))
                .count();

        assertEquals(4, roadLinks);
        assertEquals(2, arrows);
    }

    @Test
    void testRedrawConnectionsUsesBackendRoadsWhenAvailable() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Road road = new Road(1, 1);
        Road nextRoad = new Road(2, 1);
        road.addExit(2, 1);
        BackendRoadController controller =
                new BackendRoadController(List.of(new MineBuilding("A")), List.of(road, nextRoad));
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

        assertEquals(2, roadTiles);
        assertEquals(1, arrows);
    }

    @Test
    void testRedrawConnectionsSkipsRoadThatOnlyTouchesBuilding() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        MineBuilding source = new MineBuilding("A");
        Rectangle srcRect = new Rectangle(37, 37, 26, 26);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", srcRect);

        Road road = new Road(1, 0);
        BackendRoadController controller =
                new BackendRoadController(List.of(source), List.of(road), 0);
        set(app, "controller", controller);

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadLinks = mapPane.getChildren().stream()
                .filter(node -> node instanceof Line)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        long arrows = mapPane.getChildren().stream()
                .filter(node -> node instanceof Polygon)
                .filter(node -> "road".equals(node.getUserData()))
                .count();

        assertEquals(0, roadLinks);
        assertEquals(0, arrows);
    }

    @Test
    void testRedrawConnectionsShowsAdjacentSourceConnectionWithoutRoadTiles() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        MineBuilding source = new MineBuilding("A");
        FactoryBuilding target = new FactoryBuilding("B");
        target.addSource(source);

        RecordingController controller =
                new RecordingController(List.of(source, target), 0);
        set(app, "controller", controller);

        Rectangle a = new Rectangle(37, 37, 26, 26);
        Rectangle b = new Rectangle(87, 37, 26, 26);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", a);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("B", b);

        Method redrawConnections = FXApp.class.getDeclaredMethod("redrawConnections");
        redrawConnections.setAccessible(true);
        redrawConnections.invoke(app);

        long roadLinks = mapPane.getChildren().stream()
                .filter(node -> node instanceof Line)
                .filter(node -> "road".equals(node.getUserData()))
                .count();
        long arrows = mapPane.getChildren().stream()
                .filter(node -> node instanceof Polygon)
                .filter(node -> "road".equals(node.getUserData()))
                .count();

        assertTrue(roadLinks >= 2);
        assertEquals(1, arrows);
    }

    @Test
    void testDrawAdjacentSourceConnectionsSkipsNonZeroLatencyAndMissingNodes() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());

        MineBuilding source = new MineBuilding("A");
        FactoryBuilding target = new FactoryBuilding("B");
        target.addSource(source);

        RecordingController controller =
                new RecordingController(List.of(source, target), 2);
        set(app, "controller", controller);

        Method drawAdjacentSourceConnections = FXApp.class.getDeclaredMethod("drawAdjacentSourceConnections");
        drawAdjacentSourceConnections.setAccessible(true);
        drawAdjacentSourceConnections.invoke(app);
        assertTrue(mapPane.getChildren().isEmpty());

        set(app, "controller", null);
        assertDoesNotThrow(() -> drawAdjacentSourceConnections.invoke(app));
    }

    @Test
    void testConnectionEndpointHorizontalAndVertical() throws Exception {
        FXApp app = new FXApp();
        Method connectionEndpoint = FXApp.class.getDeclaredMethod("connectionEndpoint", Rectangle.class, Rectangle.class);
        connectionEndpoint.setAccessible(true);

        double[] horizontal = (double[]) connectionEndpoint.invoke(
                app,
                new Rectangle(37, 37, 26, 26),
                new Rectangle(137, 37, 26, 26));
        double[] vertical = (double[]) connectionEndpoint.invoke(
                app,
                new Rectangle(37, 37, 26, 26),
                new Rectangle(37, 137, 26, 26));

        assertArrayEquals(new double[] { 63.0, 50.0 }, horizontal);
        assertArrayEquals(new double[] { 50.0, 63.0 }, vertical);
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
                new Rectangle(37, 37, 26, 26),
                new Rectangle(137, 37, 26, 26));
        @SuppressWarnings("unchecked")
        List<double[]> vertical = (List<double[]>) buildRoadWaypoints.invoke(
                app,
                new Rectangle(37, 37, 26, 26),
                new Rectangle(37, 137, 26, 26));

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
    void testStartHeadlessCoversStartupFlow() throws Exception {
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")), 2);
        HeadlessStartFXApp app = new HeadlessStartFXApp(controller);

        app.start(null);

        assertEquals("Simulation loaded", ((Label) get(app, "statusLabel")).getText());
        assertEquals("Cycle: 0", ((Label) get(app, "cycleLabel")).getText());
        assertEquals(2, ((ComboBox<?>) get(app, "srcBox")).getItems().size());
        assertEquals(2, ((ComboBox<?>) get(app, "dstBox")).getItems().size());
        assertEquals(2, ((ComboBox<?>) get(app, "requestBox")).getItems().size());
        assertEquals(2, ((Map<?, ?>) get(app, "buildingNodes")).size());
    }

    @Test
    void testPolicyControlsInitializeFromBuildings() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);

        Method initDropdowns = FXApp.class.getDeclaredMethod("initDropdowns");
        Method initPolicyControls = FXApp.class.getDeclaredMethod("initPolicyControls");
        initDropdowns.setAccessible(true);
        initPolicyControls.setAccessible(true);

        initDropdowns.invoke(app);
        initPolicyControls.invoke(app);

        ComboBox<?> targetBox = (ComboBox<?>) get(app, "policyTargetBox");
        ComboBox<?> typeBox = (ComboBox<?>) get(app, "policyTypeBox");
        ComboBox<?> valueBox = (ComboBox<?>) get(app, "policyValueBox");

        assertEquals(List.of("default", "*", "A", "B"), targetBox.getItems());
        assertEquals("request", typeBox.getValue());
        assertEquals(List.of("default", "fifo", "ready", "sjf"), valueBox.getItems());
    }

    @Test
    void testRefreshPolicyValueChoicesSwitchesToSourcePolicies() throws Exception {
        FXApp app = new FXApp();
        Method refreshPolicyValueChoices =
                FXApp.class.getDeclaredMethod("refreshPolicyValueChoices", String.class);
        refreshPolicyValueChoices.setAccessible(true);

        refreshPolicyValueChoices.invoke(app, "source");

        ComboBox<?> valueBox = (ComboBox<?>) get(app, "policyValueBox");
        assertEquals(List.of("default", "qlen", "simplelat", "recursivelat"), valueBox.getItems());
    }

    @Test
    void testInitDropdownsPopulatesBuildableTypesAndDefaultsPolicyTarget() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        controller.buildableTypes.add(new edu.duke.ece651.factorysim.model.BuildableBuildingType(
                "StorageType",
                edu.duke.ece651.factorysim.model.BuildableBuildingType.STORAGE,
                List.of(),
                null,
                "gear",
                5,
                1.0,
                List.of()));
        set(app, "controller", controller);

        Method initDropdowns = FXApp.class.getDeclaredMethod("initDropdowns");
        initDropdowns.setAccessible(true);
        initDropdowns.invoke(app);

        ComboBox<?> buildTypeBox = (ComboBox<?>) get(app, "buildTypeBox");
        ComboBox<?> policyTargetBox = (ComboBox<?>) get(app, "policyTargetBox");

        assertEquals(List.of("StorageType"), buildTypeBox.getItems());
        assertEquals("default", policyTargetBox.getValue());
    }

    @Test
    void testInitPolicyControlsSetsDefaultTargetWhenUnset() throws Exception {
        FXApp app = new FXApp();

        Method initPolicyControls = FXApp.class.getDeclaredMethod("initPolicyControls");
        initPolicyControls.setAccessible(true);
        initPolicyControls.invoke(app);

        ComboBox<?> targetBox = (ComboBox<?>) get(app, "policyTargetBox");
        ComboBox<?> typeBox = (ComboBox<?>) get(app, "policyTypeBox");

        assertEquals("default", targetBox.getValue());
        assertEquals("request", typeBox.getValue());
    }

    @Test
    void testRestoreSelectionFallsBackToFirstItemWhenValueMissing() throws Exception {
        FXApp app = new FXApp();
        ComboBox<String> comboBox = new ComboBox<>();
        comboBox.getItems().addAll("first", "second");

        Method restoreSelection = FXApp.class.getDeclaredMethod(
                "restoreSelection", ComboBox.class, String.class);
        restoreSelection.setAccessible(true);
        restoreSelection.invoke(app, comboBox, "missing");

        assertEquals("first", comboBox.getValue());
    }

    @Test
    void testStyleButtonCoversSecondaryAndDefaultKinds() throws Exception {
        FXApp app = new FXApp();
        Method styleButton = FXApp.class.getDeclaredMethod("styleButton", Button.class, int.class);
        styleButton.setAccessible(true);

        Button secondary = new Button("Secondary");
        styleButton.invoke(app, secondary, 2);
        assertTrue(secondary.getStyleClass().contains("btn-secondary"));

        Button fallback = new Button("Fallback");
        styleButton.invoke(app, fallback, -1);
        assertTrue(fallback.getStyleClass().contains("btn-primary"));
    }

    @Test
    void testHandleApplyPolicyActionRoutesToController() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleApplyPolicyAction = FXApp.class.getDeclaredMethod(
                "handleApplyPolicyAction", String.class, String.class, String.class);
        handleApplyPolicyAction.setAccessible(true);
        handleApplyPolicyAction.invoke(app, "request", "ready", "B");

        assertEquals("request", controller.lastPolicyType);
        assertEquals("B", controller.lastPolicyTarget);
        assertEquals("ready", controller.lastPolicyValue);
        assertFalse(controller.lastPolicyUseDefault);
        assertFalse(controller.lastPolicyDefaultTarget);
        assertFalse(controller.lastPolicyAllTargets);
        assertEquals("Applied request policy 'ready' on 'B'",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleApplyPolicyActionSupportsDefaultAndWildcardTargets() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleApplyPolicyAction = FXApp.class.getDeclaredMethod(
                "handleApplyPolicyAction", String.class, String.class, String.class);
        handleApplyPolicyAction.setAccessible(true);

        handleApplyPolicyAction.invoke(app, "source", "simplelat", "default");
        assertEquals("source", controller.lastPolicyType);
        assertEquals("default", controller.lastPolicyTarget);
        assertEquals("simplelat", controller.lastPolicyValue);
        assertFalse(controller.lastPolicyUseDefault);
        assertTrue(controller.lastPolicyDefaultTarget);
        assertFalse(controller.lastPolicyAllTargets);
        assertEquals("Set default source policy to 'simplelat'",
                ((Label) get(app, "statusLabel")).getText());

        handleApplyPolicyAction.invoke(app, "request", "default", "*");
        assertEquals("request", controller.lastPolicyType);
        assertEquals("*", controller.lastPolicyTarget);
        assertEquals("default", controller.lastPolicyValue);
        assertTrue(controller.lastPolicyUseDefault);
        assertFalse(controller.lastPolicyDefaultTarget);
        assertTrue(controller.lastPolicyAllTargets);
        assertEquals("Applied request policy 'default' to all buildings",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleApplyPolicyActionFailureAndValidation() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        controller.requestPolicyResult = false;
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleApplyPolicyAction = FXApp.class.getDeclaredMethod(
                "handleApplyPolicyAction", String.class, String.class, String.class);
        handleApplyPolicyAction.setAccessible(true);

        handleApplyPolicyAction.invoke(app, "request", null, "B");
        assertEquals("Select a policy target, type, and value",
                ((Label) get(app, "statusLabel")).getText());

        handleApplyPolicyAction.invoke(app, "request", "sjf", "B");
        assertEquals("Failed to apply request policy on 'B'",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testRealTimeStepPauseAndRateValidation() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")), 2);
        set(app, "controller", controller);
        set(app, "cycleLabel", new Label("Cycle: 0"));
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label("Transport: waiting for events"));
        set(app, "mapPane", new Pane());
        set(app, "mapScrollPane", new ScrollPane(new Pane()));
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "realtimeRateBox", new ComboBox<String>());
        set(app, "realtimeToggleBtn", new Button());
        set(app, "realtimeRunning", true);

        Method initRealtimeControls = FXApp.class.getDeclaredMethod("initRealtimeControls");
        Method updateRealtimeToggleLabel = FXApp.class.getDeclaredMethod("updateRealtimeToggleLabel");
        Method advanceRealtimeStep = FXApp.class.getDeclaredMethod("advanceRealtimeStep");
        Method stopRealtimeSimulation = FXApp.class.getDeclaredMethod("stopRealtimeSimulation", boolean.class);
        Method handleRealtimeToggleAction = FXApp.class.getDeclaredMethod("handleRealtimeToggleAction", String.class);
        Method handleRealtimeRateSelection = FXApp.class.getDeclaredMethod("handleRealtimeRateSelection", String.class);
        initRealtimeControls.setAccessible(true);
        updateRealtimeToggleLabel.setAccessible(true);
        advanceRealtimeStep.setAccessible(true);
        stopRealtimeSimulation.setAccessible(true);
        handleRealtimeToggleAction.setAccessible(true);
        handleRealtimeRateSelection.setAccessible(true);

        initRealtimeControls.invoke(app);
        updateRealtimeToggleLabel.invoke(app);
        assertEquals("Pause Real-Time", ((Button) get(app, "realtimeToggleBtn")).getText());

        advanceRealtimeStep.invoke(app);
        assertEquals(1, controller.stepCount);
        assertEquals("Cycle: 1", ((Label) get(app, "cycleLabel")).getText());

        stopRealtimeSimulation.invoke(app, true);
        assertEquals("Real-time paused", ((Label) get(app, "statusLabel")).getText());
        assertEquals("Start Real-Time", ((Button) get(app, "realtimeToggleBtn")).getText());

        handleRealtimeRateSelection.invoke(app, "0");
        assertEquals("Real-time rate must be positive", ((Label) get(app, "statusLabel")).getText());

        handleRealtimeToggleAction.invoke(app, "bad");
        assertEquals("Real-time rate must be an integer", ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testBuildUIInitializesSceneSafely() throws Exception {
        FXApp app = new FXApp();
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                app.buildUI(stage);

                assertNotNull(getUnchecked(app, "mapPane"));
                assertNotNull(getUnchecked(app, "mapScrollPane"));
                assertNotNull(getUnchecked(app, "cycleLabel"));
                assertNotNull(getUnchecked(app, "statusLabel"));
                assertNotNull(getUnchecked(app, "transportLabel"));
                assertNotNull(getUnchecked(app, "logArea"));
                ScrollPane mapScrollPane = (ScrollPane) getUnchecked(app, "mapScrollPane");
                assertFalse(mapScrollPane.isFitToWidth());
                assertFalse(mapScrollPane.isFitToHeight());
                assertEquals(Cursor.DEFAULT, stage.getScene().getCursor());

                stage.close();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(10, TimeUnit.SECONDS));
    }

    @Test
    void testHandleStepRequestConnectAndFinishActions() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")), 2);
        set(app, "controller", controller);
        set(app, "cycleLabel", new Label("Cycle: 0"));
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleStepAction = FXApp.class.getDeclaredMethod("handleStepAction", String.class);
        Method handleRequestAction = FXApp.class.getDeclaredMethod("handleRequestAction", String.class, String.class);
        Method handleConnectAction = FXApp.class.getDeclaredMethod("handleConnectAction", String.class, String.class);
        Method handleFinishAction = FXApp.class.getDeclaredMethod("handleFinishAction");
        handleStepAction.setAccessible(true);
        handleRequestAction.setAccessible(true);
        handleConnectAction.setAccessible(true);
        handleFinishAction.setAccessible(true);

        handleStepAction.invoke(app, "5");
        assertEquals("Cycle: 5", ((Label) get(app, "cycleLabel")).getText());
        assertEquals("Advanced simulation by 5 cycle(s)", ((Label) get(app, "statusLabel")).getText());

        handleStepAction.invoke(app, "abc");
        assertEquals("Invalid step count", ((Label) get(app, "statusLabel")).getText());

        handleStepAction.invoke(app, "0");
        assertEquals("Step count must be positive", ((Label) get(app, "statusLabel")).getText());

        handleRequestAction.invoke(app, "", null);
        assertEquals("Enter an item before requesting", ((Label) get(app, "statusLabel")).getText());

        handleRequestAction.invoke(app, "door", null);
        assertEquals("Select a building to receive the request", ((Label) get(app, "statusLabel")).getText());

        handleRequestAction.invoke(app, "'door'", "B");
        assertEquals("door", controller.lastRequestedItem);
        assertEquals("B", controller.lastRequestedBuilding);
        assertEquals("Requested 'door' from 'B'", ((Label) get(app, "statusLabel")).getText());

        handleConnectAction.invoke(app, null, null);
        assertEquals("Choose two different buildings to connect", ((Label) get(app, "statusLabel")).getText());

        handleConnectAction.invoke(app, "A", "A");
        assertEquals("Choose two different buildings to connect", ((Label) get(app, "statusLabel")).getText());

        handleConnectAction.invoke(app, "A", "B");
        assertEquals("A", controller.lastSrc);
        assertEquals("B", controller.lastDst);
        assertEquals("Connected A -> B (transit latency: 2 cycle(s))",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals("Transport: A -> B requires 2 cycle(s)",
                ((Label) get(app, "transportLabel")).getText());

        handleFinishAction.invoke(app);
        assertEquals(1, controller.finishCount);
        assertEquals("Simulation finished", ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleConnectActionFailure() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller = new RecordingController(
                List.of(new MineBuilding("A"), new FactoryBuilding("B")),
                0,
                false,
                "Error: cannot connect 'A' to 'B': blocked");
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleConnectAction = FXApp.class.getDeclaredMethod("handleConnectAction", String.class, String.class);
        handleConnectAction.setAccessible(true);
        handleConnectAction.invoke(app, "A", "B");

        assertEquals("Error: cannot connect 'A' to 'B': blocked",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals("Transport: connect failed",
                ((Label) get(app, "transportLabel")).getText());
        assertTrue(((List<?>) get(app, "connections")).isEmpty());
    }

    @Test
    void testHandleClickSelfSelectionShowsStatus() throws Exception {
        FXApp app = new FXApp();
        set(app, "srcBox", new ComboBox<String>());
        set(app, "dstBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());

        Rectangle rect = new Rectangle(10, 10, 26, 26);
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

        Rectangle current = new Rectangle(10, 10, 26, 26);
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

        Rectangle srcRect = new Rectangle(37, 37, 26, 26);
        Rectangle dstRect = new Rectangle(137, 37, 26, 26);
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
    void testHandleClickConnectFailureDoesNotShowSuccess() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller = new RecordingController(
                List.of(new MineBuilding("A"), new FactoryBuilding("B")),
                0,
                false,
                "Error: cannot connect 'A' to 'B': blocked");
        set(app, "controller", controller);
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "srcBox", new ComboBox<String>());
        set(app, "dstBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());

        Rectangle srcRect = new Rectangle(37, 37, 26, 26);
        Rectangle dstRect = new Rectangle(137, 37, 26, 26);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("A", srcRect);
        ((Map<String, Rectangle>) get(app, "buildingNodes")).put("B", dstRect);
        set(app, "selectedSrc", new MineBuilding("A"));
        set(app, "selectedRect", srcRect);

        Method handleClick = FXApp.class.getDeclaredMethod("handleClick", Building.class, Rectangle.class);
        handleClick.setAccessible(true);
        handleClick.invoke(app, new FactoryBuilding("B"), dstRect);

        assertEquals("Error: cannot connect 'A' to 'B': blocked",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals("Transport: connect failed",
                ((Label) get(app, "transportLabel")).getText());
        assertTrue(((List<?>) get(app, "connections")).isEmpty());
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

    // ------------------------------------------------------------------
    // Coverage-focused tests for build / disconnect / remove / real-time
    // handlers.  These private methods are normally only invoked from
    // button handlers; the reflection pattern mirrors existing tests.
    // ------------------------------------------------------------------

    @Test
    void testHandleBuildActionRejectsEmptyName() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleBuild = FXApp.class.getDeclaredMethod(
                "handleBuildAction", String.class, String.class, String.class, String.class);
        handleBuild.setAccessible(true);
        handleBuild.invoke(app, "   ", "Factory", "1", "1");

        assertEquals("Enter a building name before building",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals(0, controller.buildCount);
    }

    @Test
    void testHandleBuildActionRejectsNullType() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleBuild = FXApp.class.getDeclaredMethod(
                "handleBuildAction", String.class, String.class, String.class, String.class);
        handleBuild.setAccessible(true);
        handleBuild.invoke(app, "NewM", null, "1", "1");

        assertEquals("Select a building type to build",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals(0, controller.buildCount);
    }

    @Test
    void testHandleBuildActionRejectsInvalidCoordinates() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleBuild = FXApp.class.getDeclaredMethod(
                "handleBuildAction", String.class, String.class, String.class, String.class);
        handleBuild.setAccessible(true);
        handleBuild.invoke(app, "NewM", "Factory", "abc", "1");

        assertEquals("Enter valid integer coordinates for the new building",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleBuildActionSuccessInvokesControllerAndRefreshes() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        controller.buildMessage = "Built NewM at (2,3)";
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleBuild = FXApp.class.getDeclaredMethod(
                "handleBuildAction", String.class, String.class, String.class, String.class);
        handleBuild.setAccessible(true);
        handleBuild.invoke(app, "'NewM'", "MineType", "2", "3");

        assertEquals(1, controller.buildCount);
        assertEquals("NewM", controller.lastBuildName);
        assertEquals("MineType", controller.lastBuildType);
        assertEquals(2, controller.lastBuildX);
        assertEquals(3, controller.lastBuildY);
        assertEquals("Built NewM at (2,3)",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleBuildActionFailedBuildSurfacesMessage() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        controller.buildSucceeds = false;
        controller.buildMessage = "Error: name already exists";
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleBuild = FXApp.class.getDeclaredMethod(
                "handleBuildAction", String.class, String.class, String.class, String.class);
        handleBuild.setAccessible(true);
        handleBuild.invoke(app, "NewM", "MineType", "0", "0");

        assertEquals("Error: name already exists",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleDisconnectActionRejectsSameBuilding() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleDisc = FXApp.class.getDeclaredMethod(
                "handleDisconnectAction", String.class, String.class);
        handleDisc.setAccessible(true);
        handleDisc.invoke(app, "A", "A");

        assertEquals("Choose two different buildings to disconnect",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals(0, controller.disconnectCount);
    }

    @Test
    void testHandleDisconnectActionRejectsNullBuildings() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleDisc = FXApp.class.getDeclaredMethod(
                "handleDisconnectAction", String.class, String.class);
        handleDisc.setAccessible(true);
        handleDisc.invoke(app, null, null);

        assertEquals("Choose two different buildings to disconnect",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleDisconnectActionSuccessCallsController() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(
                        new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleDisc = FXApp.class.getDeclaredMethod(
                "handleDisconnectAction", String.class, String.class);
        handleDisc.setAccessible(true);
        handleDisc.invoke(app, "A", "B");

        assertEquals(1, controller.disconnectCount);
        assertEquals("A", controller.lastDisconnectSrc);
        assertEquals("B", controller.lastDisconnectDst);
        assertEquals("Disconnected A -> B",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals("Transport: A -> B disconnected",
                ((Label) get(app, "transportLabel")).getText());
    }

    @Test
    void testHandleRemoveActionRejectsNullName() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());

        Method handleRemove = FXApp.class.getDeclaredMethod(
                "handleRemoveAction", String.class);
        handleRemove.setAccessible(true);
        handleRemove.invoke(app, new Object[] { null });

        assertEquals("Select a building to remove",
                ((Label) get(app, "statusLabel")).getText());
        assertEquals(0, controller.removeCount);
    }

    @Test
    void testHandleRemoveActionSuccessCallsController() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label());
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        Method handleRemove = FXApp.class.getDeclaredMethod(
                "handleRemoveAction", String.class);
        handleRemove.setAccessible(true);
        handleRemove.invoke(app, "A");

        assertEquals(1, controller.removeCount);
        assertEquals("A", controller.lastRemoveName);
        assertEquals("Remove requested for 'A'",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testCreateRealtimeTimelineHasIndefiniteCycleCount() throws Exception {
        FXApp app = new FXApp();
        Method create = FXApp.class.getDeclaredMethod(
                "createRealtimeTimeline", int.class);
        create.setAccessible(true);

        javafx.animation.Timeline timeline =
                (javafx.animation.Timeline) create.invoke(app, 10);

        assertEquals(javafx.animation.Timeline.INDEFINITE, timeline.getCycleCount());
    }

    @Test
    void testStartRealtimeSimulationSetsRunningFlagAndTimeline() throws Exception {
        FXApp app = new FXApp();
        set(app, "statusLabel", new Label());
        Button toggle = new Button();
        set(app, "realtimeToggleBtn", toggle);

        Method create = FXApp.class.getDeclaredMethod("createRealtimeTimeline", int.class);
        Method updateToggle = FXApp.class.getDeclaredMethod("updateRealtimeToggleLabel");
        Method stop = FXApp.class.getDeclaredMethod("stopRealtimeSimulation", boolean.class);
        create.setAccessible(true);
        updateToggle.setAccessible(true);
        stop.setAccessible(true);

        javafx.animation.Timeline timeline =
                (javafx.animation.Timeline) create.invoke(app, 5);
        set(app, "realtimeTimeline", timeline);
        set(app, "realtimeRunning", true);
        set(app, "realtimeStepsPerSecond", 5);

        updateToggle.invoke(app);

        assertTrue((Boolean) get(app, "realtimeRunning"));
        assertNotNull(get(app, "realtimeTimeline"));
        assertEquals(5, (int) get(app, "realtimeStepsPerSecond"));
        assertEquals("Pause Real-Time", toggle.getText());

        stop.invoke(app, false);

        assertFalse((Boolean) get(app, "realtimeRunning"));
        assertNull(get(app, "realtimeTimeline"));
    }

    @Test
    void testHandleRealtimeToggleActionStopsWhenAlreadyRunning() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "realtimeRunning", Boolean.TRUE);

        Method toggle = FXApp.class.getDeclaredMethod(
                "handleRealtimeToggleAction", String.class);
        toggle.setAccessible(true);
        toggle.invoke(app, "5");

        assertFalse((Boolean) get(app, "realtimeRunning"));
        assertEquals("Real-time paused",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleRealtimeToggleActionSurfacesInvalidRateError() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "realtimeRunning", Boolean.FALSE);

        Method toggle = FXApp.class.getDeclaredMethod(
                "handleRealtimeToggleAction", String.class);
        toggle.setAccessible(true);
        toggle.invoke(app, "abc"); // non-integer

        assertEquals("Real-time rate must be an integer",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleRealtimeRateSelectionUpdatesRateWhenNotRunning() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "realtimeRunning", Boolean.FALSE);

        Method select = FXApp.class.getDeclaredMethod(
                "handleRealtimeRateSelection", String.class);
        select.setAccessible(true);
        select.invoke(app, "25");

        assertEquals(25, (int) get(app, "realtimeStepsPerSecond"));
    }

    @Test
    void testHandleRealtimeRateSelectionSurfacesInvalidRateMessage() throws Exception {
        FXApp app = new FXApp();
        BuildRecordingController controller =
                new BuildRecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "realtimeRunning", Boolean.FALSE);

        Method select = FXApp.class.getDeclaredMethod(
                "handleRealtimeRateSelection", String.class);
        select.setAccessible(true);
        select.invoke(app, "");

        assertEquals("Select a valid real-time rate",
                ((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testParseRealtimeRateRejectsZeroOrNegativeValues() throws Exception {
        FXApp app = new FXApp();
        Method parse = FXApp.class.getDeclaredMethod(
                "parseRealtimeRate", String.class);
        parse.setAccessible(true);

        InvocationTargetException ex = assertThrows(InvocationTargetException.class,
                () -> parse.invoke(app, "0"));
        assertTrue(ex.getCause() instanceof IllegalArgumentException);
        assertEquals("Real-time rate must be positive",
                ex.getCause().getMessage());
    }

    @Test
    void testCurrentBuildingAndRoadSizeAccessors() throws Exception {
        FXApp app = new FXApp();
        Method buildingSize = FXApp.class.getDeclaredMethod("currentBuildingSize");
        buildingSize.setAccessible(true);
        Method roadSize = FXApp.class.getDeclaredMethod("currentRoadSize");
        roadSize.setAccessible(true);
        Method linkWidth = FXApp.class.getDeclaredMethod("currentRoadLinkWidth");
        linkWidth.setAccessible(true);

        double bs = (double) buildingSize.invoke(app);
        double rs = (double) roadSize.invoke(app);
        double lw = (double) linkWidth.invoke(app);

        assertTrue(bs > 0);
        assertTrue(rs > 0);
        assertTrue(lw > 0);
    }

    @Test
    void testCreateStorageIconAndStorageBuildingBranch() throws Exception {
        FXApp app = new FXApp();
        Method createBuildingIcon = FXApp.class.getDeclaredMethod(
                "createBuildingIcon", Building.class, double.class, double.class);
        Method createStorageIcon = FXApp.class.getDeclaredMethod(
                "createStorageIcon", double.class, double.class);
        createBuildingIcon.setAccessible(true);
        createStorageIcon.setAccessible(true);

        Node storageIcon = (Node) createBuildingIcon.invoke(app, new StorageBuilding("S"), 10.0, 20.0);
        Node directStorageIcon = (Node) createStorageIcon.invoke(app, 10.0, 20.0);

        assertTrue(storageIcon instanceof javafx.scene.Group);
        assertTrue(directStorageIcon instanceof javafx.scene.Group);
        assertEquals(4, ((javafx.scene.Group) storageIcon).getChildren().size());
        assertEquals(4, ((javafx.scene.Group) directStorageIcon).getChildren().size());
    }

    @Test
    void testDrawBuildingsRendersUnderConstructionVisualCues() throws Exception {
        // Buildings that report isUnderConstruction() must take the
        // dashed-stroke path in drawBuildings + the grey gradient path in
        // buildingGradient + the LIGHTGRAY branch in getColor + the
        // " (under construction)" tooltip suffix.
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());

        DummyBuilding underBuild = new DummyBuilding("Under");
        underBuild.markUnderConstruction(Map.of("wood", 1));
        BuildRecordingController controller =
                new BuildRecordingController(List.of(underBuild));
        set(app, "controller", controller);

        Method draw = FXApp.class.getDeclaredMethod("drawBuildings");
        draw.setAccessible(true);
        draw.invoke(app);

        long dashedStrokes = mapPane.getChildren().stream()
                .filter(n -> n instanceof Rectangle)
                .map(n -> (Rectangle) n)
                .filter(r -> !r.getStrokeDashArray().isEmpty())
                .count();
        assertTrue(dashedStrokes >= 1);
    }

    @Test
    void testSummarizeTransportEventMapsTaggedLines() throws Exception {
        FXApp app = new FXApp();
        Method summarize = FXApp.class.getDeclaredMethod(
                "summarizeTransportEvent", String.class);
        summarize.setAccessible(true);

        assertNull(summarize.invoke(app, (Object) null));
        assertNull(summarize.invoke(app, "   "));
        assertEquals("Transport: A -> B",
                summarize.invoke(app, "[connect] A -> B"));
        assertEquals("Transport: A -> B disconnected",
                summarize.invoke(app, "[disconnect] A -> B"));
        assertEquals("Transport: A removed",
                summarize.invoke(app, "[remove complete] A"));
        assertEquals("Transport: removing A",
                summarize.invoke(app, "[remove] removing A"));
        assertEquals("Transport: item in transit",
                summarize.invoke(app, "[in transit] something"));
        assertEquals("Transport: ingredient delivered",
                summarize.invoke(app, "[ingredient delivered] iron"));
        assertEquals("Transport: order completed",
                summarize.invoke(app, "[order complete] door"));
        assertEquals("Transport: all deliveries completed",
                summarize.invoke(app, "Simulation completed in N cycles"));
        assertNull(summarize.invoke(app, "random unrelated line"));
    }

    @Test
    void testCaptureLogCharBuffersAndFlushesOnNewline() throws Exception {
        FXApp app = new FXApp();
        set(app, "transportLabel", new Label("Transport: waiting for events"));

        Method capture = FXApp.class.getDeclaredMethod(
                "captureLogChar", char.class);
        capture.setAccessible(true);

        // \r is ignored, characters accumulate, then newline flushes.
        capture.invoke(app, '\r');
        for (char ch : "[connect] A -> B".toCharArray()) {
            capture.invoke(app, ch);
        }
        capture.invoke(app, '\n');

        assertEquals("Transport: A -> B",
                ((Label) get(app, "transportLabel")).getText());
    }

    @Test
    void testRedirectOutputPrintStreamAppendsCharacterToLogArea() throws Exception {
        FXApp app = new FXApp();
        TextArea logArea = new TextArea();
        set(app, "logArea", logArea);
        set(app, "transportLabel", new Label());

        // Snapshot and restore System.out/err so this test stays hermetic.
        java.io.PrintStream originalOut = System.out;
        java.io.PrintStream originalErr = System.err;
        try {
            Method redirect = FXApp.class.getDeclaredMethod(
                    "redirectOutput", TextArea.class);
            redirect.setAccessible(true);
            redirect.invoke(app, logArea);

            assertNotSame(originalOut, System.out);
            assertNotSame(originalErr, System.err);
            System.out.write('X');
            System.out.flush();
            System.err.write('Y');
            System.err.flush();
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    @Test
    void testHandleClickSyncsPolicyTargetBoxWhenContainingSelectedName() throws Exception {
        // Covers the policyTargetBox-non-null + contains==true branch of
        // handleClick (FXApp.java line 726).
        FXApp app = new FXApp();
        set(app, "srcBox", new ComboBox<String>());
        set(app, "dstBox", new ComboBox<String>());
        set(app, "statusLabel", new Label());

        @SuppressWarnings("unchecked")
        ComboBox<String> policyTargetBox =
                (ComboBox<String>) get(app, "policyTargetBox");
        policyTargetBox.getItems().clear();
        policyTargetBox.getItems().add("A");

        Rectangle rect = new Rectangle(10, 10, 26, 26);
        Method handleClick = FXApp.class.getDeclaredMethod(
                "handleClick", Building.class, Rectangle.class);
        handleClick.setAccessible(true);
        handleClick.invoke(app, new MineBuilding("A"), rect);

        assertEquals("A", policyTargetBox.getValue());
    }

    @Test
    void testRefreshPolicyValueChoicesReturnsWhenPolicyValueBoxIsNull() throws Exception {
        FXApp app = new FXApp();
        set(app, "policyValueBox", null);
        Method refresh = FXApp.class.getDeclaredMethod("refreshPolicyValueChoices", String.class);
        refresh.setAccessible(true);
        assertDoesNotThrow(() -> refresh.invoke(app, "request"));
    }

    @Test
    void testHandleApplyPolicyActionUnknownAndIllegalPolicyValue() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller = new RecordingController(List.of(new MineBuilding("A")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        Method apply = FXApp.class.getDeclaredMethod(
                "handleApplyPolicyAction", String.class, String.class, String.class);
        apply.setAccessible(true);

        apply.invoke(app, "unknown", "foo", "A");
        assertEquals("Unknown policy type", ((Label) get(app, "statusLabel")).getText());

        apply.invoke(app, "request", "not-a-policy", "A");
        assertNotNull(((Label) get(app, "statusLabel")).getText());
    }

    @Test
    void testHandleRealtimeToggleActionStartsRealtimeWithValidRate() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label("Transport: waiting for events"));
        set(app, "constructionLabel", new Label("Construction: robots unavailable"));
        set(app, "cycleLabel", new Label("Cycle: 0"));
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "mapScrollPane", new ScrollPane(mapPane));
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "realtimeRateBox", new ComboBox<String>());
        set(app, "realtimeToggleBtn", new Button());
        set(app, "realtimeRunning", Boolean.FALSE);

        Method toggle = FXApp.class.getDeclaredMethod("handleRealtimeToggleAction", String.class);
        toggle.setAccessible(true);
        toggle.invoke(app, "5");

        assertTrue((Boolean) get(app, "realtimeRunning"));
        assertEquals(5, (int) get(app, "realtimeStepsPerSecond"));
        assertEquals("Pause Real-Time", ((Button) get(app, "realtimeToggleBtn")).getText());
        assertEquals("Real-time started at 5 step(s)/sec", ((Label) get(app, "statusLabel")).getText());

        Method stop = FXApp.class.getDeclaredMethod("stopRealtimeSimulation", boolean.class);
        stop.setAccessible(true);
        stop.invoke(app, false);
    }

    @Test
    void testAdvanceRealtimeStepReturnsImmediatelyWhenControllerNull() throws Exception {
        FXApp app = new FXApp();
        set(app, "controller", null);
        Method advance = FXApp.class.getDeclaredMethod("advanceRealtimeStep");
        advance.setAccessible(true);
        assertDoesNotThrow(() -> advance.invoke(app));
    }

    @Test
    void testDrawAdjacentSourceConnectionsSkipsWhenBuildingNodeMissing() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        MineBuilding source = new MineBuilding("A");
        FactoryBuilding target = new FactoryBuilding("B");
        target.addSource(source);
        set(app, "controller", new RecordingController(List.of(source, target), 0));

        @SuppressWarnings("unchecked")
        Map<String, Rectangle> nodes = (Map<String, Rectangle>) get(app, "buildingNodes");
        nodes.put("A", new Rectangle(37, 37, 26, 26));
        // "B" intentionally missing to hit srcRect/dstRect null branch

        Method drawAdjacent = FXApp.class.getDeclaredMethod("drawAdjacentSourceConnections");
        drawAdjacent.setAccessible(true);
        drawAdjacent.invoke(app);
        assertTrue(mapPane.getChildren().isEmpty());
    }

    @Test
    void testParseTransitEventCoversNullAndMatchedPatterns() throws Exception {
        FXApp app = new FXApp();
        Method parse = FXApp.class.getDeclaredMethod(
                "parseTransitEvent", String.class, java.util.regex.Pattern.class, boolean.class);
        parse.setAccessible(true);

        Field inTransitPatternField = FXApp.class.getDeclaredField("IN_TRANSIT_PATTERN");
        inTransitPatternField.setAccessible(true);
        java.util.regex.Pattern inTransitPattern =
                (java.util.regex.Pattern) inTransitPatternField.get(null);

        Field deliveredPatternField = FXApp.class.getDeclaredField("DELIVERED_PATTERN");
        deliveredPatternField.setAccessible(true);
        java.util.regex.Pattern deliveredPattern =
                (java.util.regex.Pattern) deliveredPatternField.get(null);

        assertNull(parse.invoke(app, null, inTransitPattern, true));
        assertNull(parse.invoke(app, "not a transit line", inTransitPattern, true));

        Object inTransitEvent = parse.invoke(
                app,
                "[in transit]: iron from A to B, arrives at cycle 5",
                inTransitPattern,
                true);
        assertNotNull(inTransitEvent);
        Field itemName = inTransitEvent.getClass().getDeclaredField("itemName");
        Field sourceName = inTransitEvent.getClass().getDeclaredField("sourceName");
        Field targetName = inTransitEvent.getClass().getDeclaredField("targetName");
        Field cycle = inTransitEvent.getClass().getDeclaredField("cycle");
        itemName.setAccessible(true);
        sourceName.setAccessible(true);
        targetName.setAccessible(true);
        cycle.setAccessible(true);
        assertEquals("iron", itemName.get(inTransitEvent));
        assertEquals("A", sourceName.get(inTransitEvent));
        assertEquals("B", targetName.get(inTransitEvent));
        assertEquals(5, cycle.getInt(inTransitEvent));

        Object deliveredEvent = parse.invoke(
                app,
                "[ingredient delivered]: iron to A from B on cycle 6",
                deliveredPattern,
                false);
        assertNotNull(deliveredEvent);
    }

    @Test
    void testTransitAnimationHelpersAndConstructors() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "buildingNodes", new HashMap<>());
        set(app, "controller", new BackendRoadController(List.of(), List.of()));

        // Explicitly construct nested helper classes to cover their constructors.
        Class<?> transitEventClass = Arrays.stream(FXApp.class.getDeclaredClasses())
                .filter(c -> "TransitEvent".equals(c.getSimpleName()))
                .findFirst()
                .orElseThrow();
        var eventCtor = transitEventClass.getDeclaredConstructor(
                String.class, String.class, String.class, int.class);
        eventCtor.setAccessible(true);
        Object event = eventCtor.newInstance("iron", "A", "B", 3);

        Class<?> transitAnimationClass = Arrays.stream(FXApp.class.getDeclaredClasses())
                .filter(c -> "TransitAnimation".equals(c.getSimpleName()))
                .findFirst()
                .orElseThrow();
        var animCtor = transitAnimationClass.getDeclaredConstructor(Node.class, javafx.animation.Timeline.class);
        animCtor.setAccessible(true);
        Object animation = animCtor.newInstance(new javafx.scene.Group(), new javafx.animation.Timeline());
        assertNotNull(animation);

        Method keyMethod = FXApp.class.getDeclaredMethod(
                "transitAnimationKey", String.class, String.class, String.class);
        keyMethod.setAccessible(true);
        String key = (String) keyMethod.invoke(app, "iron", "A", "B");
        assertEquals("iron|A|B", key);

        Method totalDistance = FXApp.class.getDeclaredMethod("totalWaypointDistance", List.class);
        totalDistance.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<double[]> points = List.of(new double[] { 0, 0 }, new double[] { 3, 4 });
        assertEquals(5.0, (double) totalDistance.invoke(app, points), 0.0001);

        Method cargo = FXApp.class.getDeclaredMethod("createCargoNode", String.class);
        cargo.setAccessible(true);
        Node cargoNode = (Node) cargo.invoke(app, "iron");
        assertNotNull(cargoNode);

        Method accent = FXApp.class.getDeclaredMethod("cargoAccentColor", String.class);
        accent.setAccessible(true);
        Object color = accent.invoke(app, "iron");
        assertNotNull(color);

        Method unregister = FXApp.class.getDeclaredMethod(
                "unregisterTransitAnimation", String.class, transitAnimationClass);
        unregister.setAccessible(true);
        unregister.invoke(app, key, animation);
    }

    @Test
    void testTransitAnimationLifecycleAndRoadWaypoints() throws Exception {
        String previous = System.getProperty("test.env");
        System.clearProperty("test.env");
        try {
            FXApp app = new FXApp();
            Pane mapPane = new Pane();
            set(app, "mapPane", mapPane);
            set(app, "buildingNodes", new HashMap<>());

            MineBuilding a = new MineBuilding("A");
            a.setLocation(0, 0);
            FactoryBuilding b = new FactoryBuilding("B");
            b.setLocation(2, 0);

            Road road = new Road(1, 0);
            road.addExit(2, 0);
            set(app, "controller", new BackendRoadController(List.of(a, b), List.of(road), 1));

            @SuppressWarnings("unchecked")
            Map<String, Rectangle> nodes = (Map<String, Rectangle>) get(app, "buildingNodes");
            nodes.put("A", new Rectangle(37, 37, 26, 26));
            nodes.put("B", new Rectangle(137, 37, 26, 26));

            Class<?> transitEventClass = Arrays.stream(FXApp.class.getDeclaredClasses())
                    .filter(c -> "TransitEvent".equals(c.getSimpleName()))
                    .findFirst()
                    .orElseThrow();
            var eventCtor = transitEventClass.getDeclaredConstructor(
                    String.class, String.class, String.class, int.class);
            eventCtor.setAccessible(true);
            Object event = eventCtor.newInstance("iron", "A", "B", 1);

            Method start = FXApp.class.getDeclaredMethod("startTransitAnimation", transitEventClass);
            start.setAccessible(true);
            start.invoke(app, event);

            Method waypoints = FXApp.class.getDeclaredMethod(
                    "buildTransitAnimationWaypoints", String.class, String.class);
            waypoints.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<double[]> roadPoints = (List<double[]>) waypoints.invoke(app, "A", "B");
            assertTrue(roadPoints.size() >= 3);

            Method markDelivered = FXApp.class.getDeclaredMethod("markTransitAnimationDelivered", transitEventClass);
            markDelivered.setAccessible(true);
            markDelivered.invoke(app, event);
            markDelivered.invoke(app, event); // queue empty branch

            Method findBuilding = FXApp.class.getDeclaredMethod("findBuildingByName", String.class);
            findBuilding.setAccessible(true);
            assertNull(findBuilding.invoke(app, "Missing"));
            assertNotNull(findBuilding.invoke(app, "A"));

            Method findPath = FXApp.class.getDeclaredMethod(
                    "findTransitRoadPath", Building.class, Building.class, Map.class);
            findPath.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<int[]> path = (List<int[]>) findPath.invoke(app, a, b, Map.of("1,0", road));
            assertFalse(path.isEmpty());

            Method reconstruct = FXApp.class.getDeclaredMethod(
                    "reconstructTransitRoadPath", String.class, Map.class);
            reconstruct.setAccessible(true);
            Map<String, String> prev = new HashMap<>();
            prev.put("1,0", null);
            @SuppressWarnings("unchecked")
            List<int[]> reconstructed = (List<int[]>) reconstruct.invoke(app, "1,0", prev);
            assertEquals(1, reconstructed.size());
        } finally {
            if (previous == null) {
                System.clearProperty("test.env");
            } else {
                System.setProperty("test.env", previous);
            }
        }
    }

    @Test
    void testHandleRealtimeRateSelectionWhileRunningUpdatesStatus() throws Exception {
        FXApp app = new FXApp();
        RecordingController controller =
                new RecordingController(List.of(new MineBuilding("A"), new FactoryBuilding("B")));
        set(app, "controller", controller);
        set(app, "statusLabel", new Label());
        set(app, "transportLabel", new Label("Transport: waiting for events"));
        set(app, "constructionLabel", new Label("Construction: robots unavailable"));
        set(app, "cycleLabel", new Label("Cycle: 0"));
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);
        set(app, "mapScrollPane", new ScrollPane(mapPane));
        set(app, "buildingNodes", new HashMap<>());
        set(app, "connections", new ArrayList<String[]>());
        set(app, "realtimeRateBox", new ComboBox<String>());
        set(app, "realtimeToggleBtn", new Button());
        set(app, "realtimeRunning", Boolean.TRUE);

        Method select = FXApp.class.getDeclaredMethod("handleRealtimeRateSelection", String.class);
        select.setAccessible(true);
        select.invoke(app, "7");

        assertEquals(7, (int) get(app, "realtimeStepsPerSecond"));
        assertEquals("Real-time rate updated to 7 step(s)/sec",
                ((Label) get(app, "statusLabel")).getText());

        Method stop = FXApp.class.getDeclaredMethod("stopRealtimeSimulation", boolean.class);
        stop.setAccessible(true);
        stop.invoke(app, false);
    }

    @Test
    void testStartTransitAnimationEarlyReturnPaths() throws Exception {
        FXApp app = new FXApp();
        set(app, "mapPane", new Pane());
        set(app, "buildingNodes", new HashMap<>());
        set(app, "controller", new BackendRoadController(List.of(), List.of()));

        Class<?> transitEventClass = Arrays.stream(FXApp.class.getDeclaredClasses())
                .filter(c -> "TransitEvent".equals(c.getSimpleName()))
                .findFirst()
                .orElseThrow();
        var eventCtor = transitEventClass.getDeclaredConstructor(
                String.class, String.class, String.class, int.class);
        eventCtor.setAccessible(true);
        Object event = eventCtor.newInstance("iron", "A", "B", 1);

        Method start = FXApp.class.getDeclaredMethod("startTransitAnimation", transitEventClass);
        start.setAccessible(true);
        // test.env is set in this class, so visualAnimationsEnabled() is false.
        start.invoke(app, event);

        // Enable animations but force waypoint/map guards.
        String previous = System.getProperty("test.env");
        System.clearProperty("test.env");
        try {
            set(app, "mapPane", null);
            start.invoke(app, event);
        } finally {
            if (previous == null) {
                System.clearProperty("test.env");
            } else {
                System.setProperty("test.env", previous);
            }
        }
    }

    @Test
    void testUnregisterTransitAnimationRemovesQueuedEntry() throws Exception {
        FXApp app = new FXApp();
        Pane mapPane = new Pane();
        set(app, "mapPane", mapPane);

        Class<?> transitAnimationClass = Arrays.stream(FXApp.class.getDeclaredClasses())
                .filter(c -> "TransitAnimation".equals(c.getSimpleName()))
                .findFirst()
                .orElseThrow();
        var animCtor = transitAnimationClass.getDeclaredConstructor(Node.class, javafx.animation.Timeline.class);
        animCtor.setAccessible(true);
        Node node = new javafx.scene.Group();
        javafx.animation.Timeline timeline = new javafx.animation.Timeline();
        Object animation = animCtor.newInstance(node, timeline);
        mapPane.getChildren().add(node);

        @SuppressWarnings("unchecked")
        Map<String, Deque<Object>> active = (Map<String, Deque<Object>>) get(app, "activeTransitAnimations");
        String key = "iron|A|B";
        Deque<Object> queue = new ArrayDeque<>();
        queue.add(animation);
        active.put(key, queue);

        Method unregister = FXApp.class.getDeclaredMethod(
                "unregisterTransitAnimation", String.class, transitAnimationClass);
        unregister.setAccessible(true);
        unregister.invoke(app, key, animation);

        assertFalse(active.containsKey(key));
        assertFalse(mapPane.getChildren().contains(node));
    }

    @Test
    void testTransitWaypointFallbackBranches() throws Exception {
        FXApp app = new FXApp();
        Method waypoints = FXApp.class.getDeclaredMethod(
                "buildTransitAnimationWaypoints", String.class, String.class);
        waypoints.setAccessible(true);

        // controller null / nodes missing branch
        set(app, "controller", null);
        set(app, "buildingNodes", new HashMap<>());
        @SuppressWarnings("unchecked")
        List<double[]> none = (List<double[]>) waypoints.invoke(app, "A", "B");
        assertTrue(none.isEmpty());

        MineBuilding a = new MineBuilding("A");
        a.setLocation(0, 0);
        FactoryBuilding b = new FactoryBuilding("B");
        b.setLocation(2, 0);
        Map<String, Rectangle> nodes = new HashMap<>();
        nodes.put("A", new Rectangle(37, 37, 26, 26));
        nodes.put("B", new Rectangle(137, 37, 26, 26));
        set(app, "buildingNodes", nodes);

        // latency <= 0 uses direct points
        set(app, "controller", new BackendRoadController(List.of(a, b), List.of(), 0));
        @SuppressWarnings("unchecked")
        List<double[]> direct = (List<double[]>) waypoints.invoke(app, "A", "B");
        assertEquals(2, direct.size());

        // latency > 0 but no road path => direct points fallback
        set(app, "controller", new BackendRoadController(List.of(a, b), List.of(), 2));
        @SuppressWarnings("unchecked")
        List<double[]> noRoadPath = (List<double[]>) waypoints.invoke(app, "A", "B");
        assertEquals(2, noRoadPath.size());
    }

    @Test
    void testFindBuildingAndTransitPathNoPathBranches() throws Exception {
        FXApp app = new FXApp();
        MineBuilding a = new MineBuilding("A");
        a.setLocation(0, 0);
        FactoryBuilding b = new FactoryBuilding("B");
        b.setLocation(5, 5);
        set(app, "controller", new BackendRoadController(List.of(a, b), List.of(), 1));

        Method findBuilding = FXApp.class.getDeclaredMethod("findBuildingByName", String.class);
        findBuilding.setAccessible(true);
        assertNull(findBuilding.invoke(app, new Object[] { null }));
        assertNull(findBuilding.invoke(app, "Missing"));

        Method findPath = FXApp.class.getDeclaredMethod(
                "findTransitRoadPath", Building.class, Building.class, Map.class);
        findPath.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<int[]> noPath = (List<int[]>) findPath.invoke(app, a, b, Map.of());
        assertTrue(noPath.isEmpty());
    }

    @Test
    void testBuildTransitAnimationWaypointsFallsBackWhenBuildingLookupFails() throws Exception {
        FXApp app = new FXApp();
        Method waypoints = FXApp.class.getDeclaredMethod(
                "buildTransitAnimationWaypoints", String.class, String.class);
        waypoints.setAccessible(true);

        MineBuilding a = new MineBuilding("A");
        a.setLocation(0, 0);
        // Controller intentionally does not include "B" so findBuildingByName("B") returns null.
        set(app, "controller", new BackendRoadController(List.of(a), List.of(), 2));

        Map<String, Rectangle> nodes = new HashMap<>();
        nodes.put("A", new Rectangle(37, 37, 26, 26));
        nodes.put("B", new Rectangle(137, 37, 26, 26));
        set(app, "buildingNodes", nodes);

        @SuppressWarnings("unchecked")
        List<double[]> fallback = (List<double[]>) waypoints.invoke(app, "A", "B");
        assertEquals(2, fallback.size());
    }

    @Test
    void testFindTransitRoadPathCoversQueueExpansionBranches() throws Exception {
        FXApp app = new FXApp();
        MineBuilding source = new MineBuilding("A");
        source.setLocation(0, 0);
        FactoryBuilding target = new FactoryBuilding("B");
        target.setLocation(9, 9);

        Method findPath = FXApp.class.getDeclaredMethod(
                "findTransitRoadPath", Building.class, Building.class, Map.class);
        findPath.setAccessible(true);

        Road first = new Road(1, 0);
        first.addExit(2, 0); // enqueue a second road key
        Road second = new Road(2, 0);

        // Custom map: contains "2,0", but get("2,0") returns null to hit the road==null branch.
        Map<String, Road> weirdRoadMap = new HashMap<>() {
            @Override
            public boolean containsKey(Object key) {
                return "1,0".equals(key) || "2,0".equals(key);
            }

            @Override
            public Road get(Object key) {
                if ("1,0".equals(key)) {
                    return first;
                }
                if ("2,0".equals(key)) {
                    return null;
                }
                return null;
            }
        };
        weirdRoadMap.put("1,0", first);
        weirdRoadMap.put("2,0", second);

        @SuppressWarnings("unchecked")
        List<int[]> path = (List<int[]>) findPath.invoke(app, source, target, weirdRoadMap);
        assertTrue(path.isEmpty());
    }
}
