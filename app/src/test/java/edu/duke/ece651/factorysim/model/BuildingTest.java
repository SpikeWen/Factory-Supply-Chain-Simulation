package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

public class BuildingTest {
  private int invokeSelectOrderIndexToStart(Building building) throws Exception {
    Method method = Building.class.getDeclaredMethod("selectOrderIndexToStart");
    method.setAccessible(true);
    return (int) method.invoke(building);
  }

  @Test
  public void testSetSources() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Building b1 = new Mine("M1", r);
    Building b2 = new Mine("M2", r);

    List<Building> sources = new ArrayList<>();
    sources.add(b2);
    b1.setSources(sources);

    assertEquals(1, b1.getSources().size());
    assertEquals("M2", b1.getSources().get(0).getName());
  }

  @Test
  public void testDefaultLocationStartsAtOrigin() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Building building = new Mine("M1", r);

    assertEquals(0, building.getX());
    assertEquals(0, building.getY());
  }

  @Test
  public void testSetLocation() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Building building = new Mine("M1", r);

    building.setLocation(8, 13);

    assertEquals(8, building.getX());
    assertEquals(13, building.getY());
  }

  @Test
  public void testTryStartWorkVerbosity2Ready() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] counter = {0};
    mine.processRequest("iron", null, counter, 0, 0, ps);
    mine.tryStartWork(0, 2, ps);
    String out = buf.toString();
    assertTrue(out.contains("[recipe selection]: M has fifo on cycle 0"));
    assertTrue(out.contains("0: is ready"));
    assertTrue(out.contains("Selecting 0"));
  }

  @Test
  public void testTryStartWorkVerbosity2NotReady() {
    Recipe mr = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", mr);
    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe fr = new Recipe("tool", ing, 1);
    Map<String, Recipe> reg = new HashMap<>();
    reg.put("tool", fr);
    FactoryType ft = new FactoryType("T", List.of("tool"));
    Factory factory = new Factory("F", ft, List.of(mine), reg);
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] counter = {0};
    factory.processRequest("tool", null, counter, 0, 0, ps);
    factory.tryStartWork(0, 2, ps);
    String out = buf.toString();
    assertTrue(out.contains("is not ready, waiting on {iron}"));
  }

  @Test
  public void testTryStartWorkVerbosity2MultiMissing() {
    Recipe mr1 = new Recipe("iron", Map.of(), 1);
    Recipe mr2 = new Recipe("wood", Map.of(), 1);
    Mine mine1 = new Mine("M1", mr1);
    Mine mine2 = new Mine("M2", mr2);
    Map<String, Integer> ing = new LinkedHashMap<>();
    ing.put("iron", 2);
    ing.put("wood", 1);
    Recipe fr = new Recipe("combo", ing, 1);
    Map<String, Recipe> reg = new HashMap<>();
    reg.put("combo", fr);
    FactoryType ft = new FactoryType("T", List.of("combo"));
    Factory factory = new Factory("F", ft, List.of(mine1, mine2), reg);
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] counter = {0};
    factory.processRequest("combo", null, counter, 0, 0, ps);
    factory.tryStartWork(0, 2, ps);
    String out = buf.toString();
    assertTrue(out.contains("2x iron, wood"));
  }

  @Test
  public void testGetConstructionCostReturnsUnmodifiableView() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.markUnderConstruction(Map.of("iron", 2));

    Map<String, Integer> cost = mine.getConstructionCost();

    assertEquals(2, cost.get("iron"));
    assertThrows(UnsupportedOperationException.class, () -> cost.put("wood", 1));
  }

  @Test
  public void testConsumeItemsExactlyDepletesToZero() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.receiveItem("iron", 2);

    mine.consumeItems(Map.of("iron", 2));

    assertFalse(mine.hasItems(Map.of("iron", 1)));
  }

  @Test
  public void testConsumeItemsWithPositiveRemainder() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.receiveItem("iron", 3);

    mine.consumeItems(Map.of("iron", 1));

    assertTrue(mine.hasItems(Map.of("iron", 2)));
  }

  @Test
  public void testCompleteConstructionNoOpWhenNotUnderConstruction() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);

    mine.completeConstruction();

    assertFalse(mine.isUnderConstruction());
  }

  @Test
  public void testCompleteConstructionNoOpWhenMaterialsMissing() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.markUnderConstruction(Map.of("iron", 1));

    mine.completeConstruction();

    assertTrue(mine.isUnderConstruction());
  }

  @Test
  public void testReadyPolicyStartsOldestReadyOrder() {
    Map<String, Integer> slowIngredients = new HashMap<>();
    slowIngredients.put("iron", 1);
    Map<String, Integer> fastIngredients = new HashMap<>();
    fastIngredients.put("wood", 1);

    Recipe slowRecipe = new Recipe("slow", slowIngredients, 10);
    Recipe fastRecipe = new Recipe("fast", fastIngredients, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("slow", slowRecipe);
    registry.put("fast", fastRecipe);

    Factory factory = new Factory("F",
            new FactoryType("T", List.of("slow", "fast")),
            List.of(),
            registry);
    factory.orderQueue.add(new Order(0, "slow", null, slowIngredients, 10));
    factory.orderQueue.add(new Order(1, "fast", null, fastIngredients, 2));
    factory.receiveItem("wood", 1);
    factory.setExplicitRequestPolicy(RequestPolicy.READY);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    factory.tryStartWork(7, 2, ps);

    assertEquals("fast", factory.currentWork.getItemName());
    assertTrue(buf.toString().contains("[recipe selection]: F has ready on cycle 7"));
    assertTrue(buf.toString().contains("Selecting 1"));
  }

  @Test
  public void testSjfPolicyStartsShortestReadyOrder() {
    Map<String, Integer> noIngredients = new HashMap<>();
    Recipe slowRecipe = new Recipe("slow", noIngredients, 10);
    Recipe fastRecipe = new Recipe("fast", noIngredients, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("slow", slowRecipe);
    registry.put("fast", fastRecipe);

    Factory factory = new Factory("F",
            new FactoryType("T", List.of("slow", "fast")),
            List.of(),
            registry);
    factory.orderQueue.add(new Order(0, "slow", null, noIngredients, 10));
    factory.orderQueue.add(new Order(1, "fast", null, noIngredients, 2));
    factory.setExplicitRequestPolicy(RequestPolicy.SJF);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    factory.tryStartWork(9, 2, ps);

    assertEquals("fast", factory.currentWork.getItemName());
    assertTrue(buf.toString().contains("[recipe selection]: F has sjf on cycle 9"));
    assertTrue(buf.toString().contains("Selecting 1"));
  }

  @Test
  public void testReadyAndSjfPoliciesHandleNoReadyOrders() {
    Map<String, Integer> ingredients = new HashMap<>();
    ingredients.put("iron", 1);
    Recipe recipe = new Recipe("tool", ingredients, 3);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("tool", recipe);
    Factory factory = new Factory("F",
            new FactoryType("T", List.of("tool")),
            List.of(),
            registry);
    factory.orderQueue.add(new Order(0, "tool", null, ingredients, 3));
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);

    factory.setExplicitRequestPolicy(RequestPolicy.READY);
    factory.tryStartWork(1, 2, ps);
    assertEquals(null, factory.currentWork);

    factory.setExplicitRequestPolicy(RequestPolicy.SJF);
    factory.tryStartWork(2, 2, ps);
    assertEquals(null, factory.currentWork);
  }

  @Test
  public void testSelectOrderIndexToStartSjfSkipsBlockedOrdersAndChoosesShortestReady() throws Exception {
    Map<String, Integer> blockedIngredients = new HashMap<>();
    blockedIngredients.put("iron", 1);
    Recipe blockedRecipe = new Recipe("blocked", blockedIngredients, 9);
    Recipe mediumRecipe = new Recipe("medium", Map.of(), 5);
    Recipe fastRecipe = new Recipe("fast", Map.of(), 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("blocked", blockedRecipe);
    registry.put("medium", mediumRecipe);
    registry.put("fast", fastRecipe);

    Factory factory = new Factory("F",
            new FactoryType("T", List.of("blocked", "medium", "fast")),
            List.of(),
            registry);
    factory.orderQueue.add(new Order(0, "blocked", null, blockedIngredients, 9));
    factory.orderQueue.add(new Order(1, "medium", null, Map.of(), 5));
    factory.orderQueue.add(new Order(2, "fast", null, Map.of(), 2));
    factory.setExplicitRequestPolicy(RequestPolicy.SJF);

    assertEquals(2, invokeSelectOrderIndexToStart(factory));
  }

  @Test
  public void testSelectOrderIndexToStartReturnsMinusOneForUnknownPolicyObject() throws Exception {
    Recipe readyRecipe = new Recipe("ready", Map.of(), 1);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("ready", readyRecipe);

    Factory factory = new Factory("F",
            new FactoryType("T", List.of("ready")),
            List.of(),
            registry);
    factory.orderQueue.add(new Order(0, "ready", null, Map.of(), 1));
    factory.setExplicitRequestPolicy(null);

    assertEquals(-1, invokeSelectOrderIndexToStart(factory));
  }

  @Test
  public void testRequestPolicyRejectsUnknownName() {
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> RequestPolicy.fromName("not-a-policy"));

    assertEquals("Unknown request policy: not-a-policy", exception.getMessage());
  }

  // ---------------------------------------------------------------------
  // Coverage for protected helpers / dead-path guards in Building.java
  // ---------------------------------------------------------------------

  /** Exposes the protected {@code safeAdd} helper for direct branch testing. */
  private static final class SafeAddProbe extends Mine {
    SafeAddProbe() {
      super("Probe", new Recipe("probe", Map.of(), 1));
    }

    int expose(int left, int right) {
      return safeAdd(left, right);
    }

    int unreachable() {
      return EstimateResult.UNREACHABLE;
    }
  }

  @Test
  public void testSafeAddReturnsUnreachableWhenLeftOperandIsSaturated() {
    SafeAddProbe probe = new SafeAddProbe();

    assertEquals(probe.unreachable(), probe.expose(probe.unreachable(), 1));
  }

  @Test
  public void testSafeAddReturnsUnreachableWhenRightOperandIsSaturated() {
    SafeAddProbe probe = new SafeAddProbe();

    assertEquals(probe.unreachable(), probe.expose(1, probe.unreachable()));
  }

  @Test
  public void testSafeAddReturnsUnreachableWhenSumWouldOverflow() {
    SafeAddProbe probe = new SafeAddProbe();
    int almost = probe.unreachable() - 1;

    // almost + almost > UNREACHABLE, but neither operand is UNREACHABLE by itself.
    assertEquals(probe.unreachable(), probe.expose(almost, almost));
  }

  @Test
  public void testSafeAddPropagatesSmallPositiveTotal() {
    SafeAddProbe probe = new SafeAddProbe();

    assertEquals(7, probe.expose(3, 4));
  }

  @Test
  public void testSelectSourceConvenienceWrapperAgreesWithScoredDecision() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("M", r);

    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe toolRecipe = new Recipe("tool", ing, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("tool", toolRecipe);
    registry.put("iron", r);

    SelectSourceProbe factory = new SelectSourceProbe(ironMine, registry);

    Building chosen = factory.exposeSelectSource("iron");
    assertSame(ironMine, chosen);

    Building chosenMissing = factory.exposeSelectSource("unobtainium");
    assertNull(chosenMissing);
  }

  /** Helper factory that exposes {@code selectSource(...)} to external tests. */
  private static final class SelectSourceProbe extends Factory {
    SelectSourceProbe(Mine source, Map<String, Recipe> registry) {
      super("Probe",
          new FactoryType("ProbeType", List.of("tool")),
          List.of(source),
          registry);
    }

    Building exposeSelectSource(String ingredient) {
      return selectSource(ingredient);
    }
  }

  @Test
  public void testSimpleLatencySourcePolicyChoosesLowerQueueBuilding() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine lightlyLoaded = new Mine("Light", r);
    Mine heavilyLoaded = new Mine("Heavy", r);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] c = {0};
    // Pre-load Heavy with two orders; queue totals 2 vs 0.
    heavilyLoaded.processRequest("iron", null, c, 0, 0, ps);
    heavilyLoaded.processRequest("iron", null, c, 0, 0, ps);

    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe toolRecipe = new Recipe("tool", ing, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("tool", toolRecipe);
    registry.put("iron", r);

    Factory factory = new Factory("F",
        new FactoryType("T", List.of("tool")),
        List.of(heavilyLoaded, lightlyLoaded),
        registry);
    factory.setExplicitSourcePolicy(SourcePolicy.SIMPLE_LAT);

    factory.processRequest("tool", null, c, 0, 0, ps);

    // The lightly-loaded mine should get the request because SIMPLE_LAT ranks
    // by queued latency.
    assertEquals(1, lightlyLoaded.getQueueSize());
    assertEquals(2, heavilyLoaded.getQueueSize());
  }

  @Test
  public void testRecursiveLatencyFiltersUnrelatedSourcesAndFallsBackCorrectly() {
    Recipe ironRecipe = new Recipe("iron", Map.of(), 1);
    Recipe woodRecipe = new Recipe("wood", Map.of(), 1);
    Mine ironMine = new Mine("IronMine", ironRecipe);
    Mine woodMine = new Mine("WoodMine", woodRecipe);

    Map<String, Integer> ing = new LinkedHashMap<>();
    ing.put("iron", 1);
    Recipe toolRecipe = new Recipe("tool", ing, 2);

    Map<String, Recipe> registry = new HashMap<>();
    registry.put("iron", ironRecipe);
    registry.put("wood", woodRecipe);
    registry.put("tool", toolRecipe);

    Factory factory = new Factory("F",
        new FactoryType("T", List.of("tool")),
        // Put the wood mine first to force the canProduce(iron) filter
        // to skip a source.
        List.of(woodMine, ironMine),
        registry);
    factory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] c = {0};
    factory.processRequest("tool", null, c, 0, 0, ps);

    // Only IronMine should receive the request.
    assertEquals(0, woodMine.getQueueSize());
    assertEquals(1, ironMine.getQueueSize());
  }

  @Test
  public void testRecursiveLatencyPicksFirstSourceOnScoreTie() {
    Recipe ironRecipe = new Recipe("iron", Map.of(), 1);
    Mine mineA = new Mine("MineA", ironRecipe);
    Mine mineB = new Mine("MineB", ironRecipe);

    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1);
    Recipe toolRecipe = new Recipe("tool", ing, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("iron", ironRecipe);
    registry.put("tool", toolRecipe);

    Factory factory = new Factory("F",
        new FactoryType("T", List.of("tool")),
        List.of(mineA, mineB),
        registry);
    factory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] c = {0};
    factory.processRequest("tool", null, c, 0, 0, ps);

    // Tie on score: first-listed source wins. Covers the
    // "score >= bestScore" false branch of selectSourceForEstimate.
    assertEquals(1, mineA.getQueueSize());
    assertEquals(0, mineB.getQueueSize());
  }

  @Test
  public void testSourceSelectionReturnsNullWhenNoSourceCanProduce() {
    Recipe woodRecipe = new Recipe("wood", Map.of(), 1);
    Mine woodMine = new Mine("WoodMine", woodRecipe);

    Map<String, Integer> ing = new HashMap<>();
    ing.put("iron", 1); // requires iron, but only a wood mine is configured
    Recipe toolRecipe = new Recipe("tool", ing, 2);
    Map<String, Recipe> registry = new HashMap<>();
    registry.put("wood", woodRecipe);
    registry.put("tool", toolRecipe);

    Factory factory = new Factory("F",
        new FactoryType("T", List.of("tool")),
        List.of(woodMine),
        registry);
    factory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] c = {0};
    factory.processRequest("tool", null, c, 0, 0, ps);

    // Non-viable requests are now rejected before the order is enqueued.
    assertEquals(0, factory.getQueueSize());
    assertEquals(0, woodMine.getQueueSize());
  }

  // ---------------------------------------------------------------------
  // Tests covering Building.estimateProductionLatency /
  // Building.selectSourceForEstimate / Building.SourceEstimateDecision.
  // These paths are only exercised end-to-end when a factory with a
  // recipe that has ingredients is estimated recursively, so we use a
  // same-package probe to reach the protected surface directly.
  // ---------------------------------------------------------------------

  /** Exposes protected estimation hooks on Factory for branch coverage. */
  private static final class EstimateProbe extends Factory {
    EstimateProbe(String name, FactoryType type, List<Building> sources,
                  Map<String, Recipe> registry) {
      super(name, type, sources, registry);
    }

    EstimateResult exposeEstimate(String itemName) {
      return estimateProductionLatency(itemName);
    }

    EstimateResult exposeEstimate(String itemName, PlanningState state,
                                   Set<String> visiting) {
      return estimateProductionLatency(itemName, state, visiting);
    }

    SourceEstimateDecision exposeSelect(String ingredient,
                                         PlanningState state,
                                         Set<String> visiting) {
      return selectSourceForEstimate(ingredient, state, visiting);
    }

    int exposeComputeScore(String ingredient, Building source) {
      return computeSourceScore(ingredient, source);
    }

    int unreachable() {
      return EstimateResult.UNREACHABLE;
    }
  }

  private static Map<String, Recipe> registryOf(Recipe... recipes) {
    Map<String, Recipe> out = new HashMap<>();
    for (Recipe r : recipes) {
      out.put(r.getOutput(), r);
    }
    return out;
  }

  @Test
  public void testEstimateProductionLatencyReturnsUnreachableForUnknownItem() {
    // Covers line 398 true-branch: recipe == null → immediate unreachable.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, new Recipe("tool",
            new HashMap<>(Map.of("iron", 1)), 2)));

    Building.EstimateResult r = probe.exposeEstimate("unknown-item");

    assertTrue(r.isUnreachable());
  }

  @Test
  public void testEstimateProductionLatencyBreaksSelfVisitLoops() {
    // Covers line 403 true-branch: the visit-key has already been seen,
    // so the recursion must bail with an unreachable result.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, toolRecipe));

    Set<String> visiting = new HashSet<>();
    visiting.add("F|tool"); // pre-seed the guard so the add(...) returns false.

    Building.EstimateResult r = probe.exposeEstimate(
        "tool", new Building.PlanningState(), visiting);

    assertTrue(r.isUnreachable());
  }

  @Test
  public void testEstimateProductionLatencyPropagatesUnreachableIngredient() {
    // Covers line 417 true-branch + 418-419: selectSourceForEstimate
    // returned a null/unreachable decision for the ingredient, so the
    // outer estimate must propagate the unreachable state back up.
    Recipe wood = new Recipe("wood", Map.of(), 1);
    Mine woodMine = new Mine("W", wood);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2); // iron can't come from woodMine
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(woodMine),
        registryOf(wood, toolRecipe));
    probe.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    Building.EstimateResult r = probe.exposeEstimate("tool");

    assertTrue(r.isUnreachable());
  }

  @Test
  public void testSelectSourceForEstimateRecursiveLatencySelectsFirstSource() {
    // Covers line 455 true-branch (RECURSIVE_LAT recursion), the first
    // successful score<bestScore assignment at line 465, and the
    // "sourcePolicy IS RECURSIVE_LAT" false-branch of line 475 that
    // skips re-estimating the chosen best.  SourceEstimateDecision's
    // getSelectedSource / getSelectedResult getters are both dereferenced.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, toolRecipe));
    probe.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    Building.SourceEstimateDecision decision = probe.exposeSelect(
        "iron", new Building.PlanningState(), new HashSet<>());

    assertSame(ironMine, decision.getSelectedSource());
    assertFalse(decision.getSelectedResult().isUnreachable());
  }

  @Test
  public void testSelectSourceForEstimateSimpleLatencyAssignsNonRecursiveScore() {
    // Covers line 459 true-branch (SIMPLE_LAT) and the line 475
    // true-branch that re-estimates best when the policy ISN'T
    // RECURSIVE_LAT.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, toolRecipe));
    probe.setExplicitSourcePolicy(SourcePolicy.SIMPLE_LAT);

    Building.SourceEstimateDecision decision = probe.exposeSelect(
        "iron", new Building.PlanningState(), new HashSet<>());

    assertSame(ironMine, decision.getSelectedSource());
    assertFalse(decision.getSelectedResult().isUnreachable());
  }

  @Test
  public void testSelectSourceForEstimateQlenPolicyFallsThroughToQueueSize() {
    // Default sourcePolicy is QLEN, which exercises the implicit "else"
    // branch at line 462 of selectSourceForEstimate.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, toolRecipe));

    Building.SourceEstimateDecision decision = probe.exposeSelect(
        "iron", new Building.PlanningState(), new HashSet<>());

    assertSame(ironMine, decision.getSelectedSource());
  }

  @Test
  public void testSelectSourceForEstimateKeepsFirstSourceWhenSecondScoresWorse() {
    // Covers line 465 false-branch: the second source's score is NOT
    // less than bestScore, so the decision still points to the first.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine fresh = new Mine("Fresh", iron);
    Mine loaded = new Mine("Loaded", iron);

    // Queue a couple of orders into the "loaded" mine so its queue size
    // is larger than the fresh mine's.
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    PrintStream ps = new PrintStream(buf);
    int[] c = {0};
    loaded.processRequest("iron", null, c, 0, 0, ps);
    loaded.processRequest("iron", null, c, 0, 0, ps);

    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(fresh, loaded),
        registryOf(iron, toolRecipe));

    Building.SourceEstimateDecision decision = probe.exposeSelect(
        "iron", new Building.PlanningState(), new HashSet<>());

    assertSame(fresh, decision.getSelectedSource());
  }

  @Test
  public void testSelectSourceForEstimateReturnsNullDecisionWhenNoCandidate() {
    // Covers line 472 true-branch: no source can produce the ingredient,
    // so the decision is null/unreachable.  Also exercises
    // SourceEstimateDecision.getSelectedSource == null.
    Recipe wood = new Recipe("wood", Map.of(), 1);
    Mine woodMine = new Mine("W", wood);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(woodMine),
        registryOf(wood, toolRecipe));

    Building.SourceEstimateDecision decision = probe.exposeSelect(
        "iron", new Building.PlanningState(), new HashSet<>());

    assertNull(decision.getSelectedSource());
    assertTrue(decision.getSelectedResult().isUnreachable());
  }

  @Test
  public void testEstimateProductionLatencyRecursiveChainFactoryFactoryMine() {
    // Two-level chain: outer factory -> inner factory -> iron mine.
    // Outer factory's recipe needs a sub-assembly ("widget") produced by
    // the inner factory, which in turn needs iron.  This is the scenario
    // that fully exercises estimateProductionLatency's ingredient loop
    // (line 411) with multi-quantity iteration, and drives the
    // RECURSIVE_LAT selectSourceForEstimate path for a non-raw source.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);

    Recipe widget = new Recipe("widget",
        new HashMap<>(Map.of("iron", 2)), 3);
    Map<String, Recipe> innerRegistry = registryOf(iron, widget);
    Factory widgetFactory = new Factory(
        "Widgets",
        new FactoryType("WT", List.of("widget")),
        List.of(ironMine),
        innerRegistry);
    widgetFactory.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    Recipe gizmo = new Recipe("gizmo",
        new HashMap<>(Map.of("widget", 1)), 4);
    EstimateProbe outer = new EstimateProbe(
        "Outer",
        new FactoryType("OT", List.of("gizmo")),
        List.of(widgetFactory),
        registryOf(iron, widget, gizmo));
    outer.setExplicitSourcePolicy(SourcePolicy.RECURSIVE_LAT);

    Building.EstimateResult r = outer.exposeEstimate("gizmo");

    assertFalse(r.isUnreachable());
    // Latency should reflect the full chain (iron→widget→gizmo); the
    // exact value depends on queue accounting so we only assert it is
    // strictly positive and not saturated.
    assertTrue(r.getEstimatedLatency() > 0);
    assertTrue(r.getEstimatedLatency() < outer.unreachable());
  }

  // -----------------------------------------------------------------------
  // Coverage for Building.java branches not reached by existing tests
  // -----------------------------------------------------------------------

  /** Covers Building line 173: removePendingConstructionReceipts puts back partial remainder. */
  @Test
  public void testRemovePendingConstructionReceiptsPartialLeaveRemainder() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.addPendingConstructionReceipts(Map.of("iron", 3));
    mine.removePendingConstructionReceipts(Map.of("iron", 1)); // remaining = 2 > 0 → line 173
    assertTrue(mine.isAwaitingConstructionItem("iron")); // 2 still pending
  }

  /** Covers Building line 170 true + 171: full removal of pending receipts. */
  @Test
  public void testRemovePendingConstructionReceiptsFullRemovalClears() {
    Recipe r = new Recipe("iron", Map.of(), 1);
    Mine mine = new Mine("M", r);
    mine.addPendingConstructionReceipts(Map.of("iron", 2));
    mine.removePendingConstructionReceipts(Map.of("iron", 2)); // remaining = 0 → line 170/171
    assertFalse(mine.isAwaitingConstructionItem("iron"));
  }

  /** Covers Building lines 250-251: cycle detection in canAcceptRequest for a circular factory chain. */
  @Test
  public void testCanAcceptRequestCycleDetectionInFactory() {
    // recipe "a" needs "b"; recipe "b" needs "a" — circular dependency
    Map<String, Integer> aIngr = new HashMap<>();
    aIngr.put("b", 1);
    Map<String, Integer> bIngr = new HashMap<>();
    bIngr.put("a", 1);
    Recipe aRecipe = new Recipe("a", aIngr, 1);
    Recipe bRecipe = new Recipe("b", bIngr, 1);
    Map<String, Recipe> reg = new HashMap<>();
    reg.put("a", aRecipe);
    reg.put("b", bRecipe);

    FactoryType typeA = new FactoryType("TA", List.of("a"));
    FactoryType typeB = new FactoryType("TB", List.of("b"));
    Factory factA = new Factory("FA", typeA, new ArrayList<>(), reg);
    Factory factB = new Factory("FB", typeB, new ArrayList<>(), reg);
    factA.sources.add(factB); // protected field, same package
    factB.sources.add(factA);

    // FA.canAcceptRequest("a") → needs "b" → FB.canAcceptRequest("b") →
    //   needs "a" → FA.canAcceptRequest("a") → visitKey already in set
    //   → returns false (lines 250-251)
    assertFalse(factA.canAcceptRequest("a"));
  }

  /** Covers Building line 382 false branch: SJF skips orders whose latency is not the shortest. */
  @Test
  public void testSjfSelectsLowestLatencyWhenFastOrderComesFirst() throws Exception {
    // fast(2) first → bestLatency=2; slow(10) → 10 < 2 is FALSE → line 382 false branch
    Map<String, Integer> noIngr = new HashMap<>();
    Recipe fastRecipe = new Recipe("fast", noIngr, 2);
    Recipe slowRecipe = new Recipe("slow", noIngr, 10);
    Map<String, Recipe> reg = new HashMap<>();
    reg.put("fast", fastRecipe);
    reg.put("slow", slowRecipe);

    Factory factory = new Factory("F",
        new FactoryType("T", List.of("fast", "slow")),
        List.of(),
        reg);
    factory.orderQueue.add(new Order(0, "fast", null, noIngr, 2));
    factory.orderQueue.add(new Order(1, "slow", null, noIngr, 10));
    factory.setExplicitRequestPolicy(RequestPolicy.SJF);

    assertEquals(0, invokeSelectOrderIndexToStart(factory)); // fast wins
  }

  @Test
  public void testComputeSourceScoreReturnsUnreachableForNullPolicy() {
    // Covers line 388: the "none of the above" fall-through returning
    // EstimateResult.UNREACHABLE when sourcePolicy is not a recognised
    // value.  Forcing sourcePolicy = null is the only legal way to
    // reach this branch through the public API.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);
    Recipe toolRecipe = new Recipe("tool",
        new HashMap<>(Map.of("iron", 1)), 2);
    EstimateProbe probe = new EstimateProbe(
        "F",
        new FactoryType("T", List.of("tool")),
        List.of(ironMine),
        registryOf(iron, toolRecipe));
    probe.setExplicitSourcePolicy(null);

    int score = probe.exposeComputeScore("iron", ironMine);

    assertEquals(probe.unreachable(), score);
  }

  @Test
  public void testSourceEstimateDecisionGettersExposeConstructorArgs() {
    // Directly exercises Building.SourceEstimateDecision's getters so
    // getSelectedSource no longer shows as an uncovered method in Clover.
    Recipe iron = new Recipe("iron", Map.of(), 1);
    Mine ironMine = new Mine("IM", iron);

    Building.PlanningState state = new Building.PlanningState();
    Building.EstimateResult result = Building.EstimateResult.unreachable(state);
    Building.SourceEstimateDecision decision =
        new Building.SourceEstimateDecision(ironMine, result);

    assertSame(ironMine, decision.getSelectedSource());
    assertSame(result, decision.getSelectedResult());
  }

}
