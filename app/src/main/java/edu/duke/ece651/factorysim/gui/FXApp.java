package edu.duke.ece651.factorysim.gui;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.util.*;

public class FXApp extends Application {
    private static final int GRID_SIZE = 50;
    private static final int MAP_WIDTH = 1000;
    private static final int MAP_HEIGHT = 700;
    private static final double BUILDING_SIZE = 26;
    private static final double ROAD_SIZE = 14;
    private static final double ROAD_LINK_WIDTH = 10;
    private static final String GRID_NODE = "grid";
    private static final String ROAD_NODE = "road";
    private static final String BUILDING_NODE = "building";

    private SimulationController controller;
    private Pane mapPane;
    private ScrollPane mapScrollPane;
    private Label cycleLabel;
    private Label statusLabel;
    private Label transportLabel;
    private int gridOriginX = 0;
    private int gridOriginY = 0;

    private Building selectedSrc = null;
    private Rectangle selectedRect = null;

    private List<String[]> connections = new ArrayList<>();
    private Map<String, Rectangle> buildingNodes = new HashMap<>();

    private ComboBox<String> srcBox = new ComboBox<>();
    private ComboBox<String> dstBox = new ComboBox<>();
    private ComboBox<String> disconnectSrcBox = new ComboBox<>();
    private ComboBox<String> disconnectDstBox = new ComboBox<>();
    private ComboBox<String> removeBox = new ComboBox<>();
    private ComboBox<String> requestBox = new ComboBox<>();
    private ComboBox<String> buildTypeBox = new ComboBox<>();

    private TextArea logArea;
    private final StringBuilder logLineBuffer = new StringBuilder();

    /**
     * Entry point for JavaFX application.
     */
    @Override
    public void start(Stage stage) {
        String inputFile = resolveInputFile();

        buildUI(stage);

        controller = createController(inputFile);

        updateMapViewport();
        initDropdowns();
        redrawConnections();
        refreshCycleDisplay();
        refreshTransportSummary();
        setStatus("Simulation loaded");
    }

    /**
     * Gets input file path from JavaFX parameters.
     */
    protected String resolveInputFile() {
        if (getParameters() == null || getParameters().getRaw().isEmpty()) {
            throw new IllegalStateException("Expected input JSON file path");
        }
        return getParameters().getRaw().get(0);
    }

