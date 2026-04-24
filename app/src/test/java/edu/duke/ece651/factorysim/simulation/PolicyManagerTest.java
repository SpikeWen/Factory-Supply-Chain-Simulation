package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;
import edu.duke.ece651.factorysim.model.Factory;
import edu.duke.ece651.factorysim.model.FactoryType;
import edu.duke.ece651.factorysim.model.Mine;
import edu.duke.ece651.factorysim.model.Recipe;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.SourcePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link PolicyManager}. */
class PolicyManagerTest {

    private Mine mine;
    private Factory factory;
    private List<Building> buildings;
    private PolicyManager manager;

    @BeforeEach
    void setUp() {
        Recipe ironRecipe = new Recipe("iron", new HashMap<>(), 1);
        Map<String, Integer> handleIngr = new HashMap<>();
        handleIngr.put("iron", 1);
        Recipe handleRecipe = new Recipe("handle", handleIngr, 3);
        Map<String, Recipe> registry = new HashMap<>();
        registry.put("iron", ironRecipe);
        registry.put("handle", handleRecipe);

        mine = new Mine("M", ironRecipe);
        FactoryType ht = new FactoryType("HType", List.of("handle"));
        factory = new Factory("Ha", ht, List.of(mine), registry);

        buildings = new ArrayList<>(List.of(mine, factory));
        manager = new PolicyManager(buildings);
    }

    @Test
    void testDefaultsAreFifoAndQlen() {
        assertEquals(RequestPolicy.FIFO, manager.getDefaultRequestPolicy());
        assertEquals(SourcePolicy.QLEN, manager.getDefaultSourcePolicy());
    }

    @Test
    void testConstructorAppliesDefaultsToBuildingsAsDefault() {
        assertTrue(mine.usesDefaultRequestPolicy());
        assertTrue(mine.usesDefaultSourcePolicy());
        assertTrue(factory.usesDefaultRequestPolicy());
        assertTrue(factory.usesDefaultSourcePolicy());
    }

    @Test
    void testSetDefaultRequestPolicyUpdatesAllDefaultBuildings() {
        manager.setDefaultRequestPolicy(RequestPolicy.READY);

        assertEquals(RequestPolicy.READY, manager.getDefaultRequestPolicy());
        assertEquals(RequestPolicy.READY, mine.getRequestPolicy());
        assertEquals(RequestPolicy.READY, factory.getRequestPolicy());
    }

    @Test
    void testSetDefaultSourcePolicyUpdatesAllDefaultBuildings() {
        manager.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);

