package edu.duke.ece651.factorysim.gui;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.Road;
import edu.duke.ece651.factorysim.simulation.Simulation;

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
}

class RecordingController extends SimulationController {
    private final List<Building> buildings;
    private final int latency;
    int stepCount = 0;
    int connectCount = 0;
    int finishCount = 0;
    int verbosity = -1;
    String lastRequestedItem = null;
    String lastRequestedBuilding = null;
    String lastSrc = null;
    String lastDst = null;

    public RecordingController(List<Building> buildings) {
        this(buildings, 0);
    }

    public RecordingController(List<Building> buildings, int latency) {
        super(new DummySimulation());
        this.buildings = buildings;
        this.latency = latency;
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

    public BackendRoadController(List<Building> buildings, List<Road> roads) {
        super(new DummySimulation());
        this.buildings = buildings;
        this.roads = roads;
    }

    @Override
    public List<Building> getBuildings() {
        return buildings;
    }

    @Override
    public List<Road> getRoads() {
        return roads;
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
