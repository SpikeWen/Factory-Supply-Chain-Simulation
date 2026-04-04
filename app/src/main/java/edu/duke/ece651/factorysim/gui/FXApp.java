package edu.duke.ece651.factorysim.gui;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.application.Application;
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

    private SimulationController controller;
    private Pane mapPane;

    private Building selectedSrc = null;
    private Rectangle selectedRect = null;

    private List<String[]> connections = new ArrayList<>();
    private Map<String, Rectangle> buildingNodes = new HashMap<>();

    private ComboBox<String> srcBox = new ComboBox<>();
    private ComboBox<String> dstBox = new ComboBox<>();
    private ComboBox<String> requestBox = new ComboBox<>();

    @Override
    public void start(Stage stage) {
        String inputFile = resolveInputFile();
    controller = createController(inputFile);

    if (System.getenv("CI") != null) {
        mapPane = new Pane();
        connections = new ArrayList<>();
        buildingNodes = new HashMap<>();
        srcBox = new ComboBox<>();
        dstBox = new ComboBox<>();
        requestBox = new ComboBox<>();

        initDropdowns();
        drawBuildings();
        return;
    }

    buildUI(stage);
    }

    protected String resolveInputFile() {
        return getParameters().getRaw().get(0);
    }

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

    protected void buildUI(Stage stage) {
        BorderPane root = new BorderPane();

        Label title = new Label("Factory Simulation");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        title.setPadding(new Insets(10));
        root.setTop(title);

        mapPane = new Pane();
        mapPane.setStyle("-fx-background-color: #f8f8f8;");
        root.setCenter(mapPane);

        drawGrid();
        drawBuildings();
        initDropdowns();

        VBox rightPanel = new VBox(10);
        rightPanel.setPadding(new Insets(10));
        rightPanel.setPrefWidth(260);

        TextField stepInput = new TextField("1");
        Button stepBtn = new Button("Step");
        Button finishBtn = new Button("Finish Simulation");

        stepBtn.setOnAction(e -> {
            try {
                int n = Integer.parseInt(stepInput.getText());
                controller.step(n);
            } catch (Exception ex) {
                System.out.println("Invalid step");
            }
        });

        finishBtn.setOnAction(e -> controller.finish());

        TextField itemField = new TextField();
        Button requestBtn = new Button("Request");

        requestBtn.setOnAction(e ->
                controller.request(itemField.getText(), requestBox.getValue())
        );

        Button connectBtn = new Button("Connect");

        connectBtn.setOnAction(e -> {
            String src = srcBox.getValue();
            String dst = dstBox.getValue();

            if (src == null || dst == null || src.equals(dst)) {
                System.out.println("Invalid connection");
                return;
            }

            controller.connect(src, dst);
            connections.add(new String[]{src, dst});
            redrawConnections();
        });

        HBox verboseBox = new HBox(5);
        Button v0 = new Button("0");
        Button v1 = new Button("1");
        Button v2 = new Button("2");

        v0.setOnAction(e -> controller.setVerbosity(0));
        v1.setOnAction(e -> controller.setVerbosity(1));
        v2.setOnAction(e -> controller.setVerbosity(2));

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

        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(120);
        root.setBottom(logArea);

        redirectOutput(logArea);

        Scene scene = new Scene(root, 1000, 700);
        stage.setTitle("Factory Simulation");
        stage.setScene(scene);
        stage.show();
    }

    private void initDropdowns() {
        for (Building b : controller.getBuildings()) {
            srcBox.getItems().add(b.getName());
            dstBox.getItems().add(b.getName());
            requestBox.getItems().add(b.getName());
        }
    }

    private void drawGrid() {
        int size = 50;
        for (int x = 0; x < 1000; x += size) {
            Line l = new Line(x, 0, x, 700);
            l.setStroke(Color.LIGHTGRAY);
            mapPane.getChildren().add(l);
        }
        for (int y = 0; y < 700; y += size) {
            Line l = new Line(0, y, 1000, y);
            l.setStroke(Color.LIGHTGRAY);
            mapPane.getChildren().add(l);
        }
    }

    private void drawBuildings() {
        List<Building> buildings = controller.getBuildings();
        int i = 0;

        for (Building b : buildings) {
            double x;
            double y;

            if (b.getX() == 0 && b.getY() == 0) {
                x = 50 + (i % 6) * 100;
                y = 50 + (i / 6) * 100;
            } else {
                x = b.getX() * 50;
                y = b.getY() * 50;
            }

            Rectangle rect = new Rectangle(x, y, 40, 40);
            rect.setFill(getColor(b));

            Label name = new Label(b.getName());
            name.setLayoutX(x);
            name.setLayoutY(y - 15);

            try {
                Tooltip.install(rect, new Tooltip(b.getName()));
            } catch (Throwable ignored) {
            }

            rect.setOnMouseClicked(e -> handleClick(b, rect));

            mapPane.getChildren().addAll(rect, name);
            buildingNodes.put(b.getName(), rect);

            i++;
        }
    }

    private Color getColor(Building b) {
        String type = b.getClass().getSimpleName().toLowerCase();

        if (type.contains("mine")) return Color.ORANGE;
        if (type.contains("factory")) return Color.CORNFLOWERBLUE;
        if (type.contains("storage")) return Color.GOLD;

        return Color.GRAY;
    }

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
        } else {
            String dst = b.getName();
            dstBox.setValue(dst);

            if (!selectedSrc.getName().equals(dst)) {
                controller.connect(selectedSrc.getName(), dst);
                connections.add(new String[]{selectedSrc.getName(), dst});
                redrawConnections();
            }

            selectedSrc = null;
        }
    }

    private void redrawConnections() {
        mapPane.getChildren().removeIf(node ->
                node instanceof Line || node instanceof Polygon
        );

        drawGrid();

        for (String[] conn : connections) {
            Rectangle r1 = buildingNodes.get(conn[0]);
            Rectangle r2 = buildingNodes.get(conn[1]);

            if (r1 != null && r2 != null) {
                double x1 = r1.getX() + 20;
                double y1 = r1.getY() + 20;
                double x2 = r2.getX() + 20;
                double y2 = r2.getY() + 20;

                Line line = new Line(x1, y1, x2, y2);
                mapPane.getChildren().add(line);

                drawArrow(x1, y1, x2, y2);
            }
        }
    }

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
        mapPane.getChildren().add(arrow);
    }

    private void redirectOutput(TextArea logArea) {
        System.setOut(new java.io.PrintStream(new java.io.OutputStream() {
            @Override
            public void write(int b) {
                logArea.appendText(String.valueOf((char) b));
            }
        }));
    }

    public static void main(String[] args) {
      if (System.getenv("CI") != null) return;
      if (System.getProperty("test.env") != null) {
        return;
      }
    launch(args);
    }
}