        assertEquals(SourcePolicy.SIMPLE_LAT, manager.getDefaultSourcePolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, mine.getSourcePolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, factory.getSourcePolicy());
    }

    @Test
    void testSetDefaultRequestPolicyDoesNotOverrideExplicitBuildings() {
        manager.setRequestPolicyForBuilding("Ha", RequestPolicy.SJF);
        manager.setDefaultRequestPolicy(RequestPolicy.READY);

        assertEquals(RequestPolicy.SJF, factory.getRequestPolicy());
        assertEquals(RequestPolicy.READY, mine.getRequestPolicy());
    }

    @Test
    void testSetRequestPolicyForBuildingReturnsFalseForUnknown() {
        assertFalse(manager.setRequestPolicyForBuilding("Ghost", RequestPolicy.SJF));
    }

    @Test
    void testSetSourcePolicyForBuildingReturnsFalseForUnknown() {
        assertFalse(manager.setSourcePolicyForBuilding("Ghost", SourcePolicy.SIMPLE_LAT));
    }

    @Test
    void testSetRequestPolicyForBuildingOverridesDefault() {
        assertTrue(manager.setRequestPolicyForBuilding("Ha", RequestPolicy.SJF));
        assertEquals(RequestPolicy.SJF, factory.getRequestPolicy());
        assertFalse(factory.usesDefaultRequestPolicy());
    }

    @Test
    void testSetSourcePolicyForBuildingOverridesDefault() {
        assertTrue(manager.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT));
        assertEquals(SourcePolicy.RECURSIVE_LAT, factory.getSourcePolicy());
        assertFalse(factory.usesDefaultSourcePolicy());
    }

    @Test
    void testResetRequestPolicyForBuildingRestoresDefault() {
        manager.setDefaultRequestPolicy(RequestPolicy.READY);
        manager.setRequestPolicyForBuilding("Ha", RequestPolicy.SJF);

        assertTrue(manager.resetRequestPolicyForBuilding("Ha"));

        assertEquals(RequestPolicy.READY, factory.getRequestPolicy());
        assertTrue(factory.usesDefaultRequestPolicy());
    }

    @Test
    void testResetSourcePolicyForBuildingRestoresDefault() {
        manager.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);
        manager.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT);

        assertTrue(manager.resetSourcePolicyForBuilding("Ha"));

        assertEquals(SourcePolicy.SIMPLE_LAT, factory.getSourcePolicy());
        assertTrue(factory.usesDefaultSourcePolicy());
    }

    @Test
    void testResetRequestPolicyReturnsFalseForUnknown() {
        assertFalse(manager.resetRequestPolicyForBuilding("Ghost"));
    }

    @Test
    void testResetSourcePolicyReturnsFalseForUnknown() {
        assertFalse(manager.resetSourcePolicyForBuilding("Ghost"));
    }

    @Test
    void testSetAllRequestPoliciesOverridesEverything() {
        manager.setAllRequestPolicies(RequestPolicy.READY);

        assertEquals(RequestPolicy.READY, mine.getRequestPolicy());
        assertEquals(RequestPolicy.READY, factory.getRequestPolicy());
        assertFalse(mine.usesDefaultRequestPolicy());
        assertFalse(factory.usesDefaultRequestPolicy());
    }

    @Test
    void testSetAllSourcePoliciesOverridesEverything() {
        manager.setAllSourcePolicies(SourcePolicy.RECURSIVE_LAT);

        assertEquals(SourcePolicy.RECURSIVE_LAT, mine.getSourcePolicy());
        assertEquals(SourcePolicy.RECURSIVE_LAT, factory.getSourcePolicy());
        assertFalse(mine.usesDefaultSourcePolicy());
        assertFalse(factory.usesDefaultSourcePolicy());
    }

    @Test
    void testResetAllRequestPoliciesToDefault() {
        manager.setRequestPolicyForBuilding("M", RequestPolicy.SJF);
        manager.setRequestPolicyForBuilding("Ha", RequestPolicy.READY);
        manager.setDefaultRequestPolicy(RequestPolicy.FIFO);

        manager.resetAllRequestPoliciesToDefault();

        assertEquals(RequestPolicy.FIFO, mine.getRequestPolicy());
        assertEquals(RequestPolicy.FIFO, factory.getRequestPolicy());
        assertTrue(mine.usesDefaultRequestPolicy());
        assertTrue(factory.usesDefaultRequestPolicy());
    }

    @Test
    void testResetAllSourcePoliciesToDefault() {
        manager.setSourcePolicyForBuilding("M", SourcePolicy.SIMPLE_LAT);
        manager.setSourcePolicyForBuilding("Ha", SourcePolicy.RECURSIVE_LAT);
        manager.setDefaultSourcePolicy(SourcePolicy.QLEN);

        manager.resetAllSourcePoliciesToDefault();

        assertEquals(SourcePolicy.QLEN, mine.getSourcePolicy());
        assertEquals(SourcePolicy.QLEN, factory.getSourcePolicy());
        assertTrue(mine.usesDefaultSourcePolicy());
        assertTrue(factory.usesDefaultSourcePolicy());
    }

    @Test
    void testApplyDefaultPoliciesToNewBuilding() {
        manager.setDefaultRequestPolicy(RequestPolicy.SJF);
        manager.setDefaultSourcePolicy(SourcePolicy.SIMPLE_LAT);

        Recipe r = new Recipe("bolt", new HashMap<>(), 1);
        Mine newMine = new Mine("NewM", r);
        manager.applyDefaultPoliciesTo(newMine);

        assertEquals(RequestPolicy.SJF, newMine.getRequestPolicy());
        assertEquals(SourcePolicy.SIMPLE_LAT, newMine.getSourcePolicy());
        assertTrue(newMine.usesDefaultRequestPolicy());
        assertTrue(newMine.usesDefaultSourcePolicy());
    }
}
