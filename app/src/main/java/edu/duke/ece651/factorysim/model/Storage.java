package edu.duke.ece651.factorysim.model;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A group-of-3 phase-2 storage building.
 */
public class Storage extends Building {
    private final String storedItem;
    private final int capacity;
    private final double priority;

    private int stockCount;
    private int currentCycle;
    private int outstandingSourceRequests;
    private final Map<Integer, Integer> arrivalsByCycle;
    private final Map<Integer, List<Order>> shipmentsByCycle;
    private final Set<Order> scheduledOrders;

    /**
     * Creates a storage building.
     *
     * @param name       is the unique storage name
     * @param storedItem is the item this storage holds
     * @param capacity   is the maximum stock capacity
     * @param priority   is the refill aggressiveness parameter
     * @param sources    is the ordered source list
     */
    public Storage(String name, String storedItem, int capacity,
            double priority, List<Building> sources) {
        super(name, sources);
        this.storedItem = storedItem;
        this.capacity = capacity;
        this.priority = priority;
        this.stockCount = 0;
        this.currentCycle = 0;
        this.outstandingSourceRequests = 0;
        this.arrivalsByCycle = new HashMap<>();
        this.shipmentsByCycle = new LinkedHashMap<>();
        this.scheduledOrders = new HashSet<>();
    }

    /**
     * Gets the stored item name.
     *
     * @return the stored item name
     */
    public String getStoredItem() {
        return storedItem;
    }

    /**
     * Gets the maximum capacity.
     *
     * @return the storage capacity
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Gets the storage priority.
     *
     * @return the priority parameter
     */
    public double getPriority() {
        return priority;
    }

    /**
     * Gets the currently available stock count.
     *
     * @return items currently available for shipment
     */
    public int getStockCount() {
        return stockCount;
    }

    /**
     * Gets the number of outstanding requests sent to sources.
     *
     * @return outstanding source requests
     */
    public int getOutstandingSourceRequests() {
        return outstandingSourceRequests;
    }

    /**
     * Returns how many requests are still waiting for stock.
     *
     * @return unscheduled waiting request count
     */
    public int getWaitingRequestCount() {
        return orderQueue.size() - scheduledOrders.size();
    }

    @Override
    protected boolean canAcceptAnyRequest() {
        return canAcceptRequest(storedItem);
    }

