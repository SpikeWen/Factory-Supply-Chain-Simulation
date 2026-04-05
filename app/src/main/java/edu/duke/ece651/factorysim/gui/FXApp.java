package edu.duke.ece651.factorysim.gui;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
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
    private static final double BUILDING_SIZE = 40;
    private static final double ROAD_SIZE = 14;
    private static final String GRID_NODE = "grid";
    private static final String ROAD_NODE = "road";

    private SimulationController controller;
    private Pane mapPane;
    private Label cycleLabel;
    private Label statusLabel;

    private Building selectedSrc = null;
    private Rectangle selectedRect = null;

    private List<String[]> connections = new ArrayList<>();
    private Map<String, Rectangle> buildingNodes = new HashMap<>();

    private ComboBox<String> srcBox = new ComboBox<>();
    private ComboBox<String> dstBox = new ComboBox<>();
    private ComboBox<String> requestBox = new ComboBox<>();

    private TextArea logArea;

    /**
     * Entry point for JavaFX application.
     */
    @Override
    public void start(Stage stage) {
        String inputFile = resolveInputFile();

        buildUI(stage);

        controller = createController(inputFile);

        drawBuildings();
        initDropdowns();
        refreshCycleDisplay();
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

        VBox header = new VBox(6, title, cycleLabel, statusLabel);
        header.setPadding(new Insets(10));
        root.setTop(header);

        mapPane = new Pane();
        mapPane.setStyle("-fx-background-color: #f8f8f8;");
        root.setCenter(mapPane);

        drawGrid();

        VBox rightPanel = new VBox(10);
        rightPanel.setPadding(new Insets(10));
        rightPanel.setPrefWidth(260);

        // ===== Step & Finish =====
        TextField stepInput = new TextField("1");
        Button stepBtn = new Button("Step");
        Button finishBtn = new Button("Finish Simulation");

        stepBtn.setOnAction(e -> {
            try {
                int n = Integer.parseInt(stepInput.getText());
                if (n <= 0) {
                    setStatus("Step count must be positive");
                    return;
                }
                controller.step(n);
                refreshCycleDisplay();
                setStatus("Advanced simulation by " + n + " cycle(s)");
            } catch (Exception ex) {
                setStatus("Invalid step count");
            }
        });

        finishBtn.setOnAction(e -> {
            controller.finish();
            refreshCycleDisplay();
            setStatus("Simulation finished");
        });

        // ===== Request =====
        TextField itemField = new TextField();
        itemField.setPromptText("Enter item");

        Button requestBtn = new Button("Request");

        requestBtn.setOnAction(e -> {
            String raw = itemField.getText();
            String building = requestBox.getValue();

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
            setStatus("Requested '" + item + "' from '" + building + "'");
        });

        // ===== Connect =====
        Button connectBtn = new Button("Connect");

        connectBtn.setOnAction(e -> {
            String src = srcBox.getValue();
            String dst = dstBox.getValue();

            if (src == null || dst == null || src.equals(dst)) {
                setStatus("Choose two different buildings to connect");
                return;
            }

            controller.connect(src, dst);
            addConnection(src, dst);
            redrawConnections();
            setStatus("Connection requested: " + src + " -> " + dst);
        });

        // ===== Verbosity =====
        HBox verboseBox = new HBox(5);
        Button v0 = new Button("0");
        Button v1 = new Button("1");
        Button v2 = new Button("2");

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
                new Label("Connect"),
                srcBox, dstBox, connectBtn,
                new Label("Verbosity"),
                verboseBox
        );

        root.setRight(rightPanel);

        // ===== Log Area =====
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(120);
        root.setBottom(logArea);

        // IMPORTANT: redirect output BEFORE simulation is created
        redirectOutput(logArea);

        Scene scene = new Scene(root, MAP_WIDTH, MAP_HEIGHT);
        stage.setTitle("Factory Simulation");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Initializes dropdowns after controller is ready.
     */
    private void initDropdowns() {
        for (Building b : controller.getBuildings()) {
            srcBox.getItems().add(b.getName());
            dstBox.getItems().add(b.getName());
            requestBox.getItems().add(b.getName());
        }
    }

    /**
     * Draws grid background.
     */
    private void drawGrid() {
        for (int x = 0; x < MAP_WIDTH; x += GRID_SIZE) {
            Line line = new Line(x, 0, x, MAP_HEIGHT);
            line.setStroke(Color.LIGHTGRAY);
            line.setUserData(GRID_NODE);
            mapPane.getChildren().add(line);
        }
        for (int y = 0; y < MAP_HEIGHT; y += GRID_SIZE) {
            Line line = new Line(0, y, MAP_WIDTH, y);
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
        int i = 0;

        for (Building b : buildings) {
            double x = b.getX() * GRID_SIZE;
            double y = b.getY() * GRID_SIZE;

            Rectangle rect = new Rectangle(x, y, BUILDING_SIZE, BUILDING_SIZE);
            rect.setFill(getColor(b));

            Label name = new Label(b.getName());
            name.setLayoutX(x);
            name.setLayoutY(y - 15);

            Label coords = new Label("(" + b.getX() + ", " + b.getY() + ")");
            coords.setStyle("-fx-font-size: 10px; -fx-text-fill: #555555;");
            coords.setLayoutX(x);
            coords.setLayoutY(y + BUILDING_SIZE + 2);

            Tooltip tooltip = new Tooltip(b.getName() + " @ (" + b.getX() + ", " + b.getY() + ")");
            Tooltip.install(rect, tooltip);

            rect.setOnMouseClicked(e -> handleClick(b, rect));

            mapPane.getChildren().addAll(rect, name, coords);
            buildingNodes.put(b.getName(), rect);

            i++;
        }
    }

    /**
     * Color mapping for buildings.
     */
    private Color getColor(Building b) {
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
                controller.connect(selectedSrc.getName(), dst);
                addConnection(selectedSrc.getName(), dst);
                redrawConnections();
                setStatus("Connection requested: " + selectedSrc.getName() + " -> " + dst);
            } else {
                setStatus("Choose a different destination building");
            }

            selectedSrc = null;
        }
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
        mapPane.getChildren().removeIf(node ->
                GRID_NODE.equals(node.getUserData()) || ROAD_NODE.equals(node.getUserData()));

        drawGrid();

        for (String[] conn : connections) {
            Rectangle r1 = buildingNodes.get(conn[0]);
            Rectangle r2 = buildingNodes.get(conn[1]);

            if (r1 != null && r2 != null) {
                drawRoadConnection(r1, r2);
            }
        }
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
            if (currentX != x2) {
                currentX += stepX;
            } else {
                currentY += stepY;
            }
            addRoadTile(currentX, currentY);
        }

        drawArrow(x1, y1, x2, y2);
    }

    private void addRoadTile(double centerX, double centerY) {
        Rectangle road = new Rectangle(
                centerX - ROAD_SIZE / 2,
                centerY - ROAD_SIZE / 2,
                ROAD_SIZE,
                ROAD_SIZE);
        road.setArcWidth(4);
        road.setArcHeight(4);
        road.setFill(Color.DARKSLATEGRAY);
        road.setStroke(Color.web("#d9f0ff"));
        road.setStrokeWidth(1.2);
        road.setUserData(ROAD_NODE);
        mapPane.getChildren().add(road);
    }

    /**
     * Draws arrow heads.
     */
    private void drawArrow(double x1, double y1, double x2, double y2) {
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double size = 10;

        Polygon arrow = new Polygon(
                x2, y2,
                x2 - size * Math.cos(angle - Math.PI / 6),
                y2 - size * Math.sin(angle - Math.PI / 6),
                x2 - size * Math.cos(angle + Math.PI / 6),
                y2 - size * Math.sin(angle + Math.PI / 6)
        );

        arrow.setFill(Color.BLACK);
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
                Platform.runLater(() ->
                        logArea.appendText(String.valueOf((char) b))
                );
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

    private void setStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }

    public static void main(String[] args) {
        if (System.getProperty("test.env") != null) return;
        launch(args);
    }
}
