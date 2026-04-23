package edu.duke.ece651.factorysim.gui;

import java.io.PrintStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.BuildableBuildingType;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import edu.duke.ece651.factorysim.simulation.Simulation;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;

class DummyBuilding extends Building {
    public DummyBuilding(String name) {
        super(name, new ArrayList<>());
    }

    public boolean canProduce(String s) {
        return false;
    }

    public Recipe getRecipeFor(String s) {
        return null;
    }

    public void processRequest(String a, Building b, int[] c, int d, int e, PrintStream f) {
    }
}

class MineBuilding extends DummyBuilding {
    public MineBuilding(String name) {
        super(name);
    }
}

class FactoryBuilding extends DummyBuilding {
    public FactoryBuilding(String name) {
        super(name);
    }
}

class StorageBuilding extends DummyBuilding {
    public StorageBuilding(String name) {
        super(name);
    }
}

class CoordFactoryBuilding extends FactoryBuilding {
    public CoordFactoryBuilding(String name) {
        super(name);
    }

    @Override
    public int getX() {
        return 2;
    }

    @Override
    public int getY() {
        return 3;
    }
}

class HorizontalTargetFactoryBuilding extends FactoryBuilding {
    public HorizontalTargetFactoryBuilding(String name) {
        super(name);
    }

    @Override
    public int getX() {
        return 2;
    }

    @Override
    public int getY() {
        return 0;
    }
}

class ShiftedMineBuilding extends MineBuilding {
    public ShiftedMineBuilding(String name) {
        super(name);
    }

    @Override
    public int getX() {
        return 0;
    }

    @Override
    public int getY() {
        return 1;
    }
}

class DummySimulation implements Simulation {
    int stepCount = 0;
    int connectCount = 0;

    public void request(String a, String b) {
    }

    public void step(int n) {
        stepCount += n;
    }

    public void finish() {
    }

    public int getCurrentCycle() {
        return 0;
    }

    public void connect(String s, String d) {
        connectCount++;
    }

    public void disconnect(String s, String d) {
    }

    public void removeBuilding(String name) {
    }
}

class RecordingController extends SimulationController {
    private final List<Building> buildings;
    private final int latency;
    private final boolean connectSucceeds;
    private final String connectMessage;
    int stepCount = 0;
    int connectCount = 0;
    int finishCount = 0;
    int verbosity = -1;
    String lastRequestedItem = null;
    String lastRequestedBuilding = null;
    String lastSrc = null;
    String lastDst = null;
    String lastPolicyTarget = null;
    String lastPolicyType = null;
    String lastPolicyValue = null;
    boolean lastPolicyUseDefault = false;
    boolean lastPolicyDefaultTarget = false;
    boolean lastPolicyAllTargets = false;
    boolean requestPolicyResult = true;
    boolean sourcePolicyResult = true;
    int totalConstructionRobots = 1;
    int availableConstructionRobots = 1;

    public RecordingController(List<Building> buildings) {
        this(buildings, 0);
    }

    public RecordingController(List<Building> buildings, int latency) {
        this(buildings, latency, true, "");
    }

    public RecordingController(List<Building> buildings, int latency,
                               boolean connectSucceeds, String connectMessage) {
        super(new DummySimulation());
        this.buildings = buildings;
        this.latency = latency;
        this.connectSucceeds = connectSucceeds;
        this.connectMessage = connectMessage;
    }

    @Override
    public List<Building> getBuildings() {
        return buildings;
    }

    @Override
    public void request(String item, String building) {
        lastRequestedItem = item;
        lastRequestedBuilding = building;
    }

    @Override
    public void step(int n) {
        stepCount += n;
    }

    @Override
    public void finish() {
        finishCount++;
    }

    @Override
    public void connect(String src, String dst) {
        connectCount++;
        lastSrc = src;
        lastDst = dst;
    }

    @Override
    public int getCurrentCycle() {
        return stepCount;
    }

    @Override
    public void setVerbosity(int level) {
        verbosity = level;
    }

    @Override
    public int getTransitLatencyBetween(String src, String dst) {
        return latency;
    }

    @Override
    public boolean setRequestPolicy(String target, RequestPolicy policy,
                                    boolean useDefaultPolicy, boolean defaultTarget, boolean allTargets) {
        lastPolicyTarget = target;
        lastPolicyType = "request";
        lastPolicyValue = useDefaultPolicy || policy == null ? "default" : policy.getDisplayName();
        lastPolicyUseDefault = useDefaultPolicy;
        lastPolicyDefaultTarget = defaultTarget;
        lastPolicyAllTargets = allTargets;
        return requestPolicyResult;
    }

