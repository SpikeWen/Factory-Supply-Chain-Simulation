package edu.duke.ece651.factorysim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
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

}
