package edu.duke.ece651.factorysim.gui;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Glow;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FXApp extends Application {
    private static final int MAP_WIDTH = 1000;
    private static final int MAP_HEIGHT = 700;
    private static final int GRID_SIZE = 58;
    private static final int BUILDING_SIZE = 44;
    private static final int ROAD_SIZE = 18;
    private static final int ROAD_LINK_WIDTH = 12;
    private static final String GRID_NODE = "grid";
    private static final String ROAD_NODE = "road";
    private static final String BUILDING_NODE = "building";
    private static final String CARGO_NODE = "cargo";
    private static final String DEFAULT_POLICY_TARGET = "default";
    private static final String ALL_POLICY_TARGET = "*";
    private static final String REQUEST_POLICY_TYPE = "request";
    private static final String SOURCE_POLICY_TYPE = "source";
    private static final int BUTTON_PRIMARY = 1;
    private static final int BUTTON_SECONDARY = 2;
    private static final int BUTTON_DANGER = 3;
    private static final int BUTTON_WARNING = 4;
    private static final int BUTTON_CHIP = 5;
    private static final Pattern IN_TRANSIT_PATTERN = Pattern.compile(
            "^\\[in transit\\]:\\s+(.+?)\\s+from\\s+(.+?)\\s+to\\s+(.+?),\\s+arrives at cycle\\s+(\\d+)$");
    private static final Pattern DELIVERED_PATTERN = Pattern.compile(
            "^\\[ingredient delivered\\]:\\s+(.+?)\\s+to\\s+(.+?)\\s+from\\s+(.+?)\\s+on cycle\\s+(\\d+)$");

    private SimulationController controller;
    private Pane mapPane;
    private ScrollPane mapScrollPane;
    private Label cycleLabel;
    private Label statusLabel;
    private Label transportLabel;
    private Label constructionLabel;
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
    private ComboBox<String> policyTargetBox = new ComboBox<>();
    private ComboBox<String> policyTypeBox = new ComboBox<>();
    private ComboBox<String> policyValueBox = new ComboBox<>();
    private ComboBox<String> realtimeRateBox = new ComboBox<>();
    private Button realtimeToggleBtn;

    private TextArea logArea;
    private VBox logMessagesBox;
    private ScrollPane logMessagesScroll;
    private final StringBuilder logLineBuffer = new StringBuilder();
    private Timeline realtimeTimeline;
    private boolean realtimeRunning = false;
    private int realtimeStepsPerSecond = 1;
    private final Map<String, Deque<TransitAnimation>> activeTransitAnimations = new HashMap<>();

    private static final class TransitEvent {
        private final String itemName;
        private final String sourceName;
        private final String targetName;
        private final int cycle;

        private TransitEvent(String itemName, String sourceName, String targetName, int cycle) {
            this.itemName = itemName;
            this.sourceName = sourceName;
            this.targetName = targetName;
            this.cycle = cycle;
        }
    }

    private static final class TransitAnimation {
        private final Node node;
        private final Timeline timeline;

        private TransitAnimation(Node node, Timeline timeline) {
            this.node = node;
            this.timeline = timeline;
        }
    }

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
        initPolicyControls();
        initRealtimeControls();
        redrawConnections();
        refreshCycleDisplay();
        refreshTransportSummary();
        refreshConstructionSummary();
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
        root.getStyleClass().add("app-root");

        // ---------- Top bar (compact, holds verbosity chips + cycle badge) ----------
        Label title = new Label("Factory Simulation");
        title.getStyleClass().add("topbar-title");

        cycleLabel = new Label("Cycle: 0");
        cycleLabel.getStyleClass().add("cycle-badge");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        // Verbosity chip row (moved from right panel)
        Label verboseTitle = new Label("Verbosity:");
        verboseTitle.getStyleClass().add("topbar-hint");
        Button v0 = new Button("0");
        Button v1 = new Button("1");
        Button v2 = new Button("2");
        styleButton(v0, BUTTON_CHIP);
        styleButton(v1, BUTTON_CHIP);
        styleButton(v2, BUTTON_CHIP);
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
        HBox verboseBox = new HBox(6, verboseTitle, v0, v1, v2);
        verboseBox.setAlignment(Pos.CENTER);

        HBox topbar = new HBox(10, title, topSpacer, verboseBox, cycleLabel);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.getStyleClass().add("topbar");
        root.setTop(topbar);

        // ---------- Status / transport labels (go inside status dock below map)
        // ----------
        statusLabel = new Label("Loading simulation...");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("status-strip");
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        transportLabel = new Label("Transport: waiting for events");
        transportLabel.setWrapText(true);
        transportLabel.getStyleClass().add("transport-strip");
        transportLabel.setMaxWidth(Double.MAX_VALUE);

        constructionLabel = new Label("Construction: robots unavailable");
        constructionLabel.setWrapText(true);
        constructionLabel.getStyleClass().add("status-strip");
        constructionLabel.setMaxWidth(Double.MAX_VALUE);

        // ---------- Map ----------
        mapPane = new Pane();
        mapPane.setPrefSize(MAP_WIDTH, MAP_HEIGHT);
        mapPane.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        mapPane.getStyleClass().add("map-pane");
        mapPane.setCursor(Cursor.DEFAULT);
        // Redraw the grid whenever the pane is resized so the grid always
        // fills the viewport (no blank area on the right/bottom in fullscreen).
        mapPane.widthProperty().addListener((obs, oldV, newV) -> redrawGridOnly());
        mapPane.heightProperty().addListener((obs, oldV, newV) -> redrawGridOnly());
        mapScrollPane = new ScrollPane(mapPane);
        mapScrollPane.setPannable(true);
        // Fit true means "stretch content to viewport if viewport is larger" —
        // combined with a min size of MAP_WIDTH x MAP_HEIGHT, this gives us:
        // • viewport >= map: content stretches to fill, no blank space in fullscreen
        // • viewport < map: content keeps min size, scrollbars appear in both axes
        mapScrollPane.setFitToHeight(false);
        mapScrollPane.setFitToWidth(false);
        mapScrollPane.setMinWidth(0);
        mapScrollPane.setMinHeight(0);
        mapScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        mapScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        mapScrollPane.getStyleClass().add("map-scroll");
        mapScrollPane.viewportBoundsProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null && newValue.getWidth() > 0 && newValue.getHeight() > 0) {
                updateMapViewport();
            }
        });

        // ---------- Inputs / buttons ----------
        TextField stepInput = new TextField("1");
        stepInput.setCursor(Cursor.TEXT);
        stepInput.setPromptText("Cycles");
        styleTextInput(stepInput);

        Button stepBtn = new Button("Step");
        Button finishBtn = new Button("Finish Simulation");
        realtimeToggleBtn = new Button("Start Real-Time");
        styleButton(stepBtn, BUTTON_PRIMARY);
        styleButton(finishBtn, BUTTON_WARNING);
        styleButton(realtimeToggleBtn, BUTTON_PRIMARY);

        stepBtn.setOnAction(e -> handleStepAction(stepInput.getText()));
        finishBtn.setOnAction(e -> handleFinishAction());
        realtimeToggleBtn.setOnAction(e -> handleRealtimeToggleAction(realtimeRateBox.getValue()));
        realtimeRateBox.setOnAction(e -> handleRealtimeRateSelection(realtimeRateBox.getValue()));
        styleComboBox(realtimeRateBox);

        TextField itemField = new TextField();
        itemField.setPromptText("Enter item");
        itemField.setCursor(Cursor.TEXT);
        styleTextInput(itemField);

        Button requestBtn = new Button("Request");
        styleButton(requestBtn, BUTTON_PRIMARY);
        requestBtn.setOnAction(e -> handleRequestAction(itemField.getText(), requestBox.getValue()));

        TextField buildNameField = new TextField();
        buildNameField.setPromptText("New building name");
        TextField buildXField = new TextField();
        buildXField.setPromptText("x");
        TextField buildYField = new TextField();
        buildYField.setPromptText("y");
        styleTextInput(buildNameField);
        styleTextInput(buildXField);
        styleTextInput(buildYField);
        HBox.setHgrow(buildXField, Priority.ALWAYS);
        HBox.setHgrow(buildYField, Priority.ALWAYS);

        Button buildBtn = new Button("Build");
        styleButton(buildBtn, BUTTON_PRIMARY);
        buildBtn.setOnAction(e -> handleBuildAction(buildNameField.getText(), buildTypeBox.getValue(),
                buildXField.getText(), buildYField.getText()));

        Button connectBtn = new Button("Connect");
        styleButton(connectBtn, BUTTON_PRIMARY);
        connectBtn.setOnAction(e -> handleConnectAction(srcBox.getValue(), dstBox.getValue()));

        Button disconnectBtn = new Button("Disconnect");
        styleButton(disconnectBtn, BUTTON_DANGER);
        disconnectBtn
                .setOnAction(e -> handleDisconnectAction(disconnectSrcBox.getValue(), disconnectDstBox.getValue()));

        Button removeBtn = new Button("Remove Building");
        styleButton(removeBtn, BUTTON_DANGER);
        removeBtn.setOnAction(e -> handleRemoveAction(removeBox.getValue()));

        Button applyPolicyBtn = new Button("Apply Policy");
        styleButton(applyPolicyBtn, BUTTON_PRIMARY);
        policyTypeBox.setOnAction(e -> refreshPolicyValueChoices(policyTypeBox.getValue()));
        applyPolicyBtn.setOnAction(e -> handleApplyPolicyAction(
                policyTypeBox.getValue(),
                policyValueBox.getValue(),
                policyTargetBox.getValue()));

        for (ComboBox<String> box : List.of(srcBox, dstBox, disconnectSrcBox, disconnectDstBox,
                removeBox, requestBox, buildTypeBox, policyTargetBox, policyTypeBox, policyValueBox)) {
            styleComboBox(box);
        }

        // ---------- Log area (compact) ----------
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.getStyleClass().add("log-area");
        logArea.setPromptText("Simulation log will appear here…");
        logArea.setPrefRowCount(4);
        logArea.setPrefHeight(90);
        logArea.setMinHeight(92);
        logArea.setMaxHeight(140);
        logArea.setManaged(false);
        logArea.setVisible(false);

        logMessagesBox = new VBox(4);
        logMessagesBox.getStyleClass().add("log-message-list");
        logMessagesScroll = new ScrollPane(logMessagesBox);
        logMessagesScroll.setFitToWidth(true);
        logMessagesScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        logMessagesScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        logMessagesScroll.getStyleClass().add("log-message-scroll");
        logMessagesScroll.setPrefHeight(114);
        logMessagesScroll.setMinHeight(102);
        logMessagesScroll.setMaxHeight(154);

        // ---------- Side panel cards ----------
        HBox stepRow = new HBox(8, stepInput, stepBtn);
        HBox.setHgrow(stepInput, Priority.ALWAYS);
        VBox simCard = buildCard("SIMULATION CONTROL",
                labeledField("Advance by cycles", stepRow),
                finishBtn);

        VBox realtimeCard = buildCard("REAL-TIME",
                labeledField("Steps per second", realtimeRateBox),
                realtimeToggleBtn);

        VBox requestCard = buildCard("REQUEST ITEM",
                labeledField("Receiver", requestBox),
                labeledField("Item", itemField),
                requestBtn);

        HBox xyRow = new HBox(8, buildXField, buildYField);
        VBox buildingCard = buildCard("BUILD BUILDING",
                labeledField("Name", buildNameField),
                labeledField("Type", buildTypeBox),
                labeledField("Coordinates", xyRow),
                buildBtn);

        VBox connectCard = buildCard("CONNECT",
                labeledField("Source", srcBox),
                labeledField("Destination", dstBox),
                connectBtn);

        VBox disconnectCard = buildCard("DISCONNECT",
                labeledField("Source", disconnectSrcBox),
                labeledField("Destination", disconnectDstBox),
                disconnectBtn);

        VBox removeCard = buildCard("REMOVE BUILDING",
                labeledField("Building", removeBox),
                removeBtn);

        VBox policyCard = buildCard("POLICIES",
                labeledField("Target", policyTargetBox),
                labeledField("Type", policyTypeBox),
                labeledField("Value", policyValueBox),
                applyPolicyBtn);

        VBox rightPanel = new VBox(7,
                simCard, realtimeCard, requestCard, buildingCard,
                connectCard, disconnectCard, removeCard, policyCard);
        rightPanel.getStyleClass().add("side-panel");
        rightPanel.setPrefWidth(316);

        ScrollPane rightScrollPane = new ScrollPane(rightPanel);
        rightScrollPane.setFitToWidth(true);
        rightScrollPane.setPrefWidth(344);
        rightScrollPane.setMinWidth(344);
        rightScrollPane.setMaxWidth(356);
        rightScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // Always show the vertical scrollbar so users discover hidden cards.
        rightScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        rightScrollPane.getStyleClass().add("side-scroll");
        VBox.setVgrow(rightScrollPane, Priority.ALWAYS);

        // ---------- Status / log dock (compact, under the map) ----------
        Label logTitle = new Label("Status & Messages");
        logTitle.getStyleClass().add("status-dock-title");

        VBox statusDock = new VBox(10, logTitle, logMessagesScroll,
                statusLabel, transportLabel, constructionLabel);
        statusDock.getStyleClass().add("status-dock");
        statusDock.setMinHeight(Region.USE_PREF_SIZE);

        // ---------- Left column: map (grows) + status dock (fixed) ----------
        VBox.setVgrow(mapScrollPane, Priority.ALWAYS);
        VBox leftColumn = new VBox(10, mapScrollPane, statusDock);
        leftColumn.getStyleClass().add("left-column");
        leftColumn.setMinWidth(0);
        HBox.setHgrow(leftColumn, Priority.ALWAYS);

        // ---------- Content: left column + right panel (both full height) ----------
        HBox content = new HBox(10, leftColumn, rightScrollPane);
        content.getStyleClass().add("content-area");
        root.setCenter(content);

        redirectOutput(logArea);

        Scene scene = new Scene(root, 1280, 820);
        scene.setCursor(Cursor.DEFAULT);
        String css = getClass().getResource("/styles/factory-sim.css") == null
                ? null
                : getClass().getResource("/styles/factory-sim.css").toExternalForm();
        if (css != null) {
            scene.getStylesheets().add(css);
        }
        stage.setTitle("Factory Simulation");
        stage.setScene(scene);
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        stage.setOnCloseRequest(e -> stopRealtimeSimulation(false));
        stage.show();
    }

    private Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("card-title");
        return label;
    }

    private VBox buildCard(String title, Node... nodes) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        card.getChildren().add(sectionTitle(title));
        card.getChildren().addAll(nodes);
        for (Node node : nodes) {
            if (node instanceof Button) {
                Button btn = (Button) node;
                btn.setMaxWidth(Double.MAX_VALUE);
            }
        }
        return card;
    }

    private VBox labeledField(String labelText, Node field) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(2, label, field);
        if (field instanceof Region) {
            Region region = (Region) field;
            region.setMaxWidth(Double.MAX_VALUE);
        }
        VBox.setVgrow(field, Priority.NEVER);
        return box;
    }

    private void styleTextInput(TextField field) {
        field.setPrefHeight(28);
        field.setMaxWidth(Double.MAX_VALUE);
    }

    private void styleComboBox(ComboBox<String> comboBox) {
        comboBox.setPrefHeight(28);
        comboBox.setMaxWidth(Double.MAX_VALUE);
        comboBox.setCursor(Cursor.HAND);
    }

    private void styleButton(Button button, int kind) {
        button.setCursor(Cursor.HAND);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(30);
        switch (kind) {
            case BUTTON_PRIMARY:
                button.getStyleClass().add("btn-primary");
                break;
            case BUTTON_SECONDARY:
                button.getStyleClass().add("btn-secondary");
                break;
            case BUTTON_DANGER:
                button.getStyleClass().add("btn-danger");
                break;
            case BUTTON_WARNING:
                button.getStyleClass().add("btn-warning");
                break;
            case BUTTON_CHIP:
                button.getStyleClass().add("btn-chip");
                button.setPrefHeight(28);
                button.setMaxWidth(Region.USE_COMPUTED_SIZE);
                break;
            default:
                button.getStyleClass().add("btn-primary");
                break;
        }
    }

    /**
     * Initializes dropdowns after controller is ready.
     */
    private void initDropdowns() {
        String previousSrc = srcBox.getValue();
        String previousDst = dstBox.getValue();
        String previousDisconnectSrc = disconnectSrcBox.getValue();
        String previousDisconnectDst = disconnectDstBox.getValue();
        String previousRemove = removeBox.getValue();
        String previousRequest = requestBox.getValue();
        String previousPolicyTarget = policyTargetBox.getValue();
        String previousBuildType = buildTypeBox.getValue();
        srcBox.getItems().clear();
        dstBox.getItems().clear();
        disconnectSrcBox.getItems().clear();
        disconnectDstBox.getItems().clear();
        removeBox.getItems().clear();
        requestBox.getItems().clear();
        buildTypeBox.getItems().clear();
        policyTargetBox.getItems().clear();
        policyTargetBox.getItems().add(DEFAULT_POLICY_TARGET);
        policyTargetBox.getItems().add(ALL_POLICY_TARGET);
        for (Building b : controller.getBuildings()) {
            srcBox.getItems().add(b.getName());
            dstBox.getItems().add(b.getName());
            disconnectSrcBox.getItems().add(b.getName());
            disconnectDstBox.getItems().add(b.getName());
            removeBox.getItems().add(b.getName());
            requestBox.getItems().add(b.getName());
            policyTargetBox.getItems().add(b.getName());
        }
        for (BuildableBuildingType type : controller.getBuildableBuildingTypes()) {
            buildTypeBox.getItems().add(type.getName());
        }
        restoreSelection(srcBox, previousSrc);
        restoreSelection(dstBox, previousDst);
        restoreSelection(disconnectSrcBox, previousDisconnectSrc);
        restoreSelection(disconnectDstBox, previousDisconnectDst);
        restoreSelection(removeBox, previousRemove);
        restoreSelection(requestBox, previousRequest);
        restoreSelection(policyTargetBox, previousPolicyTarget == null ? DEFAULT_POLICY_TARGET : previousPolicyTarget);
        restoreSelection(buildTypeBox, previousBuildType);
    }

    private void initPolicyControls() {
        if (policyTypeBox.getItems().isEmpty()) {
            policyTypeBox.getItems().addAll(REQUEST_POLICY_TYPE, SOURCE_POLICY_TYPE);
        }
        if (policyTypeBox.getValue() == null) {
            policyTypeBox.setValue(REQUEST_POLICY_TYPE);
        }
        refreshPolicyValueChoices(policyTypeBox.getValue());
        if (policyTargetBox.getValue() == null) {
            policyTargetBox.setValue(DEFAULT_POLICY_TARGET);
        }
    }

    private void initRealtimeControls() {
        if (realtimeRateBox.getItems().isEmpty()) {
            realtimeRateBox.getItems().addAll("1", "2", "5", "10", "20", "50", "100");
        }
        if (realtimeRateBox.getValue() == null) {
            realtimeRateBox.setValue(String.valueOf(realtimeStepsPerSecond));
        }
        updateRealtimeToggleLabel();
    }

    private void refreshPolicyValueChoices(String policyType) {
        if (policyValueBox == null) {
            return;
        }
        String previousValue = policyValueBox.getValue();
        policyValueBox.getItems().clear();
        policyValueBox.getItems().add(DEFAULT_POLICY_TARGET);
        if (REQUEST_POLICY_TYPE.equals(policyType)) {
            for (RequestPolicy policy : RequestPolicy.values()) {
                policyValueBox.getItems().add(policy.getDisplayName());
            }
        } else {
            for (SourcePolicy policy : SourcePolicy.values()) {
                policyValueBox.getItems().add(policy.getDisplayName());
            }
        }
        restoreSelection(policyValueBox, previousValue == null ? DEFAULT_POLICY_TARGET : previousValue);
    }

    private void restoreSelection(ComboBox<String> comboBox, String value) {
        if (comboBox == null || value == null) {
            return;
        }
        if (comboBox.getItems().contains(value)) {
            comboBox.setValue(value);
        } else if (!comboBox.getItems().isEmpty() && comboBox.getValue() == null) {
            comboBox.setValue(comboBox.getItems().get(0));
        }
    }

    private double currentBuildingSize() {
        return BUILDING_SIZE;
    }

    private double currentRoadSize() {
        return ROAD_SIZE;
    }

    private double currentRoadLinkWidth() {
        return ROAD_LINK_WIDTH;
    }

    private boolean visualAnimationsEnabled() {
        return System.getProperty("test.env") == null;
    }

    /**
     * Draws grid background.
     */
    private void drawGrid() {
        // Prefer the pane's actual (laid-out) size so the grid fills any
        // stretched area (fullscreen, maximized window). Fall back to pref/min
        // during the first pass before layout has run.
        double width = mapPane.getWidth();
        double height = mapPane.getHeight();
        if (width <= 0) {
            width = mapPane.getPrefWidth() > 0 ? mapPane.getPrefWidth() : MAP_WIDTH;
        }
        if (height <= 0) {
            height = mapPane.getPrefHeight() > 0 ? mapPane.getPrefHeight() : MAP_HEIGHT;
        }
        // Make the grid slightly overshoot so the final partial cell is visible
        // even when the pane size isn't an exact multiple of GRID_SIZE.
        double gridWidth = width + GRID_SIZE;
        double gridHeight = height + GRID_SIZE;

        for (double x = 0; x <= gridWidth; x += GRID_SIZE) {
            Line line = new Line(x, 0, x, height);
            line.setStroke(Color.BLACK);
            line.setStrokeWidth(1.0);
            line.setOpacity(0.36);
            line.setUserData(GRID_NODE);
            mapPane.getChildren().add(line);
        }
        for (double y = 0; y <= gridHeight; y += GRID_SIZE) {
            Line line = new Line(0, y, width, y);
            line.setStroke(Color.BLACK);
            line.setStrokeWidth(1.0);
            line.setOpacity(0.36);
            line.setUserData(GRID_NODE);
            mapPane.getChildren().add(line);
        }
    }

    /**
     * Re-renders only the grid lines (leaves buildings/roads intact) — called
     * whenever the mapPane resizes so the grid always fills the viewport.
     */
    private void redrawGridOnly() {
        mapPane.getChildren().removeIf(node -> GRID_NODE.equals(node.getUserData()));
        drawGrid();
        normalizeLayering();
    }

    /**
     * Draws buildings.
     */
    private void drawBuildings() {
        List<Building> buildings = controller.getBuildings();
        for (Building b : buildings) {
            double x = toBuildingX(b.getX());
            double y = toBuildingY(b.getY());
            boolean notViable = !b.isUnderConstruction() && !b.isViable();

            Rectangle rect = new Rectangle(x, y, BUILDING_SIZE, BUILDING_SIZE);
            Color baseColor = getColor(b);
            rect.setFill(buildingGradient(baseColor, b.isUnderConstruction()));
            if (b.isUnderConstruction()) {
                rect.setStroke(Color.web("#b91c1c"));
                rect.setStrokeWidth(2);
                rect.getStrokeDashArray().addAll(4.0, 3.0);
            } else {
                rect.setStroke(baseColor.darker());
                rect.setStrokeWidth(1.4);
            }
            if (notViable) {
                rect.setStroke(Color.web("#b45309"));
                rect.setStrokeWidth(2.2);
            }
            rect.setArcWidth(10);
            rect.setArcHeight(10);
            rect.setUserData(BUILDING_NODE);
            rect.setEffect(new DropShadow(2.5, 0, 1, Color.rgb(15, 23, 42, 0.12)));

            Node icon = createBuildingIcon(b, x, y);
            icon.setMouseTransparent(true);
            icon.setUserData(BUILDING_NODE);

            Label name = new Label(b.getName());
            name.setMinWidth(BUILDING_SIZE);
            name.setPrefWidth(BUILDING_SIZE);
            name.setMaxWidth(BUILDING_SIZE);
            name.setAlignment(Pos.CENTER);
            name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: white;"
                    + " -fx-effect: dropshadow(one-pass-box, rgba(0,0,0,0.55), 2, 0.5, 0, 1);");
            name.setLayoutX(x);
            name.setLayoutY(y + BUILDING_SIZE - 16);
            name.setMouseTransparent(true);
            name.setUserData(BUILDING_NODE);

            Label coord = new Label("(" + b.getX() + ", " + b.getY() + ")");
            coord.setStyle("-fx-font-size: 10px; -fx-text-fill: #475569; -fx-font-weight: bold;");
            coord.setLayoutX(x - 4);
            coord.setLayoutY(y + BUILDING_SIZE + 2);
            coord.setMouseTransparent(true);
            coord.setUserData(BUILDING_NODE);

            String state = b.isUnderConstruction() ? " (under construction)"
                    : (notViable ? " (not viable)" : "");
            Tooltip tooltip = new Tooltip(b.getName() + state
                    + " @ (" + b.getX() + ", " + b.getY() + ")");
            Tooltip.install(rect, tooltip);
            rect.setCursor(Cursor.HAND);

            rect.setOnMouseClicked(e -> handleClick(b, rect));

            mapPane.getChildren().addAll(rect, icon, name, coord);
            buildingNodes.put(b.getName(), rect);
        }
    }

    private Node createBuildingIcon(Building building, double x, double y) {
        String type = building.getClass().getSimpleName().toLowerCase();
        if (type.contains("mine")) {
            return createMineIcon(x, y);
        }
        if (type.contains("storage")) {
            return createStorageIcon(x, y);
        }
        return createFactoryIcon(x, y);
    }

    private Node createMineIcon(double x, double y) {
        double left = x + 8;
        double top = y + 10;

        Rectangle cart = new Rectangle(left + 3, top + 7, 20, 9);
        cart.setArcWidth(4);
        cart.setArcHeight(4);
        cart.setFill(Color.rgb(255, 255, 255, 0.93));
        cart.setStroke(Color.rgb(15, 23, 42, 0.16));
        cart.setStrokeWidth(0.8);

        Line rim = new Line(left + 5, top + 8, left + 21, top + 8);
        rim.setStroke(Color.web("#1f2937"));
        rim.setStrokeWidth(1.4);
        rim.setOpacity(0.6);

        Circle wheel1 = new Circle(left + 8, top + 18, 2.2, Color.web("#1f2937"));
        Circle wheel2 = new Circle(left + 18, top + 18, 2.2, Color.web("#1f2937"));

        Circle ore1 = new Circle(left + 8, top + 5.5, 2.1, Color.web("#e2e8f0"));
        Circle ore2 = new Circle(left + 13, top + 4.0, 2.4, Color.web("#f8fafc"));
        Circle ore3 = new Circle(left + 18, top + 5.7, 2.0, Color.web("#cbd5e1"));

        Line shaft = new Line(left + 20, top + 3, left + 28, top + 11);
        shaft.setStroke(Color.web("#1f2937"));
        shaft.setStrokeWidth(2.1);
        shaft.setOpacity(0.9);

        Line head1 = new Line(left + 18.5, top + 5, left + 24, top + 1);
        head1.setStroke(Color.web("#1f2937"));
        head1.setStrokeWidth(1.9);
        head1.setOpacity(0.9);

        Line head2 = new Line(left + 23, top + 9, left + 28.5, top + 5.5);
        head2.setStroke(Color.web("#1f2937"));
        head2.setStrokeWidth(1.9);
        head2.setOpacity(0.9);

        return new Group(cart, rim, wheel1, wheel2, ore1, ore2, ore3, shaft, head1, head2);
    }

    private Node createFactoryIcon(double x, double y) {
        double left = x + 10;
        double top = y + 9;

        Rectangle body = new Rectangle(left, top + 8, 24, 11);
        body.setArcWidth(4);
        body.setArcHeight(4);
        body.setFill(Color.rgb(255, 255, 255, 0.92));

        Rectangle roof = new Rectangle(left + 2, top + 2, 15, 8);
        roof.setFill(Color.rgb(255, 255, 255, 0.92));

        Rectangle chimney = new Rectangle(left + 18, top, 4, 10);
        chimney.setFill(Color.rgb(255, 255, 255, 0.92));

        Rectangle window1 = new Rectangle(left + 5, top + 12, 3, 3);
        Rectangle window2 = new Rectangle(left + 10, top + 12, 3, 3);
        Rectangle window3 = new Rectangle(left + 15, top + 12, 3, 3);
        window1.setFill(Color.web("#60a5fa"));
        window2.setFill(Color.web("#60a5fa"));
        window3.setFill(Color.web("#60a5fa"));

        return new Group(body, roof, chimney, window1, window2, window3);
    }

    private Node createStorageIcon(double x, double y) {
        double left = x + 9;
        double top = y + 10;

        Rectangle body = new Rectangle(left, top + 5, 26, 14);
        body.setArcWidth(4);
        body.setArcHeight(4);
        body.setFill(Color.rgb(255, 255, 255, 0.9));

        Polygon roof = new Polygon(
                left - 1, top + 6,
                left + 13, top,
                left + 27, top + 6);
        roof.setFill(Color.rgb(255, 255, 255, 0.96));

        Rectangle door = new Rectangle(left + 10, top + 10, 6, 9);
        door.setArcWidth(3);
        door.setArcHeight(3);
        door.setFill(Color.web("#d97706"));

        Circle knob = new Circle(left + 14.5, top + 14.5, 1.1, Color.rgb(255, 255, 255, 0.95));

        return new Group(body, roof, door, knob);
    }

    private LinearGradient buildingGradient(Color base, boolean underConstruction) {
        if (underConstruction) {
            return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#d7dee6")),
                    new Stop(1, Color.web("#d7dee6")));
        }
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, base),
                new Stop(1, base));
    }

    /**
     * Color mapping for buildings.
     */
    private Color getColor(Building b) {
        if (b.isUnderConstruction()) {
            return Color.LIGHTGRAY;
        }
        String type = b.getClass().getSimpleName().toLowerCase();

        if (type.contains("mine"))
            return Color.ORANGE;
        if (type.contains("factory"))
            return Color.CORNFLOWERBLUE;
        if (type.contains("storage"))
            return Color.GOLD;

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
            if (policyTargetBox != null && policyTargetBox.getItems().contains(b.getName())) {
                policyTargetBox.setValue(b.getName());
            }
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
            refreshConstructionSummary();
            redrawConnections();
            setStatus("Advanced simulation by " + n + " cycle(s)");
        } catch (Exception ex) {
            setStatus("Invalid step count");
        }
    }

    private void handleFinishAction() {
        stopRealtimeSimulation(false);
        controller.finish();
        refreshCycleDisplay();
        refreshTransportSummary();
        refreshConstructionSummary();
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
            refreshConstructionSummary();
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
        refreshConstructionSummary();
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
        refreshConstructionSummary();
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
        refreshConstructionSummary();
        setStatus("Remove requested for '" + name + "'");
    }

    private void handleApplyPolicyAction(String policyType, String policyValue, String target) {
        if (policyType == null || policyValue == null || target == null) {
            setStatus("Select a policy target, type, and value");
            return;
        }

        boolean useDefaultPolicy = DEFAULT_POLICY_TARGET.equals(policyValue);
        boolean defaultTarget = DEFAULT_POLICY_TARGET.equals(target);
        boolean allTargets = ALL_POLICY_TARGET.equals(target);
        boolean success;

        try {
            if (REQUEST_POLICY_TYPE.equals(policyType)) {
                RequestPolicy policy = useDefaultPolicy ? null : RequestPolicy.fromName(policyValue);
                success = controller.setRequestPolicy(
                        target, policy, useDefaultPolicy, defaultTarget, allTargets);
            } else if (SOURCE_POLICY_TYPE.equals(policyType)) {
                SourcePolicy policy = useDefaultPolicy ? null : SourcePolicy.fromName(policyValue);
                success = controller.setSourcePolicy(
                        target, policy, useDefaultPolicy, defaultTarget, allTargets);
            } else {
                setStatus("Unknown policy type");
                return;
            }
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage());
            return;
        }

        if (!success) {
            setStatus("Failed to apply " + policyType + " policy on '" + target + "'");
            return;
        }

        if (defaultTarget) {
            setStatus("Set default " + policyType + " policy to '" + policyValue + "'");
        } else if (allTargets) {
            setStatus("Applied " + policyType + " policy '" + policyValue + "' to all buildings");
        } else {
            setStatus("Applied " + policyType + " policy '" + policyValue + "' on '" + target + "'");
        }
    }

    private void handleRealtimeToggleAction(String rawRate) {
        if (realtimeRunning) {
            stopRealtimeSimulation(true);
            return;
        }
        try {
            int rate = parseRealtimeRate(rawRate);
            startRealtimeSimulation(rate);
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage());
        }
    }

    private void handleRealtimeRateSelection(String rawRate) {
        try {
            int rate = parseRealtimeRate(rawRate);
            realtimeStepsPerSecond = rate;
            if (realtimeRunning) {
                startRealtimeSimulation(rate);
                setStatus("Real-time rate updated to " + rate + " step(s)/sec");
            }
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage());
        }
    }

    private int parseRealtimeRate(String rawRate) {
        if (rawRate == null || rawRate.trim().isEmpty()) {
            throw new IllegalArgumentException("Select a valid real-time rate");
        }
        try {
            int rate = Integer.parseInt(rawRate.trim());
            if (rate <= 0) {
                throw new IllegalArgumentException("Real-time rate must be positive");
            }
            return rate;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Real-time rate must be an integer");
        }
    }

    private void startRealtimeSimulation(int stepsPerSecond) {
        stopRealtimeSimulation(false);
        realtimeStepsPerSecond = stepsPerSecond;
        if (realtimeRateBox != null) {
            realtimeRateBox.setValue(String.valueOf(stepsPerSecond));
        }
        realtimeTimeline = createRealtimeTimeline(stepsPerSecond);
        realtimeRunning = true;
        updateRealtimeToggleLabel();
        realtimeTimeline.play();
        setStatus("Real-time started at " + stepsPerSecond + " step(s)/sec");
    }

    private Timeline createRealtimeTimeline(int stepsPerSecond) {
        Timeline timeline = new Timeline(new KeyFrame(
                Duration.millis(1000.0 / stepsPerSecond),
                event -> advanceRealtimeStep()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        return timeline;
    }

    private void advanceRealtimeStep() {
        if (controller == null) {
            return;
        }
        controller.step(1);
        refreshCycleDisplay();
        refreshTransportSummary();
        refreshConstructionSummary();
        redrawConnections();
    }

    private void stopRealtimeSimulation(boolean updateStatus) {
        if (realtimeTimeline != null) {
            realtimeTimeline.stop();
            realtimeTimeline = null;
        }
        boolean wasRunning = realtimeRunning;
        realtimeRunning = false;
        updateRealtimeToggleLabel();
        if (updateStatus && wasRunning) {
            setStatus("Real-time paused");
        }
    }

    private void updateRealtimeToggleLabel() {
        if (realtimeToggleBtn != null) {
            realtimeToggleBtn.setText(realtimeRunning ? "Pause Real-Time" : "Start Real-Time");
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
        updateMapViewport();
        mapPane.getChildren()
                .removeIf(node -> GRID_NODE.equals(node.getUserData()) || ROAD_NODE.equals(node.getUserData()));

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
        double fromCenterX = from.getX() + from.getWidth() / 2;
        double fromCenterY = from.getY() + from.getHeight() / 2;
        double toCenterX = to.getX() + to.getWidth() / 2;
        double toCenterY = to.getY() + to.getHeight() / 2;

        double dx = toCenterX - fromCenterX;
        double dy = toCenterY - fromCenterY;
        double offset = Math.min(from.getWidth(), from.getHeight()) / 2;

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
        double buildingCenterX = building.getX() + building.getWidth() / 2;
        double buildingCenterY = building.getY() + building.getHeight() / 2;
        double roadCenterX = toCellCenterX(roadGridX);
        double roadCenterY = toCellCenterY(roadGridY);

        double dx = roadCenterX - buildingCenterX;
        double dy = roadCenterY - buildingCenterY;
        double offset = Math.min(building.getWidth(), building.getHeight()) / 2;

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

    private double[] connectorPointToward(Rectangle building, double toX, double toY) {
        double buildingCenterX = building.getX() + building.getWidth() / 2;
        double buildingCenterY = building.getY() + building.getHeight() / 2;
        double dx = toX - buildingCenterX;
        double dy = toY - buildingCenterY;
        double offset = Math.min(building.getWidth(), building.getHeight()) / 2;

        if (Math.abs(dx) >= Math.abs(dy)) {
            return new double[] { buildingCenterX + Math.signum(dx) * offset, buildingCenterY };
        }
        return new double[] { buildingCenterX, buildingCenterY + Math.signum(dy) * offset };
    }

    private double toScreenX(int gridX) {
        return (gridX - gridOriginX + 1) * GRID_SIZE;
    }

    private double toScreenY(int gridY) {
        return (gridY - gridOriginY + 1) * GRID_SIZE;
    }

    private double toBuildingX(int gridX) {
        return toScreenX(gridX) + (GRID_SIZE - BUILDING_SIZE) / 2.0;
    }

    private double toBuildingY(int gridY) {
        return toScreenY(gridY) + (GRID_SIZE - BUILDING_SIZE) / 2.0;
    }

    private double toCellCenterX(int gridX) {
        return toScreenX(gridX) + GRID_SIZE / 2.0;
    }

    private double toCellCenterY(int gridY) {
        return toScreenY(gridY) + GRID_SIZE / 2.0;
    }

    private void updateMapViewport() {
        double viewportWidth = mapScrollPane == null ? 0 : mapScrollPane.getViewportBounds().getWidth();
        double viewportHeight = mapScrollPane == null ? 0 : mapScrollPane.getViewportBounds().getHeight();
        if (controller == null) {
            mapPane.setPrefSize(
                    Math.max(MAP_WIDTH, viewportWidth),
                    Math.max(MAP_HEIGHT, viewportHeight));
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
        int widthCells = Math.max(20, maxX - minX + 3);
        int heightCells = Math.max(14, maxY - minY + 3);
        mapPane.setPrefSize(
                Math.max(Math.max(MAP_WIDTH, widthCells * GRID_SIZE), viewportWidth),
                Math.max(Math.max(MAP_HEIGHT, heightCells * GRID_SIZE), viewportHeight));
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
        double x1 = src.getX() + src.getWidth() / 2;
        double y1 = src.getY() + src.getHeight() / 2;
        double x2 = dst.getX() + dst.getWidth() / 2;
        double y2 = dst.getY() + dst.getHeight() / 2;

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

        while (Math.abs(currentX - x2) > 0.001 || Math.abs(currentY - y2) > 0.001) {
            double prevX = currentX;
            double prevY = currentY;
            if (Math.abs(currentX - x2) > 0.001) {
                double nextX = currentX + stepX;
                if ((stepX > 0 && nextX > x2) || (stepX < 0 && nextX < x2) || stepX == 0) {
                    nextX = x2;
                }
                currentX = nextX;
            } else {
                double nextY = currentY + stepY;
                if ((stepY > 0 && nextY > y2) || (stepY < 0 && nextY < y2) || stepY == 0) {
                    nextY = y2;
                }
                currentY = nextY;
            }
            if (Math.abs(prevX - currentX) <= 0.001 && Math.abs(prevY - currentY) <= 0.001) {
                break;
            }
            addRoadLink(prevX, prevY, currentX, currentY);
            addRoadTile(currentX, currentY);
        }

        drawArrow(x1, y1, x2, y2);
    }

    private void addRoadLink(double x1, double y1, double x2, double y2) {
        Line roadBase = new Line(x1, y1, x2, y2);
        roadBase.setStroke(Color.web("#5f7288"));
        roadBase.setStrokeWidth(currentRoadLinkWidth());
        roadBase.setOpacity(0.72);
        roadBase.setUserData(ROAD_NODE);
        mapPane.getChildren().add(roadBase);

        Line roadFlow = new Line(x1, y1, x2, y2);
        roadFlow.setStroke(Color.web("#8bd1ff"));
        roadFlow.setStrokeWidth(2.4);
        roadFlow.getStrokeDashArray().addAll(10.0, 10.0);
        roadFlow.setOpacity(0.9);
        roadFlow.setEffect(new Glow(0.32));
        roadFlow.setUserData(ROAD_NODE);
        mapPane.getChildren().add(roadFlow);

        if (visualAnimationsEnabled()) {
            Timeline flow = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(roadFlow.strokeDashOffsetProperty(), 0)),
                    new KeyFrame(Duration.millis(600), new KeyValue(roadFlow.strokeDashOffsetProperty(), -20)));
            flow.setCycleCount(Timeline.INDEFINITE);
            flow.play();
        }
    }

    private void addRoadTile(double centerX, double centerY) {
        double roadSize = currentRoadSize();
        Rectangle road = new Rectangle(
                centerX - roadSize / 2,
                centerY - roadSize / 2,
                roadSize,
                roadSize);
        road.setArcWidth(4);
        road.setArcHeight(4);
        road.setFill(Color.web("#6d8095"));
        road.setStroke(Color.web("#b8e6ff"));
        road.setStrokeWidth(1.25);
        road.setOpacity(0.88);
        road.setEffect(new Glow(0.22));
        road.setUserData(ROAD_NODE);
        mapPane.getChildren().add(road);
    }

    private void normalizeLayering() {
        List<Node> snapshot = new ArrayList<>(mapPane.getChildren());
        for (Node node : snapshot) {
            Object userData = node.getUserData();
            if (GRID_NODE.equals(userData)) {
                node.toBack();
            }
        }
        for (Node node : snapshot) {
            Object userData = node.getUserData();
            if (!GRID_NODE.equals(userData)
                    && !ROAD_NODE.equals(userData)
                    && !CARGO_NODE.equals(userData)) {
                node.toFront();
            }
        }
        for (Node node : snapshot) {
            if (CARGO_NODE.equals(node.getUserData())) {
                node.toFront();
            }
        }
    }

    private String roadKey(int x, int y) {
        return x + "," + y;
    }

    private void handleTransitAnimationLine(String line) {
        TransitEvent inTransit = parseTransitEvent(line, IN_TRANSIT_PATTERN, true);
        if (inTransit != null) {
            startTransitAnimation(inTransit);
            return;
        }

        TransitEvent delivered = parseTransitEvent(line, DELIVERED_PATTERN, false);
        if (delivered != null) {
            markTransitAnimationDelivered(delivered);
        }
    }

    private TransitEvent parseTransitEvent(String line, Pattern pattern, boolean inTransit) {
        if (line == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(line.trim());
        if (!matcher.matches()) {
            return null;
        }
        String itemName = matcher.group(1).trim();
        String sourceName = inTransit ? matcher.group(2).trim() : matcher.group(3).trim();
        String targetName = inTransit ? matcher.group(3).trim() : matcher.group(2).trim();
        int cycle = Integer.parseInt(matcher.group(4));
        return new TransitEvent(itemName, sourceName, targetName, cycle);
    }

    private void startTransitAnimation(TransitEvent event) {
        if (!visualAnimationsEnabled()) {
            return;
        }
        List<double[]> waypoints = buildTransitAnimationWaypoints(event.sourceName, event.targetName);
        if (waypoints.size() < 2 || mapPane == null) {
            return;
        }

        Node cargoNode = createCargoNode(event.itemName);
        cargoNode.setManaged(false);
        cargoNode.setMouseTransparent(true);
        cargoNode.setUserData(CARGO_NODE);

        double iconHalf = 6.0;
        cargoNode.setLayoutX(waypoints.get(0)[0] - iconHalf);
        cargoNode.setLayoutY(waypoints.get(0)[1] - iconHalf);
        mapPane.getChildren().add(cargoNode);
        cargoNode.toFront();

        Timeline cargoTimeline = new Timeline();
        double totalDistance = totalWaypointDistance(waypoints);
        double durationMs = Math.max(650, Math.min(2600, totalDistance * 4.5));

        cargoTimeline.getKeyFrames().add(new KeyFrame(
                Duration.ZERO,
                new KeyValue(cargoNode.layoutXProperty(), waypoints.get(0)[0] - iconHalf, Interpolator.LINEAR),
                new KeyValue(cargoNode.layoutYProperty(), waypoints.get(0)[1] - iconHalf, Interpolator.LINEAR)));

        double elapsedMs = 0;
        for (int i = 1; i < waypoints.size(); i++) {
            double[] previous = waypoints.get(i - 1);
            double[] current = waypoints.get(i);
            double segmentDistance = Math.hypot(current[0] - previous[0], current[1] - previous[1]);
            double segmentMs = totalDistance <= 0
                    ? durationMs / (waypoints.size() - 1)
                    : durationMs * (segmentDistance / totalDistance);
            elapsedMs += segmentMs;
            cargoTimeline.getKeyFrames().add(new KeyFrame(
                    Duration.millis(elapsedMs),
                    new KeyValue(cargoNode.layoutXProperty(), current[0] - iconHalf, Interpolator.LINEAR),
                    new KeyValue(cargoNode.layoutYProperty(), current[1] - iconHalf, Interpolator.LINEAR)));
        }

        String key = transitAnimationKey(event.itemName, event.sourceName, event.targetName);
        TransitAnimation animation = new TransitAnimation(cargoNode, cargoTimeline);
        cargoTimeline.setOnFinished(e -> unregisterTransitAnimation(key, animation));
        activeTransitAnimations.computeIfAbsent(key, ignored -> new ArrayDeque<>()).addLast(animation);
        cargoTimeline.play();
    }

    private void markTransitAnimationDelivered(TransitEvent event) {
        Deque<TransitAnimation> queue = activeTransitAnimations.get(
                transitAnimationKey(event.itemName, event.sourceName, event.targetName));
        if (queue == null || queue.isEmpty()) {
            return;
        }
        queue.removeFirst();
        if (queue.isEmpty()) {
            activeTransitAnimations.remove(transitAnimationKey(event.itemName, event.sourceName, event.targetName));
        }
    }

    private void unregisterTransitAnimation(String key, TransitAnimation animation) {
        if (animation.timeline != null) {
            animation.timeline.stop();
        }
        if (mapPane != null) {
            mapPane.getChildren().remove(animation.node);
        }
        Deque<TransitAnimation> queue = activeTransitAnimations.get(key);
        if (queue == null) {
            return;
        }
        queue.remove(animation);
        if (queue.isEmpty()) {
            activeTransitAnimations.remove(key);
        }
    }

    private String transitAnimationKey(String itemName, String sourceName, String targetName) {
        return itemName + "|" + sourceName + "|" + targetName;
    }

    private double totalWaypointDistance(List<double[]> waypoints) {
        double total = 0;
        for (int i = 1; i < waypoints.size(); i++) {
            double[] previous = waypoints.get(i - 1);
            double[] current = waypoints.get(i);
            total += Math.hypot(current[0] - previous[0], current[1] - previous[1]);
        }
        return total;
    }

    private List<double[]> buildTransitAnimationWaypoints(String sourceName, String targetName) {
        Rectangle sourceRect = buildingNodes.get(sourceName);
        Rectangle targetRect = buildingNodes.get(targetName);
        if (sourceRect == null || targetRect == null || controller == null) {
            return Collections.emptyList();
        }

        List<double[]> directPoints = new ArrayList<>();
        directPoints.add(connectionEndpoint(sourceRect, targetRect));
        directPoints.add(connectionEndpoint(targetRect, sourceRect));

        if (controller.getTransitLatencyBetween(sourceName, targetName) <= 0) {
            return directPoints;
        }

        Building source = findBuildingByName(sourceName);
        Building target = findBuildingByName(targetName);
        if (source == null || target == null) {
            return directPoints;
        }

        Map<String, Road> roadsByPosition = new HashMap<>();
        for (Road road : controller.getRoads()) {
            roadsByPosition.put(roadKey(road.getX(), road.getY()), road);
        }

        List<int[]> roadPath = findTransitRoadPath(source, target, roadsByPosition);
        if (roadPath.isEmpty()) {
            return directPoints;
        }

        List<double[]> points = new ArrayList<>();
        int[] firstRoad = roadPath.get(0);
        double firstRoadCenterX = toCellCenterX(firstRoad[0]);
        double firstRoadCenterY = toCellCenterY(firstRoad[1]);
        points.add(connectorPointToward(sourceRect, firstRoadCenterX, firstRoadCenterY));

        for (int[] cell : roadPath) {
            points.add(new double[] { toCellCenterX(cell[0]), toCellCenterY(cell[1]) });
        }

        int[] lastRoad = roadPath.get(roadPath.size() - 1);
        double lastRoadCenterX = toCellCenterX(lastRoad[0]);
        double lastRoadCenterY = toCellCenterY(lastRoad[1]);
        points.add(connectorPointToward(targetRect, lastRoadCenterX, lastRoadCenterY));
        return points;
    }

    private Building findBuildingByName(String buildingName) {
        if (controller == null || buildingName == null) {
            return null;
        }
        for (Building building : controller.getBuildings()) {
            if (buildingName.equals(building.getName())) {
                return building;
            }
        }
        return null;
    }

    private List<int[]> findTransitRoadPath(Building source,
            Building target,
            Map<String, Road> roadsByPosition) {
        String targetKey = roadKey(target.getX(), target.getY());
        Deque<String> queue = new ArrayDeque<>();
        Map<String, String> previous = new HashMap<>();
        int[][] directions = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

        for (int[] direction : directions) {
            int roadX = source.getX() + direction[0];
            int roadY = source.getY() + direction[1];
            String key = roadKey(roadX, roadY);
            if (roadsByPosition.containsKey(key) && !previous.containsKey(key)) {
                queue.addLast(key);
                previous.put(key, null);
            }
        }

        while (!queue.isEmpty()) {
            String currentKey = queue.removeFirst();
            Road road = roadsByPosition.get(currentKey);
            if (road == null) {
                continue;
            }
            for (String exit : road.getExits()) {
                if (targetKey.equals(exit)) {
                    return reconstructTransitRoadPath(currentKey, previous);
                }
                if (roadsByPosition.containsKey(exit) && !previous.containsKey(exit)) {
                    previous.put(exit, currentKey);
                    queue.addLast(exit);
                }
            }
        }
        return Collections.emptyList();
    }

    private List<int[]> reconstructTransitRoadPath(String endKey, Map<String, String> previous) {
        LinkedList<int[]> path = new LinkedList<>();
        String current = endKey;
        while (current != null) {
            String[] parts = current.split(",");
            path.addFirst(new int[] { Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) });
            current = previous.get(current);
        }
        return path;
    }

    private Node createCargoNode(String itemName) {
        Color accent = cargoAccentColor(itemName);

        Rectangle box = new Rectangle(0, 0, 12, 12);
        box.setArcWidth(4);
        box.setArcHeight(4);
        box.setFill(Color.web("#fff7e6"));
        box.setStroke(Color.web("#334155"));
        box.setStrokeWidth(1.1);

        Rectangle bandH = new Rectangle(0, 4.6, 12, 2.8);
        bandH.setArcWidth(2);
        bandH.setArcHeight(2);
        bandH.setFill(accent);

        Rectangle bandV = new Rectangle(4.6, 0, 2.8, 12);
        bandV.setArcWidth(2);
        bandV.setArcHeight(2);
        bandV.setFill(accent);

        Circle knot = new Circle(6, 6, 1.4, Color.web("#f8fafc"));
        knot.setOpacity(0.9);

        Group cargo = new Group(box, bandH, bandV, knot);
        cargo.setEffect(new DropShadow(3, 0, 1, Color.rgb(15, 23, 42, 0.22)));
        cargo.setOpacity(0.96);
        return cargo;
    }

    private Color cargoAccentColor(String itemName) {
        Color[] palette = new Color[] {
                Color.web("#5fa8ff"),
                Color.web("#34b3a0"),
                Color.web("#f59e0b"),
                Color.web("#a78bfa"),
                Color.web("#f97373")
        };
        int index = Math.floorMod(itemName == null ? 0 : itemName.hashCode(), palette.length);
        return palette[index];
    }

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
                tipY - size * Math.sin(angle + Math.PI / 6));

        arrow.setFill(Color.web("#b8e6ff"));
        arrow.setStroke(Color.web("#7dc7f7"));
        arrow.setStrokeWidth(0.8);
        arrow.setOpacity(0.9);
        arrow.setEffect(new Glow(0.22));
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

    private void refreshConstructionSummary() {
        if (constructionLabel == null || controller == null) {
            return;
        }
        int available = controller.getAvailableConstructionRobots();
        int total = controller.getTotalConstructionRobots();
        if (total <= 0) {
            constructionLabel.setText("Construction: robots unavailable");
            return;
        }
        constructionLabel.setText("Construction: " + available + "/" + total
                + " robot(s) available");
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
        appendStyledLogLine(line);
        handleTransitAnimationLine(line);
        String summary = summarizeTransportEvent(line);
        if (summary != null) {
            setTransportStatus(summary);
        }
    }

    private void appendStyledLogLine(String line) {
        if (logMessagesBox == null || line == null) {
            return;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return;
        }

        Label entry = new Label(trimmed);
        entry.setWrapText(true);
        entry.setMaxWidth(Double.MAX_VALUE);
        entry.getStyleClass().add("log-line");
        entry.getStyleClass().add(classifyLogLineStyle(trimmed));
        logMessagesBox.getChildren().add(entry);

        while (logMessagesBox.getChildren().size() > 160) {
            logMessagesBox.getChildren().remove(0);
        }

        if (logMessagesScroll != null) {
            logMessagesScroll.layout();
            logMessagesScroll.setVvalue(1.0);
        }
    }

    private String classifyLogLineStyle(String line) {
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.startsWith("error:") || lower.startsWith("invalid")) {
            return "log-line-error";
        }
        if (lower.startsWith("warning:")) {
            return "log-line-warning";
        }
        if (lower.startsWith("cycle") || lower.startsWith("[")
                || lower.startsWith("simulation completed")) {
            return "log-line-info";
        }
        return "log-line-default";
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
        if (System.getProperty("test.env") != null)
            return;
        launch(args);
    }
}
