package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Road;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

/**
 * 2-D grid of buildings and road tiles.
 * Each cell is empty, a building, or a road tile.
 * addConnection() uses A* to route roads between two buildings
 * and returns the transit latency (number of intermediate road tiles).
 */
public class World {

    /** "x,y" → "building" | "road" */
    private final Map<String, String> grid = new HashMap<>();

    /** "x,y" → Road tile object */
    private final Map<String, Road> roads = new HashMap<>();

    /** Building name → [x, y] */
    private final Map<String, int[]> buildingPositions = new HashMap<>();

    // -----------------------------------------------------------------------
    // Grid setup
    // -----------------------------------------------------------------------

    /** Registers a building at (x, y). */
    public void placeBuilding(int x, int y, String name) {
        grid.put(key(x, y), "building");
        buildingPositions.put(name, new int[]{x, y});
    }

    /** Returns true if any building or road already occupies (x, y). */
    public boolean isOccupied(int x, int y) {
        return grid.containsKey(key(x, y));
    }

    // -----------------------------------------------------------------------
    // Connection planning
    // -----------------------------------------------------------------------

    /**
     * Plans a road from (srcX,srcY) to (dstX,dstY) using A*.
     * Cost: existing road/destination = 1, empty cell (new road) = 2.
     * Places road tiles in empty intermediate cells.
     *
     * @return transit latency in cycles (= number of intermediate road tiles)
     * @throws IllegalStateException if no path exists within search bounds
     */
    public int addConnection(int srcX, int srcY, int dstX, int dstY) {
        List<int[]> path = findPath(srcX, srcY, dstX, dstY);
        if (path == null) {
            throw new IllegalStateException(
                    "No path found between (" + srcX + "," + srcY + ") and ("
                            + dstX + "," + dstY + ")");
        }

        // Place road tiles on intermediate cells (skip first and last: the buildings).
        for (int i = 1; i < path.size() - 1; i++) {
            int rx = path.get(i)[0];
            int ry = path.get(i)[1];
            String rk = key(rx, ry);
            if (!roads.containsKey(rk)) {
                roads.put(rk, new Road(rx, ry));
                grid.put(rk, "road");
            }
        }

        // Add directed exits along the path.
        for (int i = 0; i < path.size() - 1; i++) {
            int cx = path.get(i)[0], cy = path.get(i)[1];
            int nx = path.get(i + 1)[0], ny = path.get(i + 1)[1];
            Road road = roads.get(key(cx, cy));
            if (road != null) {
                road.addExit(nx, ny);
            }
        }

        return Math.max(0, path.size() - 2);
    }

    public int countNewRoadTilesForConnection(int srcX, int srcY, int dstX, int dstY) {
        List<int[]> path = findPath(srcX, srcY, dstX, dstY);
        if (path == null) {
            throw new IllegalStateException(
                    "No path found between (" + srcX + "," + srcY + ") and ("
                            + dstX + "," + dstY + ")");
        }

        int newRoadTiles = 0;
        for (int i = 1; i < path.size() - 1; i++) {
            String rk = key(path.get(i)[0], path.get(i)[1]);
            if (!roads.containsKey(rk)) {
                newRoadTiles++;
            }
        }
        return newRoadTiles;
    }

    // -----------------------------------------------------------------------
    // A* path-finding
    // -----------------------------------------------------------------------

    private static class PathNode implements Comparable<PathNode> {
        final int x, y;
        final int gCost; // cost so far
        final int fCost; // gCost + heuristic

        PathNode(int x, int y, int gCost, int fCost) {
            this.x = x; this.y = y;
            this.gCost = gCost; this.fCost = fCost;
        }

        @Override
        public int compareTo(PathNode o) {
            return Integer.compare(this.fCost, o.fCost);
        }
    }

    /**
     * A* from (srcX,srcY) to (dstX,dstY).
     * Returns the path as [x,y] pairs inclusive, or null if unreachable.
     */
    private List<int[]> findPath(int srcX, int srcY, int dstX, int dstY) {
        int dist = manhattan(srcX, srcY, dstX, dstY);
        int margin = Math.max(dist, 5) + 5;
        int minX = Math.min(srcX, dstX) - margin;
        int maxX = Math.max(srcX, dstX) + margin;
        int minY = Math.min(srcY, dstY) - margin;
        int maxY = Math.max(srcY, dstY) + margin;

        String startKey = key(srcX, srcY);
        String endKey   = key(dstX, dstY);

        Map<String, Integer> bestCost  = new HashMap<>();
        Map<String, String>  parentMap = new HashMap<>();

        PriorityQueue<PathNode> open = new PriorityQueue<>();
        open.add(new PathNode(srcX, srcY, 0, dist));
        bestCost.put(startKey, 0);
        parentMap.put(startKey, null);

        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

        while (!open.isEmpty()) {
            PathNode curr = open.poll();
            String currKey = key(curr.x, curr.y);
            Road currRoad = roads.get(currKey);

            if (currKey.equals(endKey)) {
                return reconstructPath(parentMap, startKey, endKey);
            }

            // Discard stale queue entries.
            if (curr.gCost > bestCost.getOrDefault(currKey, Integer.MAX_VALUE)) {
                continue;
            }

            for (int[] dir : dirs) {
                int nx = curr.x + dir[0];
                int ny = curr.y + dir[1];
                if (nx < minX || nx > maxX || ny < minY || ny > maxY) continue;

                String nKey = key(nx, ny);
                String cellType = grid.get(nKey);
                boolean isDestination = nKey.equals(endKey);
                boolean isExistingRoad = "road".equals(cellType);

                // Cannot pass through other buildings.
                if ("building".equals(cellType) && !isDestination) continue;

                // Reusing an existing road tile is only allowed when following
                // an already-established directed exit from the current road.
                // This prevents a reverse connection from simply overlaying
                // the opposite direction on top of an existing one-way path,
                // while still allowing a connection to branch from an
                // existing road into empty space.
                if (currRoad != null && isExistingRoad && !currRoad.hasExitTo(nx, ny)) {
                    continue;
                }

                int moveCost = (isDestination || "road".equals(cellType)) ? 1 : 2;
                int newG = curr.gCost + moveCost;

                if (newG < bestCost.getOrDefault(nKey, Integer.MAX_VALUE)) {
                    bestCost.put(nKey, newG);
                    parentMap.put(nKey, currKey);
                    int h = manhattan(nx, ny, dstX, dstY);
                    open.add(new PathNode(nx, ny, newG, newG + h));
                }
            }
        }

        return null; // unreachable within bounds
    }

