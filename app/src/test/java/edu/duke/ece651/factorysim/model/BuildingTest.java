package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

public class BuildingTest {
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

//for coverage
  @Test
  public void testGetConstructionCostReturnsUnmodifiableView() {
      // Lines 164-165: getConstructionCost()
      Recipe r = new Recipe("iron", Map.of(), 1);
      Mine mine = new Mine("M", r);
      mine.markUnderConstruction(Map.of("iron", 2));
      Map<String, Integer> cost = mine.getConstructionCost();
      assertEquals(2, cost.get("iron"));
      assertThrows(UnsupportedOperationException.class, () -> cost.put("wood", 1));
  }

  @Test
  public void testConsumeItemsExactlyDepletesToZero() {
      // Line 185: remaining <= 0 → storage.remove(item)
      Recipe r = new Recipe("iron", Map.of(), 1);
      Mine mine = new Mine("M", r);
      mine.receiveItem("iron", 2);
      mine.consumeItems(Map.of("iron", 2)); // remaining = 0
      assertFalse(mine.hasItems(Map.of("iron", 1)));
  }

  @Test
  public void testConsumeItemsWithPositiveRemainder() {
      // Line 188: remaining > 0 → storage.put(item, remaining)
      Recipe r = new Recipe("iron", Map.of(), 1);
      Mine mine = new Mine("M", r);
      mine.receiveItem("iron", 3);
      mine.consumeItems(Map.of("iron", 1)); // remaining = 2
      assertTrue(mine.hasItems(Map.of("iron", 2)));
  }

  @Test
  public void testCompleteConstructionNoOpWhenNotUnderConstruction() {
      // Lines 194-195: !underConstruction → early return
      Recipe r = new Recipe("iron", Map.of(), 1);
      Mine mine = new Mine("M", r);
      mine.completeConstruction(); // not under construction → no-op
      assertFalse(mine.isUnderConstruction());
  }

  @Test
  public void testCompleteConstructionNoOpWhenMaterialsMissing() {
      // Lines 194-195: underConstruction but !hasConstructionMaterials → early return
      Recipe r = new Recipe("iron", Map.of(), 1);
      Mine mine = new Mine("M", r);
      mine.markUnderConstruction(Map.of("iron", 1)); // needs 1 iron
      // No iron received → hasConstructionMaterials() = false
      mine.completeConstruction();
      assertTrue(mine.isUnderConstruction()); // still under construction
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

}
