package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Building;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages the logical connection graph between buildings and the corresponding
 * road network in the {@link World} grid.
 *
 * <p>Owns the transit-latency map (producer → requester → road-segment count)
 * and coordinates with {@link World} to place and clean up road tiles.
 */
class ConnectionManager {

    private final World world;
    private final Map<String, Map<String, Integer>> transitLatencyMap = new HashMap<>();

    ConnectionManager(World world) {
        this.world = world;
    }

    /**
     * Places roads between {@code src} and {@code dst} and records the transit
     * latency. Safe to call multiple times for the same pair (roads are reused
     * and latency is updated to the minimum found).
     */
    void placeRoads(String src, String dst) {
        int[] sp = world.getBuildingPosition(src);
        int[] dp = world.getBuildingPosition(dst);
        int latency = world.addConnection(sp[0], sp[1], dp[0], dp[1]);
        transitLatencyMap
                .computeIfAbsent(src, k -> new HashMap<>())
                .merge(dst, latency, Math::min);
    }

    /**
     * Places roads and wires {@code source} as a supply source for
     * {@code target} if not already connected. Returns the transit latency.
     */
    int activateConnection(Building source, Building target) {
        placeRoads(source.getName(), target.getName());
        if (!target.getSources().contains(source)) {
            target.addSource(source);
        }
        return getTransitLatency(source.getName(), target.getName());
    }

    /**
     * Returns the transit latency (in cycles) from {@code producerName} to
     * {@code requesterName}. Returns 0 if no road connection exists (direct
     * adjacency / evolution-1 behaviour).
     */
    int getTransitLatency(String producerName, String requesterName) {
        return transitLatencyMap
                .getOrDefault(producerName, Collections.emptyMap())
                .getOrDefault(requesterName, 0);
    }

    /** Returns true if a live connection from {@code src} to {@code dst} exists. */
    boolean hasConnection(String src, String dst) {
        Map<String, Integer> srcMap = transitLatencyMap.get(src);
        return srcMap != null && srcMap.containsKey(dst);
    }

    /**
     * Removes the single connection from {@code src} to {@code dst} from the
     * latency map (does not clean up road tiles).
     */
    void removeConnection(String src, String dst) {
        Map<String, Integer> srcMap = transitLatencyMap.get(src);
        if (srcMap == null) {
            return;
        }
        srcMap.remove(dst);
        if (srcMap.isEmpty()) {
            transitLatencyMap.remove(src);
        }
    }

    /**
     * Removes all latency-map entries that involve {@code buildingName} as
     * either source or destination (does not clean up road tiles).
     */
    void removeAllConnectionsFor(String buildingName) {
        transitLatencyMap.remove(buildingName);
        for (Map<String, Integer> map : transitLatencyMap.values()) {
            map.remove(buildingName);
        }
    }

    /**
     * Asks {@link World} to remove road tiles that are no longer needed by any
     * remaining connection, then rebuilds the latency map from the result.
     *
     * <p>Call this after any {@link #removeConnection} or
     * {@link #removeAllConnectionsFor} to keep road tiles in sync.
     */
    void cleanupRoads() {
        List<String[]> remaining = getRemainingConnections();
        Map<String, Integer> newLatencies = world.cleanupUnusedRoads(remaining);
        rebuildFromCleanup(newLatencies);
    }

    // -----------------------------------------------------------------------
    // Package-private helpers used by tests
    // -----------------------------------------------------------------------

    /** Returns all (src, dst) connection pairs currently in the latency map. */
    List<String[]> getRemainingConnections() {
        List<String[]> pairs = new ArrayList<>();
        for (Map.Entry<String, Map<String, Integer>> outer : transitLatencyMap.entrySet()) {
            for (String dst : outer.getValue().keySet()) {
                pairs.add(new String[]{outer.getKey(), dst});
            }
        }
        return pairs;
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private void rebuildFromCleanup(Map<String, Integer> newLatencies) {
        transitLatencyMap.clear();
        for (Map.Entry<String, Integer> entry : newLatencies.entrySet()) {
            String[] parts = entry.getKey().split("->");
            transitLatencyMap
                    .computeIfAbsent(parts[0], k -> new HashMap<>())
                    .put(parts[1], entry.getValue());
        }
    }
}