    @Override
    protected boolean canAcceptRequest(String itemName, Set<String> visiting) {
        if (!storedItem.equals(itemName) || isUnderConstruction()) {
            return false;
        }
        if (stockCount > 0 || !arrivalsByCycle.isEmpty() || outstandingSourceRequests > 0) {
            return true;
        }
        if (isPendingRemoval()) {
            return false;
        }

        String visitKey = name + "|" + itemName;
        if (!visiting.add(visitKey)) {
            return false;
        }

        try {
            for (Building source : sources) {
                if (source.canAcceptRequest(itemName, visiting)) {
                    return true;
                }
            }
            return false;
        } finally {
            visiting.remove(visitKey);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean canProduce(String itemName) {
        return !isUnderConstruction() && storedItem.equals(itemName);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Storage is not recipe-based.
     */
    @Override
    public Recipe getRecipeFor(String itemName) {
        return null;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * With stock on hand, qlen treats storage as a negative queue.
     */
    @Override
    public int getQueueSize() {
        if (stockCount > 0) {
            return -stockCount;
        }
        return getWaitingRequestCount();
    }

    @Override
    public int getTotalQueuedLatency() {
        if (stockCount > 0) {
            return -estimateUnitLatency() * stockCount;
        }
        return super.getTotalQueuedLatency();
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Storage does not use recipe-ready reporting.
     */
    @Override
    public List<String> getReadyOrderReports() {
        return Collections.emptyList();
    }

    @Override
    public boolean canRemoveNow() {
        return orderQueue.isEmpty()
                && stockCount == 0
                && arrivalsByCycle.isEmpty()
                && outstandingSourceRequests == 0;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Requests ship next cycle from stock; otherwise they queue and trigger
     * a source request.
     */
    @Override
    public void processRequest(String itemName, Building requester,
            int[] counter, int cycleNum,
            int verbosity, PrintStream out) {
        if (!canProduce(itemName)) {
            throw new IllegalArgumentException(
                    "Storage '" + name + "' cannot provide '" + itemName + "'");
        }
        if (!canAcceptRequest(itemName)) {
            return;
        }

        if (verbosity >= 1 && requester != null) {
            out.println("[ingredient assignment]: " + itemName
                    + " assigned to " + name
                    + " to deliver to " + requester.getName());
        }

        Order order = new Order(counter[0]++, itemName, requester,
                Collections.emptyMap(), 1);
        orderQueue.add(order);

        if (stockCount > 0) {
            stockCount--;
            scheduleDelivery(order, cycleNum + 1);
            return;
        }

        if (isPendingRemoval()) {
            return;
        }

        requestOneFromSource(counter, cycleNum, verbosity, out);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Delivered items become available one cycle later.
     */
    @Override
    public void receiveItem(String itemName, int count, int cycleNum) {
        if (isAwaitingConstructionItem(itemName)) {
            super.receiveItem(itemName, count);
            return;
        }
        if (!storedItem.equals(itemName)) {
            throw new IllegalArgumentException(
                    "Storage '" + name + "' cannot receive '" + itemName + "'");
        }
        arrivalsByCycle.merge(cycleNum + 1, count, Integer::sum);
        outstandingSourceRequests = Math.max(0, outstandingSourceRequests - count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void receiveItem(String itemName, int count) {
        receiveItem(itemName, count, currentCycle);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Moves matured arrivals into stock and schedules queued shipments.
     */
    @Override
    public void onCycleStart(int cycleNum) {
        if (isUnderConstruction()) {
            this.currentCycle = cycleNum;
            return;
        }
        this.currentCycle = cycleNum;
        Integer newlyAvailable = arrivalsByCycle.remove(cycleNum);
        if (newlyAvailable != null) {
            stockCount += newlyAvailable;
        }
        scheduleQueuedRequests(cycleNum);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Storage may complete multiple shipments in one cycle.
     */
    @Override
    public List<Order> tickCompletedOrders() {
        if (isUnderConstruction()) {
            return Collections.emptyList();
        }
        List<Order> shipments = shipmentsByCycle.remove(currentCycle);
        if (shipments == null || shipments.isEmpty()) {
            return Collections.emptyList();
        }

        for (Order order : shipments) {
            orderQueue.remove(order);
            scheduledOrders.remove(order);
        }
        return new ArrayList<>(shipments);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Storage does not use the single-active-order model.
     */
    @Override
    public void tryStartWork(int cycleNum, int verbosity, PrintStream out) {
        // Storage ships through tickCompletedOrders and does not start work here.
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Storage periodically refills from its sources.
     */
    @Override
    public void performCycleMaintenance(int[] counter, int cycleNum,
            int verbosity, PrintStream out) {
        if (isUnderConstruction()) {
            return;
        }
        if (isPendingRemoval()) {
            return;
        }
        if (sources.isEmpty()) {
            return;
        }

        int remainingSpace = capacity - stockCount
                - outstandingSourceRequests + getWaitingRequestCount();
        if (remainingSpace <= 0) {
            return;
        }

        int frequency = computeRefillFrequency(remainingSpace);
        if (cycleNum % frequency == 0) {
            requestOneFromSource(counter, cycleNum, verbosity, out);
        }
    }

    /**
     * Schedules as many waiting requests as current stock allows.
     *
     * @param deliveryCycle is the cycle on which the scheduled requests should ship
     */
    private void scheduleQueuedRequests(int deliveryCycle) {
        for (Order order : orderQueue) {
            if (stockCount == 0) {
                return;
            }
            if (scheduledOrders.contains(order)) {
                continue;
            }
            stockCount--;
            scheduleDelivery(order, deliveryCycle);
        }
    }

    /**
     * Records one future shipment.
     *
     * @param order         is the request being scheduled
     * @param deliveryCycle is the cycle on which it will ship
     */
    private void scheduleDelivery(Order order, int deliveryCycle) {
        scheduledOrders.add(order);
        shipmentsByCycle.computeIfAbsent(deliveryCycle, ignored -> new ArrayList<>()).add(order);
    }

    /**
     * Requests one stored item from the best qlen source.
     *
     * @param counter   is the shared global order counter
     * @param cycleNum  is the current cycle number
     * @param verbosity is the current verbosity level
     * @param out       is the simulation output stream
     */
    private void requestOneFromSource(int[] counter, int cycleNum,
            int verbosity, PrintStream out) {
        Building source = selectSourceWithScores(storedItem).getSelectedSource();
        if (source == null) {
            return;
        }
        outstandingSourceRequests++;
        source.processRequest(storedItem, this, counter, cycleNum, verbosity, out);
    }

    /**
     * Computes the refill frequency {@code ceil(T^2 / (R * P))}.
     *
     * @param remainingSpace is R from the project specification
     * @return refill frequency in cycles
     */
    private int computeRefillFrequency(int remainingSpace) {
        double numerator = (double) capacity * (double) capacity;
        double denominator = remainingSpace * priority;
        return Math.max(1, (int) Math.ceil(numerator / denominator));
    }

    @Override
    protected int getSimpleLatencyScore(String itemName, PlanningState state) {
        int effectiveStock = getEffectiveStock(state);
        if (effectiveStock > 0) {
            return -estimateUnitLatency() * effectiveStock;
        }
        return super.getSimpleLatencyScore(itemName, state);
    }

    @Override
    protected int getEstimatedQueueSize(PlanningState state) {
        int effectiveStock = getEffectiveStock(state);
        if (effectiveStock > 0) {
            return -effectiveStock;
        }
        return getWaitingRequestCount() + state.getAddedQueueCount(this);
    }

    @Override
    protected EstimateResult estimateProductionLatency(String itemName,
            PlanningState state, java.util.Set<String> visiting) {
        if (!storedItem.equals(itemName) || isUnderConstruction()) {
            return EstimateResult.unreachable(state);
        }

        PlanningState nextState = state.copy();
        if (getEffectiveStock(nextState) > 0) {
            nextState.reserveStock(this);
            return new EstimateResult(0, nextState);
        }

        SourceEstimateDecision decision = selectSourceForEstimate(itemName, nextState, visiting);
        if (decision.getSelectedResult().isUnreachable()) {
            return EstimateResult.unreachable(state);
        }
        nextState = decision.getSelectedResult().getNextState();
        nextState.addQueuedWork(this, 1);
        return new EstimateResult(decision.getSelectedResult().getEstimatedLatency(), nextState);
    }

    private int getEffectiveStock(PlanningState state) {
        return Math.max(0, stockCount - state.getReservedStock(this));
    }

    private int estimateUnitLatency() {
        for (Building source : sources) {
            Recipe recipe = source.getRecipeFor(storedItem);
            if (recipe != null) {
                return recipe.getLatency();
            }
        }
        return 1;
    }
}