    private List<int[]> reconstructPath(Map<String, String> parentMap,
                                        String startKey, String endKey) {
        List<int[]> path = new ArrayList<>();
        String cur = endKey;
        while (cur != null) {
            String[] parts = cur.split(",");
            path.add(0, new int[]{Integer.parseInt(parts[0]),
                                   Integer.parseInt(parts[1])});
            cur = parentMap.get(cur);
        }
        return path;
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static String key(int x, int y) { return x + "," + y; }

    private static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    /** Returns the [x, y] position of a building, or null if unknown. */
    public int[] getBuildingPosition(String name) {
        return buildingPositions.get(name);
    }

    /** Returns the current road tiles in the world. */
    public Collection<Road> getRoads() {
        return Collections.unmodifiableCollection(roads.values());
    }

    // -----------------------------------------------------------------------
    // Disconnect support (complex removal)
    // -----------------------------------------------------------------------

    /**
     * Removes a building from the grid (used when a building is demolished).
     */
    public void removeBuildingFromGrid(String name) {
        int[] pos = buildingPositions.get(name);
        if (pos != null) {
            grid.remove(key(pos[0], pos[1]));
            buildingPositions.remove(name);
        }
    }

    /**
     * Complex road cleanup after a connection is removed.
     *
     * <p>For every pair in {@code remainingPairs}, finds the shortest path through
     * the existing road network (following directed exits). Marks all intermediate
     * road tiles used by those paths. Deletes any road tile that was not marked.
     *
     * @param remainingPairs list of [srcName, dstName] pairs still active
     * @return map from "srcName->dstName" to the recomputed transit latency
     */
    public Map<String, Integer> cleanupUnusedRoads(List<String[]> remainingPairs) {
        Set<String> usedRoads = new HashSet<>();
        Map<String, Integer> newLatencies = new HashMap<>();

        for (String[] pair : remainingPairs) {
            int[] sp = buildingPositions.get(pair[0]);
            int[] dp = buildingPositions.get(pair[1]);
            if (sp == null || dp == null) continue;

            List<int[]> path = findPathOnExistingRoads(sp[0], sp[1], dp[0], dp[1]);
            if (path != null) {
                for (int i = 1; i < path.size() - 1; i++) {
                    usedRoads.add(key(path.get(i)[0], path.get(i)[1]));
                }
                newLatencies.put(pair[0] + "->" + pair[1], Math.max(0, path.size() - 2));
            }
        }

        Iterator<Map.Entry<String, Road>> it = roads.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Road> entry = it.next();
            if (!usedRoads.contains(entry.getKey())) {
                grid.remove(entry.getKey());
                it.remove();
            }
        }

        return newLatencies;
    }

    /**
     * BFS on existing road tiles following directed exits.
     * From a building cell (no Road object) any adjacent road or the destination is reachable.
     * From a road tile only cells reachable via stored directed exits are considered.
     */
    private List<int[]> findPathOnExistingRoads(int srcX, int srcY, int dstX, int dstY) {
        String startKey = key(srcX, srcY);
        String endKey   = key(dstX, dstY);

        if (startKey.equals(endKey)) {
            List<int[]> p = new ArrayList<>();
            p.add(new int[]{srcX, srcY});
            return p;
        }

        Map<String, String> parentMap = new HashMap<>();
        Queue<String> queue = new LinkedList<>();
        queue.add(startKey);
        parentMap.put(startKey, null);

        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

        while (!queue.isEmpty()) {
            String currKey = queue.poll();
            if (currKey.equals(endKey)) {
                return reconstructPath(parentMap, startKey, endKey);
            }

            String[] parts = currKey.split(",");
            int cx = Integer.parseInt(parts[0]);
            int cy = Integer.parseInt(parts[1]);
            Road currRoad = roads.get(currKey);

            for (int[] dir : dirs) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];
                String nKey = key(nx, ny);

                if (parentMap.containsKey(nKey)) continue;

                boolean isDestination = nKey.equals(endKey);
                boolean isRoad = roads.containsKey(nKey);

                if (currRoad != null) {
                    // Follow directed exits from road tiles
                    if (currRoad.hasExitTo(nx, ny) && (isRoad || isDestination)) {
                        parentMap.put(nKey, currKey);
                        queue.add(nKey);
                    }
                } else {
                    // From a building cell: can step onto any adjacent road or the destination
                    if (isRoad || isDestination) {
                        parentMap.put(nKey, currKey);
                        queue.add(nKey);
                    }
                }
            }
        }

        return null;
    }
}