    @Override
    public boolean setSourcePolicy(String target, SourcePolicy policy,
                                   boolean useDefaultPolicy, boolean defaultTarget, boolean allTargets) {
        lastPolicyTarget = target;
        lastPolicyType = "source";
        lastPolicyValue = useDefaultPolicy || policy == null ? "default" : policy.getDisplayName();
        lastPolicyUseDefault = useDefaultPolicy;
        lastPolicyDefaultTarget = defaultTarget;
        lastPolicyAllTargets = allTargets;
        return sourcePolicyResult;
    }

    @Override
    public boolean wasLastConnectSuccessful() {
        return connectSucceeds;
    }

    @Override
    public String getLastConnectMessage() {
        return connectMessage;
    }

    @Override
    public int getTotalConstructionRobots() {
        return totalConstructionRobots;
    }

    @Override
    public int getAvailableConstructionRobots() {
        return availableConstructionRobots;
    }
}

class BuildRecordingController extends RecordingController {
    int buildCount = 0;
    int disconnectCount = 0;
    int removeCount = 0;
    String lastBuildName = null;
    String lastBuildType = null;
    int lastBuildX = 0;
    int lastBuildY = 0;
    String lastDisconnectSrc = null;
    String lastDisconnectDst = null;
    String lastRemoveName = null;
    boolean buildSucceeds = true;
    String buildMessage = "";
    List<BuildableBuildingType> buildableTypes = new ArrayList<>();

    BuildRecordingController(List<Building> buildings) {
        super(buildings);
    }

    @Override
    public void buildBuilding(String name, String typeName, int x, int y) {
        buildCount++;
        lastBuildName = name;
        lastBuildType = typeName;
        lastBuildX = x;
        lastBuildY = y;
    }

    @Override
    public boolean wasLastBuildSuccessful() {
        return buildSucceeds;
    }

    @Override
    public String getLastBuildMessage() {
        return buildMessage;
    }

    @Override
    public void disconnect(String src, String dst) {
        disconnectCount++;
        lastDisconnectSrc = src;
        lastDisconnectDst = dst;
    }

    @Override
    public void removeBuilding(String name) {
        removeCount++;
        lastRemoveName = name;
    }

    @Override
    public List<BuildableBuildingType> getBuildableBuildingTypes() {
        return buildableTypes;
    }
}

class TestController extends SimulationController {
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

class BackendRoadController extends SimulationController {
    private final List<Building> buildings;
    private final List<Road> roads;
    private final int latency;

    public BackendRoadController(List<Building> buildings, List<Road> roads) {
        this(buildings, roads, 0);
    }

    public BackendRoadController(List<Building> buildings, List<Road> roads, int latency) {
        super(new DummySimulation());
        this.buildings = buildings;
        this.roads = roads;
        this.latency = latency;
    }

    @Override
    public List<Building> getBuildings() {
        return buildings;
    }

    @Override
    public List<Road> getRoads() {
        return roads;
    }

    @Override
    public int getTransitLatencyBetween(String src, String dst) {
        return latency;
    }
}

class TestFXApp extends FXApp {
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

class HeadlessStartFXApp extends FXApp {
    private final SimulationController controller;

    public HeadlessStartFXApp(SimulationController controller) {
        this.controller = controller;
    }

    private void setField(String name, Object value) {
        try {
            Field field = FXApp.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(this, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected String resolveInputFile() {
        return "dummy.json";
    }

    @Override
    protected SimulationController createController(String inputFile) {
        return controller;
    }

    @Override
    protected void buildUI(javafx.stage.Stage stage) {
        Pane mapPane = new Pane();
        setField("mapPane", mapPane);
        setField("mapScrollPane", new ScrollPane(mapPane));
        setField("cycleLabel", new Label("Cycle: 0"));
        setField("statusLabel", new Label("Loading simulation..."));
        setField("transportLabel", new Label("Transport: waiting for events"));
        setField("constructionLabel", new Label("Construction: robots unavailable"));
        setField("srcBox", new ComboBox<String>());
        setField("dstBox", new ComboBox<String>());
        setField("requestBox", new ComboBox<String>());
        setField("logArea", new TextArea());
        setField("buildingNodes", new java.util.HashMap<String, javafx.scene.shape.Rectangle>());
        setField("connections", new java.util.ArrayList<String[]>());
    }
}
