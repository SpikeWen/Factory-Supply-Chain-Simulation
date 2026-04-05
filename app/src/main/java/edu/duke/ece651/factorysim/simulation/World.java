package edu.duke.ece651.factorysim.simulation;

import edu.duke.ece651.factorysim.model.Road;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Manages the 2-D grid of buildings and road tiles for the simulation world.
 *
 * <p>Each cell (x, y) is one of:
 * <ul>
 *   <li><b>empty</b> – nothing placed yet</li>
 *   <li><b>building</b> – occupied by a named building (1x1)</li>
 *   <li><b>road</b> – occupied by a {@link Road} tile with directed exits</li>
 * </ul>
 *
 * <p>When {@link #addConnection} is called, the class uses A* to find the path
 * that minimises {@code total_distance + new_roads_added}, places new road
 * tiles as needed along empty cells, and returns the transit latency (number
 * of road tiles between the two buildings).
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

    /**
     * Registers a building at the given position on the world grid.
     */
    public void placeBuilding(int x, int y, String name) {
        grid.put(key(x, y), "building");
        buildingPositions.put(name, new int[]{x, y});
    }

    // -----------------------------------------------------------------------
    // Connection planning
    // -----------------------------------------------------------------------

    /**
     * Plans and places a directed road connection from (srcX, srcY) to (dstX, dstY).
     *
     * <p>Cost model used by the A* search:
     * <ul>
     *   <li>Moving into an existing road cell or the destination building: cost 1</li>
     *   <li>Moving into an empty cell (new road tile needed): cost 2</li>
     * </ul>
     *
     * <p>After the path is found, road tiles are placed in every intermediate
     * empty cell and directed exits are added along the full route (existing
     * road tiles may receive additional exits; existing exits are never removed).
     *
     * @return transit latency in simulation cycles (= number of intermediate
     *         road tiles; 0 when the buildings are directly adjacent)
     * @throws IllegalStateException if no path can be found within search bounds
     */
    public int addConnection(int srcX, int srcY, int dstX, int dstY) {
        List<int[]> path = findPath(srcX, srcY, dstX, dstY);
        if (path == null) {
            throw new IllegalStateException(
                    "No path found between (" + srcX + "," + srcY + ") and ("
                            + dstX + "," + dstY + ")");
        }

        // Place road tiles along intermediate path cells (skip first and last,
        // which are the buildings).
        for (int i = 1; i < path.size() - 1; i++) {
            int rx = path.get(i)[0];
            int ry = path.get(i)[1];
            String rk = key(rx, ry);
            if (!roads.containsKey(rk)) {
                roads.put(rk, new Road(rx, ry));
                grid.put(rk, "road");
            }
        }

        // Add directed exits: road cells get an exit to the next cell.
        // Building cells are bidirectionally connected so no Road object needed.
        for (int i = 0; i < path.size() - 1; i++) {
            int cx = path.get(i)[0], cy = path.get(i)[1];
            int nx = path.get(i + 1)[0], ny = path.get(i + 1)[1];
            Road road = roads.get(key(cx, cy));
            if (road != null) {
                road.addExit(nx, ny);
            }
        }

        // Transit latency = number of intermediate road tiles.
        return Math.max(0, path.size() - 2);
    }

    // -----------------------------------------------------------------------
    // A* path-finding
    // -----------------------------------------------------------------------

    private static class PathNode implements Comparable<PathNode> {
        final int x, y;
        final int gCost; // actual cost so far (distance + new roads)
        final int fCost; // gCost + heuristic

        PathNode(int x, int y, int gCost, int fCost) {
            this.x = x;
            this.y = y;
            this.gCost = gCost;
            this.fCost = fCost;
        }

        @Override
        public int compareTo(PathNode o) {
            return Integer.compare(this.fCost, o.fCost);
        }
    }

    /**
     * A* search from (srcX, srcY) to (dstX, dstY).
     *
     * @return ordered list of [x, y] pairs from src to dst inclusive,
     *         or {@code null} if no path exists within the search bounds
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

                // Cannot pass through buildings other than the destination.
                if ("building".equals(cellType) && !isDestination) continue;

                // Cost: 1 for existing road/destination, 2 for empty cell (new road).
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

    private static String key(int x, int y) {
        return x + "," + y;
    }

    private static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    /**
     * Returns the [x, y] position of a building by name, or {@code null}.
     */
    public int[] getBuildingPosition(String name) {
        return buildingPositions.get(name);
    }

    /**
     * Returns the current road tiles in the world.
     */
    public Collection<Road> getRoads() {
        return Collections.unmodifiableCollection(roads.values());
    }
}