    /**
     * Creates SimulationController using JSON config.
     */
    protected SimulationController createController(String inputFile) {
        JsonConfigLoader loader = new JsonConfigLoader();
        Simulation sim;
        try {
            sim = loader.loadSimulation(inputFile, System.out);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return new SimulationController(sim);
    }

    /**
     * Builds UI layout.
     */
    protected void buildUI(Stage stage) {
        BorderPane root = new BorderPane();

        Label title = new Label("Factory Simulation");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        title.setPadding(new Insets(10));

        cycleLabel = new Label("Cycle: 0");
        cycleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        statusLabel = new Label("Loading simulation...");
        statusLabel.setWrapText(true);

        transportLabel = new Label("Transport: waiting for events");
        transportLabel.setWrapText(true);
        transportLabel.setStyle("-fx-text-fill: #1f5f8b; -fx-font-weight: bold;");

        VBox header = new VBox(6, title, cycleLabel, statusLabel, transportLabel);
        header.setPadding(new Insets(10));
        root.setTop(header);

        mapPane = new Pane();
        mapPane.setStyle("-fx-background-color: #f8f8f8;");
        mapPane.setCursor(Cursor.DEFAULT);
        mapScrollPane = new ScrollPane(mapPane);
        mapScrollPane.setPannable(true);
        mapScrollPane.setFitToHeight(false);
        mapScrollPane.setFitToWidth(false);
        mapScrollPane.setMinHeight(0);
        mapScrollPane.setMinWidth(0);

        VBox rightPanel = new VBox(10);
        rightPanel.setPadding(new Insets(10));
        rightPanel.setPrefWidth(240);

        // ===== Step & Finish =====
        TextField stepInput = new TextField("1");
        stepInput.setCursor(Cursor.TEXT);
        Button stepBtn = new Button("Step");
        stepBtn.setCursor(Cursor.HAND);
        Button finishBtn = new Button("Finish Simulation");
        finishBtn.setCursor(Cursor.HAND);

        stepBtn.setOnAction(e -> {
            handleStepAction(stepInput.getText());
        });

        finishBtn.setOnAction(e -> {
            handleFinishAction();
        });

        // ===== Request =====
        TextField itemField = new TextField();
        itemField.setPromptText("Enter item");
        itemField.setCursor(Cursor.TEXT);

        Button requestBtn = new Button("Request");
        requestBtn.setCursor(Cursor.HAND);

        requestBtn.setOnAction(e -> {
            handleRequestAction(itemField.getText(), requestBox.getValue());
        });

        // ===== Build Building =====
        TextField buildNameField = new TextField();
        buildNameField.setPromptText("New building name");
        TextField buildXField = new TextField();
        buildXField.setPromptText("x");
        TextField buildYField = new TextField();
        buildYField.setPromptText("y");
        HBox buildLocationBox = new HBox(5, buildXField, buildYField);
        Button buildBtn = new Button("Build");
        buildBtn.setCursor(Cursor.HAND);

        buildBtn.setOnAction(e -> {
            handleBuildAction(buildNameField.getText(), buildTypeBox.getValue(),
                    buildXField.getText(), buildYField.getText());
        });

        // ===== Connect =====
        Button connectBtn = new Button("Connect");
        connectBtn.setCursor(Cursor.HAND);

        connectBtn.setOnAction(e -> {
            handleConnectAction(srcBox.getValue(), dstBox.getValue());
        });

        // ===== Disconnect =====
        Button disconnectBtn = new Button("Disconnect");
        disconnectBtn.setCursor(Cursor.HAND);

        disconnectBtn.setOnAction(e -> {
            handleDisconnectAction(disconnectSrcBox.getValue(), disconnectDstBox.getValue());
        });

        // ===== Remove Building =====
        Button removeBtn = new Button("Remove Building");
        removeBtn.setCursor(Cursor.HAND);

        removeBtn.setOnAction(e -> {
            handleRemoveAction(removeBox.getValue());
        });

        // ===== Verbosity =====
        HBox verboseBox = new HBox(5);
        Button v0 = new Button("0");
        Button v1 = new Button("1");
        Button v2 = new Button("2");
        v0.setCursor(Cursor.HAND);
        v1.setCursor(Cursor.HAND);
        v2.setCursor(Cursor.HAND);

        srcBox.setCursor(Cursor.HAND);
        dstBox.setCursor(Cursor.HAND);
        disconnectSrcBox.setCursor(Cursor.HAND);
        disconnectDstBox.setCursor(Cursor.HAND);
        removeBox.setCursor(Cursor.HAND);
        requestBox.setCursor(Cursor.HAND);
        buildTypeBox.setCursor(Cursor.HAND);

        v0.setOnAction(e -> {
            controller.setVerbosity(0);
            setStatus("Verbosity set to 0");
        });
        v1.setOnAction(e -> {
            controller.setVerbosity(1);
            setStatus("Verbosity set to 1");
        });
        v2.setOnAction(e -> {
            controller.setVerbosity(2);
            setStatus("Verbosity set to 2");
        });

        verboseBox.getChildren().addAll(v0, v1, v2);

        rightPanel.getChildren().addAll(
                new Label("Simulation Control"),
                stepInput, stepBtn, finishBtn,
                new Label("Request Item"),
                itemField, requestBox, requestBtn,
                new Label("Build Building"),
                buildNameField, buildTypeBox, buildLocationBox, buildBtn,
                new Label("Connect"),
                srcBox, dstBox, connectBtn,
                new Label("Disconnect"),
                disconnectSrcBox, disconnectDstBox, disconnectBtn,
                new Label("Remove Building"),
                removeBox, removeBtn,
                new Label("Verbosity"),
                verboseBox
        );

        // ===== Log Area =====
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setMinHeight(80);
        logArea.setPrefHeight(110);
        logArea.setMaxHeight(180);

        ScrollPane rightScrollPane = new ScrollPane(rightPanel);
        rightScrollPane.setFitToWidth(true);
        rightScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rightScrollPane.setPrefWidth(280);
        rightScrollPane.setMinWidth(250);
        rightScrollPane.setMinHeight(0);

        BorderPane mainArea = new BorderPane();
        mainArea.setCenter(mapScrollPane);
        mainArea.setRight(rightScrollPane);
        mainArea.setMinHeight(0);

        SplitPane verticalSplit = new SplitPane(mainArea, logArea);
        verticalSplit.setOrientation(Orientation.VERTICAL);
        verticalSplit.setDividerPositions(0.80);
        root.setCenter(verticalSplit);

        // IMPORTANT: redirect output BEFORE simulation is created
        redirectOutput(logArea);

        Scene scene = new Scene(root, MAP_WIDTH, MAP_HEIGHT);
        scene.setCursor(Cursor.DEFAULT);
        stage.setTitle("Factory Simulation");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Initializes dropdowns after controller is ready.
     */
    private void initDropdowns() {
        srcBox.getItems().clear();
        dstBox.getItems().clear();
        disconnectSrcBox.getItems().clear();
        disconnectDstBox.getItems().clear();
        removeBox.getItems().clear();
        requestBox.getItems().clear();
        buildTypeBox.getItems().clear();
        for (Building b : controller.getBuildings()) {
            srcBox.getItems().add(b.getName());
            dstBox.getItems().add(b.getName());
            disconnectSrcBox.getItems().add(b.getName());
            disconnectDstBox.getItems().add(b.getName());
            removeBox.getItems().add(b.getName());
            requestBox.getItems().add(b.getName());
        }
        for (BuildableBuildingType type : controller.getBuildableBuildingTypes()) {
            buildTypeBox.getItems().add(type.getName());
        }
    }

    /**
     * Draws grid background.
     */
    private void drawGrid() {
        double width = Math.max(mapPane.getPrefWidth(), MAP_WIDTH);
        double height = Math.max(mapPane.getPrefHeight(), MAP_HEIGHT);
        for (int x = 0; x < width; x += GRID_SIZE) {
            Line line = new Line(x, 0, x, MAP_HEIGHT);
            line.setStroke(Color.LIGHTGRAY);
            line.setUserData(GRID_NODE);
            line.setEndY(height);
            mapPane.getChildren().add(line);
        }
        for (int y = 0; y < height; y += GRID_SIZE) {
            Line line = new Line(0, y, width, y);
            line.setStroke(Color.LIGHTGRAY);
            line.setUserData(GRID_NODE);
            mapPane.getChildren().add(line);
        }
    }

    /**
     * Draws buildings.
     */
    private void drawBuildings() {
        List<Building> buildings = controller.getBuildings();

        for (Building b : buildings) {
            double x = toBuildingX(b.getX());
            double y = toBuildingY(b.getY());

            Rectangle rect = new Rectangle(x, y, BUILDING_SIZE, BUILDING_SIZE);
            rect.setFill(getColor(b));
            if (b.isUnderConstruction()) {
                rect.setStroke(Color.FIREBRICK);
                rect.setStrokeWidth(2);
            }
            rect.setArcWidth(8);
            rect.setArcHeight(8);
            rect.setUserData(BUILDING_NODE);

            Label name = new Label(b.getName());
            name.setMinWidth(BUILDING_SIZE);
            name.setPrefWidth(BUILDING_SIZE);
            name.setMaxWidth(BUILDING_SIZE);
            name.setAlignment(Pos.CENTER);
            name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold;");
            name.setLayoutX(x);
            name.setLayoutY(y + (BUILDING_SIZE - 16) / 2.0);
            name.setMouseTransparent(true);
            name.setUserData(BUILDING_NODE);

            Label coords = new Label("(" + b.getX() + ", " + b.getY() + ")");
            coords.setStyle("-fx-font-size: 10px; -fx-text-fill: #555555;");
            coords.setLayoutX(x - 6);
            coords.setLayoutY(y + BUILDING_SIZE + 2);
            coords.setUserData(BUILDING_NODE);

            String state = b.isUnderConstruction() ? " (under construction)" : "";
            Tooltip tooltip = new Tooltip(b.getName() + state
                    + " @ (" + b.getX() + ", " + b.getY() + ")");
            Tooltip.install(rect, tooltip);
            rect.setCursor(Cursor.HAND);

            rect.setOnMouseClicked(e -> handleClick(b, rect));

            mapPane.getChildren().addAll(rect, name, coords);
            buildingNodes.put(b.getName(), rect);
        }
    }

    /**
     * Color mapping for buildings.
     */
    private Color getColor(Building b) {
        if (b.isUnderConstruction()) {
            return Color.LIGHTGRAY;
        }
        String type = b.getClass().getSimpleName().toLowerCase();

        if (type.contains("mine")) return Color.ORANGE;
        if (type.contains("factory")) return Color.CORNFLOWERBLUE;
        if (type.contains("storage")) return Color.GOLD;

        return Color.GRAY;
    }

    /**
     * Handles click selection and connection.
     */
    private void handleClick(Building b, Rectangle rect) {
        if (selectedRect != null) {
            selectedRect.setStroke(null);
        }

        rect.setStroke(Color.RED);
        rect.setStrokeWidth(3);
        selectedRect = rect;

        if (selectedSrc == null) {
            selectedSrc = b;
            srcBox.setValue(b.getName());
            setStatus("Selected source building: " + b.getName());
        } else {
            String dst = b.getName();
            dstBox.setValue(dst);

            if (!selectedSrc.getName().equals(dst)) {
                handleConnectAction(selectedSrc.getName(), dst);
            } else {
                setStatus("Choose a different destination building");
            }

            selectedSrc = null;
        }
    }

    private void handleStepAction(String stepText) {
        try {
            int n = Integer.parseInt(stepText);
            if (n <= 0) {
                setStatus("Step count must be positive");
                return;
            }
            controller.step(n);
            refreshCycleDisplay();
            refreshTransportSummary();
            redrawConnections();
            setStatus("Advanced simulation by " + n + " cycle(s)");
        } catch (Exception ex) {
            setStatus("Invalid step count");
        }
    }

    private void handleFinishAction() {
        controller.finish();
        refreshCycleDisplay();
        refreshTransportSummary();
        redrawConnections();
        setStatus("Simulation finished");
    }

    private void handleRequestAction(String raw, String building) {
        if (raw == null || raw.trim().isEmpty()) {
            setStatus("Enter an item before requesting");
            return;
        }

        if (building == null) {
            setStatus("Select a building to receive the request");
            return;
        }

        String item = raw.trim().replace("'", "");

        controller.request(item, building);
        refreshTransportSummary();
        setStatus("Requested '" + item + "' from '" + building + "'");
    }

    private void handleBuildAction(String rawName, String typeName, String rawX, String rawY) {
        if (rawName == null || rawName.trim().isEmpty()) {
            setStatus("Enter a building name before building");
            return;
        }
        if (typeName == null) {
            setStatus("Select a building type to build");
            return;
        }
        try {
            int x = Integer.parseInt(rawX.trim());
            int y = Integer.parseInt(rawY.trim());
            String name = rawName.trim().replace("'", "");
            controller.buildBuilding(name, typeName, x, y);
            if (!controller.wasLastBuildSuccessful()) {
                setStatus(controller.getLastBuildMessage());
                return;
            }
            initDropdowns();
            redrawConnections();
            setStatus(controller.getLastBuildMessage());
        } catch (Exception ex) {
            setStatus("Enter valid integer coordinates for the new building");
        }
    }

    private void handleConnectAction(String src, String dst) {
        if (src == null || dst == null || src.equals(dst)) {
            setStatus("Choose two different buildings to connect");
            return;
        }

        controller.connect(src, dst);
        if (!controller.wasLastConnectSuccessful()) {
            setStatus(controller.getLastConnectMessage());
            setTransportStatus("Transport: connect failed");
            redrawConnections();
            return;
        }
        addConnection(src, dst);
        redrawConnections();
        int latency = controller.getTransitLatencyBetween(src, dst);
        setTransportStatus("Transport: " + src + " -> " + dst
                + " requires " + latency + " cycle(s)");
        setStatus("Connected " + src + " -> " + dst
                + " (transit latency: " + latency + " cycle(s))");
    }

    private void handleDisconnectAction(String src, String dst) {
        if (src == null || dst == null || src.equals(dst)) {
            setStatus("Choose two different buildings to disconnect");
            return;
        }
        controller.disconnect(src, dst);
        redrawConnections();
        setStatus("Disconnected " + src + " -> " + dst);
        setTransportStatus("Transport: " + src + " -> " + dst + " disconnected");
    }

    private void handleRemoveAction(String name) {
        if (name == null) {
            setStatus("Select a building to remove");
            return;
        }
        controller.removeBuilding(name);
        initDropdowns();
        redrawConnections();
        setStatus("Remove requested for '" + name + "'");
    }

    private void addConnection(String src, String dst) {
        for (String[] conn : connections) {
            if (conn[0].equals(src) && conn[1].equals(dst)) {
                return;
            }
        }
        connections.add(new String[] { src, dst });
    }

    /**
     * Redraws connection roads on the grid.
     */
    private void redrawConnections() {
        updateMapViewport();
        mapPane.getChildren().removeIf(node ->
                GRID_NODE.equals(node.getUserData()) || ROAD_NODE.equals(node.getUserData()));

        drawGrid();
        redrawBuildings();

        List<Road> roads = controller == null ? Collections.emptyList() : controller.getRoads();
        if (!roads.isEmpty()) {
            drawBackendRoadNetwork(roads);
            drawBuildingRoadConnections(roads);
        }

        drawAdjacentSourceConnections();
        normalizeLayering();
    }

    private void redrawBuildings() {
        String selectedName = selectedSrc == null ? null : selectedSrc.getName();
        mapPane.getChildren().removeIf(node -> BUILDING_NODE.equals(node.getUserData()));
        buildingNodes.clear();
        selectedRect = null;
        if (controller == null) {
            return;
        }
        drawBuildings();
        if (selectedName != null) {
            Rectangle rect = buildingNodes.get(selectedName);
            if (rect != null) {
                rect.setStroke(Color.RED);
                rect.setStrokeWidth(3);
                selectedRect = rect;
            }
        }
    }

    private void drawAdjacentSourceConnections() {
        if (controller == null) {
            return;
        }
        Set<String> drawn = new HashSet<>();
        for (Building building : controller.getBuildings()) {
            for (Building source : building.getSources()) {
                if (controller.getTransitLatencyBetween(source.getName(), building.getName()) != 0) {
                    continue;
                }
                Rectangle srcRect = buildingNodes.get(source.getName());
                Rectangle dstRect = buildingNodes.get(building.getName());
                if (srcRect == null || dstRect == null) {
                    continue;
                }
                String key = source.getName() + "->" + building.getName();
                if (drawn.add(key)) {
                    drawAdjacentConnection(srcRect, dstRect);
                }
            }
        }
    }

    private void drawAdjacentConnection(Rectangle src, Rectangle dst) {
        double[] start = connectionEndpoint(src, dst);
        double[] end = connectionEndpoint(dst, src);
        addRoadLink(start[0], start[1], end[0], end[1]);
        drawArrow(start[0], start[1], end[0], end[1]);
    }

    private double[] connectionEndpoint(Rectangle from, Rectangle to) {
        double fromCenterX = from.getX() + BUILDING_SIZE / 2;
        double fromCenterY = from.getY() + BUILDING_SIZE / 2;
        double toCenterX = to.getX() + BUILDING_SIZE / 2;
        double toCenterY = to.getY() + BUILDING_SIZE / 2;

        double dx = toCenterX - fromCenterX;
        double dy = toCenterY - fromCenterY;
        double offset = BUILDING_SIZE / 2;

        if (Math.abs(dx) >= Math.abs(dy)) {
            return new double[] { fromCenterX + Math.signum(dx) * offset, fromCenterY };
        }
        return new double[] { fromCenterX, fromCenterY + Math.signum(dy) * offset };
    }

    private void drawBackendRoadNetwork(List<Road> roads) {
        Set<String> roadKeys = new HashSet<>();
        for (Road road : roads) {
            roadKeys.add(roadKey(road.getX(), road.getY()));
            double centerX = toCellCenterX(road.getX());
            double centerY = toCellCenterY(road.getY());
            addRoadTile(centerX, centerY);
        }

        for (Road road : roads) {
            double startX = toCellCenterX(road.getX());
            double startY = toCellCenterY(road.getY());
            for (String exit : road.getExits()) {
                String[] parts = exit.split(",");
                int exitX = Integer.parseInt(parts[0]);
                int exitY = Integer.parseInt(parts[1]);
                if (!roadKeys.contains(roadKey(exitX, exitY))) {
                    continue;
                }
                double endX = toCellCenterX(exitX);
                double endY = toCellCenterY(exitY);
                addRoadLink(startX, startY, endX, endY);
                drawArrow(startX, startY, endX, endY);
            }
        }
    }

    private void drawBuildingRoadConnections(List<Road> roads) {
        if (controller == null) {
            return;
        }

        Map<String, Road> roadsByPosition = new HashMap<>();
        for (Road road : roads) {
            roadsByPosition.put(roadKey(road.getX(), road.getY()), road);
        }

        Map<String, Building> buildingsByPosition = new HashMap<>();
        for (Building building : controller.getBuildings()) {
            buildingsByPosition.put(roadKey(building.getX(), building.getY()), building);
        }

        Set<String> drawn = new HashSet<>();
        for (Road road : roads) {
            for (String exit : road.getExits()) {
                Building target = buildingsByPosition.get(exit);
                if (target == null) {
                    continue;
                }
                Rectangle rect = buildingNodes.get(target.getName());
                if (rect == null) {
                    continue;
                }
                String key = roadKey(road.getX(), road.getY()) + "->" + target.getName();
                if (drawn.add(key)) {
                    drawRoadToBuildingConnector(rect, road.getX(), road.getY());
                }
            }
        }

        for (Building target : controller.getBuildings()) {
            Rectangle targetRect = buildingNodes.get(target.getName());
            if (targetRect == null) {
                continue;
            }
            for (Building source : target.getSources()) {
                if (controller.getTransitLatencyBetween(source.getName(), target.getName()) <= 0) {
                    continue;
                }
                Rectangle sourceRect = buildingNodes.get(source.getName());
                if (sourceRect == null) {
                    continue;
                }
                for (Road road : findAdjacentRoadsThatReachTarget(source, target, roadsByPosition)) {
                    String key = source.getName() + "->" + roadKey(road.getX(), road.getY());
                    if (drawn.add(key)) {
                        drawBuildingToRoadConnector(sourceRect, road.getX(), road.getY());
                    }
                }
            }
        }
    }

    private List<Road> findAdjacentRoadsThatReachTarget(Building source,
                                                        Building target,
                                                        Map<String, Road> roadsByPosition) {
        List<Road> matches = new ArrayList<>();
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int[] dir : dirs) {
            int rx = source.getX() + dir[0];
            int ry = source.getY() + dir[1];
            Road road = roadsByPosition.get(roadKey(rx, ry));
            if (road == null) {
                continue;
            }
            if (roadReachesBuilding(road, target, roadsByPosition)) {
                matches.add(road);
            }
        }
        return matches;
    }

    private boolean roadReachesBuilding(Road startRoad,
                                        Building target,
                                        Map<String, Road> roadsByPosition) {
        String targetKey = roadKey(target.getX(), target.getY());
        Deque<Road> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(startRoad);
        visited.add(roadKey(startRoad.getX(), startRoad.getY()));

        while (!queue.isEmpty()) {
            Road road = queue.removeFirst();
            for (String exit : road.getExits()) {
                if (targetKey.equals(exit)) {
                    return true;
                }
                Road next = roadsByPosition.get(exit);
                if (next == null) {
                    continue;
                }
                String nextKey = roadKey(next.getX(), next.getY());
                if (visited.add(nextKey)) {
                    queue.addLast(next);
                }
            }
        }
        return false;
    }

    private void drawRoadToBuildingConnector(Rectangle building, int roadGridX, int roadGridY) {
        drawBuildingRoadConnector(building, roadGridX, roadGridY, false);
    }

    private void drawBuildingToRoadConnector(Rectangle building, int roadGridX, int roadGridY) {
        drawBuildingRoadConnector(building, roadGridX, roadGridY, true);
    }

    private void drawBuildingRoadConnector(Rectangle building,
                                           int roadGridX,
                                           int roadGridY,
                                           boolean towardRoad) {
        double buildingCenterX = building.getX() + BUILDING_SIZE / 2;
        double buildingCenterY = building.getY() + BUILDING_SIZE / 2;
        double roadCenterX = toCellCenterX(roadGridX);
        double roadCenterY = toCellCenterY(roadGridY);

        double dx = roadCenterX - buildingCenterX;
        double dy = roadCenterY - buildingCenterY;
        double offset = BUILDING_SIZE / 2;

        double startX;
        double startY;
        if (Math.abs(dx) >= Math.abs(dy)) {
            startX = buildingCenterX + Math.signum(dx) * offset;
            startY = buildingCenterY;
        } else {
            startX = buildingCenterX;
            startY = buildingCenterY + Math.signum(dy) * offset;
        }

        addRoadLink(startX, startY, roadCenterX, roadCenterY);
        if (towardRoad) {
            drawArrow(startX, startY, roadCenterX, roadCenterY);
        } else {
            drawArrow(roadCenterX, roadCenterY, startX, startY);
        }
    }

    private double toScreenX(int gridX) {
        return (gridX - gridOriginX + 1) * GRID_SIZE;
    }

    private double toScreenY(int gridY) {
        return (gridY - gridOriginY + 1) * GRID_SIZE;
    }

    private double toBuildingX(int gridX) {
        return toCellCenterX(gridX) - BUILDING_SIZE / 2.0;
    }

    private double toBuildingY(int gridY) {
        return toCellCenterY(gridY) - BUILDING_SIZE / 2.0;
    }

    private double toCellCenterX(int gridX) {
        return toScreenX(gridX) + GRID_SIZE / 2.0;
    }

    private double toCellCenterY(int gridY) {
        return toScreenY(gridY) + GRID_SIZE / 2.0;
    }

    private void updateMapViewport() {
        double previousWidth = mapPane == null ? 0 : mapPane.getPrefWidth();
        double previousHeight = mapPane == null ? 0 : mapPane.getPrefHeight();
        int previousOriginX = gridOriginX;
        int previousOriginY = gridOriginY;
        double previousH = mapScrollPane == null ? 0 : mapScrollPane.getHvalue();
        double previousV = mapScrollPane == null ? 0 : mapScrollPane.getVvalue();
        double viewportWidth = mapScrollPane == null ? 0 : mapScrollPane.getViewportBounds().getWidth();
        double viewportHeight = mapScrollPane == null ? 0 : mapScrollPane.getViewportBounds().getHeight();

        if (controller == null) {
            mapPane.setPrefSize(MAP_WIDTH, MAP_HEIGHT);
            drawGrid();
            return;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;

        for (Building building : controller.getBuildings()) {
            minX = Math.min(minX, building.getX());
            minY = Math.min(minY, building.getY());
            maxX = Math.max(maxX, building.getX());
            maxY = Math.max(maxY, building.getY());
        }

        for (Road road : controller.getRoads()) {
            minX = Math.min(minX, road.getX());
            minY = Math.min(minY, road.getY());
            maxX = Math.max(maxX, road.getX());
            maxY = Math.max(maxY, road.getY());
            for (String exit : road.getExits()) {
                String[] parts = exit.split(",");
                int ex = Integer.parseInt(parts[0]);
                int ey = Integer.parseInt(parts[1]);
                minX = Math.min(minX, ex);
                minY = Math.min(minY, ey);
                maxX = Math.max(maxX, ex);
                maxY = Math.max(maxY, ey);
            }
        }

        if (minX == Integer.MAX_VALUE) {
            minX = 0;
            minY = 0;
            maxX = 0;
            maxY = 0;
        }

        gridOriginX = minX;
        gridOriginY = minY;

        double width = Math.max(MAP_WIDTH, (maxX - minX + 3) * GRID_SIZE);
        double height = Math.max(MAP_HEIGHT, (maxY - minY + 3) * GRID_SIZE);
        mapPane.setPrefSize(width, height);
        mapPane.getChildren().removeIf(node -> GRID_NODE.equals(node.getUserData()));
        drawGrid();

        if (mapScrollPane != null) {
            double oldScrollableWidth = Math.max(0, previousWidth - viewportWidth);
            double oldScrollableHeight = Math.max(0, previousHeight - viewportHeight);
            double oldOffsetX = previousH * oldScrollableWidth;
            double oldOffsetY = previousV * oldScrollableHeight;
            double shiftX = (previousOriginX - gridOriginX) * GRID_SIZE;
            double shiftY = (previousOriginY - gridOriginY) * GRID_SIZE;
            double newScrollableWidth = Math.max(0, width - viewportWidth);
            double newScrollableHeight = Math.max(0, height - viewportHeight);
            double newOffsetX = clamp(oldOffsetX + shiftX, 0, newScrollableWidth);
            double newOffsetY = clamp(oldOffsetY + shiftY, 0, newScrollableHeight);
            double newH = newScrollableWidth == 0 ? 0 : newOffsetX / newScrollableWidth;
            double newV = newScrollableHeight == 0 ? 0 : newOffsetY / newScrollableHeight;
            Platform.runLater(() -> {
                mapScrollPane.setHvalue(newH);
                mapScrollPane.setVvalue(newV);
            });
        }
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Draws an orthogonal, tile-based road path between two buildings.
     */
    private void drawRoadConnection(Rectangle src, Rectangle dst) {
        List<double[]> waypoints = buildRoadWaypoints(src, dst);
        for (int i = 0; i < waypoints.size() - 1; i++) {
            double[] start = waypoints.get(i);
            double[] end = waypoints.get(i + 1);
            drawRoadSegment(start[0], start[1], end[0], end[1]);
        }
    }

    private List<double[]> buildRoadWaypoints(Rectangle src, Rectangle dst) {
        double x1 = src.getX() + BUILDING_SIZE / 2;
        double y1 = src.getY() + BUILDING_SIZE / 2;
        double x2 = dst.getX() + BUILDING_SIZE / 2;
        double y2 = dst.getY() + BUILDING_SIZE / 2;

        List<double[]> points = new ArrayList<>();
        points.add(new double[] { x1, y1 });

        if (x1 != x2) {
            points.add(new double[] { x2, y1 });
        }
        if (y1 != y2) {
            points.add(new double[] { x2, y2 });
        }

        return points;
    }

    private void drawRoadSegment(double x1, double y1, double x2, double y2) {
        double currentX = x1;
        double currentY = y1;
        double stepX = Double.compare(x2, x1) * GRID_SIZE;
        double stepY = Double.compare(y2, y1) * GRID_SIZE;

        addRoadTile(currentX, currentY);

        while (currentX != x2 || currentY != y2) {
            double prevX = currentX;
            double prevY = currentY;
            if (currentX != x2) {
                currentX += stepX;
            } else {
                currentY += stepY;
            }
            addRoadLink(prevX, prevY, currentX, currentY);
            addRoadTile(currentX, currentY);
        }

        drawArrow(x1, y1, x2, y2);
    }

    private void addRoadLink(double x1, double y1, double x2, double y2) {
        Line roadLink = new Line(x1, y1, x2, y2);
        roadLink.setStroke(Color.web("#38424a"));
        roadLink.setStrokeWidth(ROAD_LINK_WIDTH);
        roadLink.setOpacity(0.95);
        roadLink.setUserData(ROAD_NODE);
        mapPane.getChildren().add(roadLink);

        Line roadStripe = new Line(x1, y1, x2, y2);
        roadStripe.setStroke(Color.web("#d8eef7"));
        roadStripe.setStrokeWidth(2.2);
        roadStripe.getStrokeDashArray().addAll(6.0, 8.0);
        roadStripe.setOpacity(0.9);
        roadStripe.setUserData(ROAD_NODE);
        mapPane.getChildren().add(roadStripe);
    }

    private void addRoadTile(double centerX, double centerY) {
        Rectangle road = new Rectangle(
                centerX - ROAD_SIZE / 2,
                centerY - ROAD_SIZE / 2,
                ROAD_SIZE,
                ROAD_SIZE);
        road.setArcWidth(8);
        road.setArcHeight(8);
        road.setFill(Color.web("#2e373e"));
        road.setStroke(Color.web("#d8eef7"));
        road.setStrokeWidth(1.4);
        road.setUserData(ROAD_NODE);
        mapPane.getChildren().add(road);
    }

    private void normalizeLayering() {
        List<Node> snapshot = new ArrayList<>(mapPane.getChildren());
        for (Node node : snapshot) {
            Object userData = node.getUserData();
            if (GRID_NODE.equals(userData)) {
                node.toBack();
            } else if (!ROAD_NODE.equals(userData)) {
                node.toFront();
            }
        }
    }

    private String roadKey(int x, int y) {
        return x + "," + y;
    }

    /**
     * Draws arrow heads.
     */
    private void drawArrow(double x1, double y1, double x2, double y2) {
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double size = 8;
        double tipX = x2 - Math.cos(angle) * 8;
        double tipY = y2 - Math.sin(angle) * 8;

        Polygon arrow = new Polygon(
                tipX, tipY,
                tipX - size * Math.cos(angle - Math.PI / 6),
                tipY - size * Math.sin(angle - Math.PI / 6),
                tipX - size * Math.cos(angle + Math.PI / 6),
                tipY - size * Math.sin(angle + Math.PI / 6)
        );

        arrow.setFill(Color.web("#f4c542"));
        arrow.setUserData(ROAD_NODE);
        mapPane.getChildren().add(arrow);
    }

    /**
     * Redirects System.out to GUI log area.
     */
    private void redirectOutput(TextArea logArea) {
        java.io.PrintStream ps = new java.io.PrintStream(new java.io.OutputStream() {
            @Override
            public void write(int b) {
                char ch = (char) b;
                Platform.runLater(() -> {
                    logArea.appendText(String.valueOf(ch));
                    captureLogChar(ch);
                });
            }
        });

        System.setOut(ps);
        System.setErr(ps);
    }

    private void refreshCycleDisplay() {
        if (cycleLabel != null && controller != null) {
            cycleLabel.setText("Cycle: " + controller.getCurrentCycle());
        }
    }

    private void refreshTransportSummary() {
        if (transportLabel == null || controller == null) {
            return;
        }
        int roadCount = controller.getRoads().size();
        if (roadCount > 0) {
            transportLabel.setText("Transport: " + roadCount + " road tile(s) active");
        }
    }

    private void captureLogChar(char ch) {
        if (ch == '\r') {
            return;
        }
        if (ch == '\n') {
            processLogLine(logLineBuffer.toString());
            logLineBuffer.setLength(0);
            return;
        }
        logLineBuffer.append(ch);
    }

    private void processLogLine(String line) {
        String summary = summarizeTransportEvent(line);
        if (summary != null) {
            setTransportStatus(summary);
        }
    }

    private String summarizeTransportEvent(String line) {
        if (line == null) {
            return null;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("[connect]")) {
            return "Transport: " + trimmed.substring("[connect]".length()).trim();
        }
        if (trimmed.startsWith("[disconnect]")) {
            return "Transport: " + trimmed.substring("[disconnect]".length()).trim() + " disconnected";
        }
        if (trimmed.startsWith("[remove complete]")) {
            return "Transport: " + trimmed.substring("[remove complete]".length()).trim() + " removed";
        }
        if (trimmed.startsWith("[remove]")) {
            return "Transport: " + trimmed.substring("[remove]".length()).trim();
        }
        if (trimmed.startsWith("[in transit]")) {
            return "Transport: item in transit";
        }
        if (trimmed.startsWith("[ingredient delivered]")) {
            return "Transport: ingredient delivered";
        }
        if (trimmed.startsWith("[order complete]")) {
            return "Transport: order completed";
        }
        if (trimmed.startsWith("Simulation completed")) {
            return "Transport: all deliveries completed";
        }
        return null;
    }

    private void setStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }

    private void setTransportStatus(String message) {
        if (transportLabel != null) {
            transportLabel.setText(message);
        }
    }

    public static void main(String[] args) {
        if (System.getProperty("test.env") != null) return;
        launch(args);
    }
}
