package edu.duke.ece651.factorysim.model;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Abstract base class for all runtime buildings in the factory simulation.
 */
public abstract class Building {
    protected final String name;
    protected final List<Building> sources;
    protected final LinkedList<Order> orderQueue;
    protected final Map<String, Integer> storage;

    protected Order currentWork;
    protected int x;
    protected int y;

    private boolean underConstruction;
    private final Map<String, Integer> constructionCost;
    private final Map<String, Integer> pendingConstructionReceipts;
    private boolean pendingRemoval;
    private RequestPolicy requestPolicy;
    private SourcePolicy sourcePolicy;
    private boolean usesDefaultRequestPolicy;
    private boolean usesDefaultSourcePolicy;

    protected Building(String name, List<Building> sources) {
        this.name = name;
        this.sources = new ArrayList<>(sources);
        this.orderQueue = new LinkedList<>();
        this.storage = new HashMap<>();
        this.currentWork = null;
        this.underConstruction = false;
        this.constructionCost = new HashMap<>();
        this.pendingConstructionReceipts = new HashMap<>();
        this.pendingRemoval = false;
        this.requestPolicy = RequestPolicy.FIFO;
        this.sourcePolicy = SourcePolicy.QLEN;
        this.usesDefaultRequestPolicy = true;
        this.usesDefaultSourcePolicy = true;
        setLocation(0, 0);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setLocation(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public String getName() {
        return name;
    }

    public List<Building> getSources() {
        return Collections.unmodifiableList(sources);
    }

    public void setSources(List<Building> newSources) {
        sources.clear();
        sources.addAll(newSources);
    }

    public int getQueueSize() {
        return orderQueue.size();
    }

    public int getTotalQueuedLatency() {
        int total = 0;
        for (Order order : orderQueue) {
            total += (order == currentWork) ? order.getRemainingLatency() : order.getLatency();
        }
        return total;
    }

    public List<Order> getOrderQueue() {
        return Collections.unmodifiableList(orderQueue);
    }

    public void addSource(Building source) {
        sources.add(source);
    }

    public RequestPolicy getRequestPolicy() {
        return requestPolicy;
    }

    public SourcePolicy getSourcePolicy() {
        return sourcePolicy;
    }

    public boolean usesDefaultRequestPolicy() {
        return usesDefaultRequestPolicy;
    }

    public boolean usesDefaultSourcePolicy() {
        return usesDefaultSourcePolicy;
    }

    public void setExplicitRequestPolicy(RequestPolicy policy) {
        requestPolicy = policy;
        usesDefaultRequestPolicy = false;
    }

    public void setExplicitSourcePolicy(SourcePolicy policy) {
        sourcePolicy = policy;
        usesDefaultSourcePolicy = false;
    }

    public void setRequestPolicyToDefault(RequestPolicy defaultPolicy) {
        requestPolicy = defaultPolicy;
        usesDefaultRequestPolicy = true;
    }

    public void setSourcePolicyToDefault(SourcePolicy defaultPolicy) {
        sourcePolicy = defaultPolicy;
        usesDefaultSourcePolicy = true;
    }

    public void applyDefaultRequestPolicy(RequestPolicy defaultPolicy) {
        if (usesDefaultRequestPolicy) {
            requestPolicy = defaultPolicy;
        }
    }

    public void applyDefaultSourcePolicy(SourcePolicy defaultPolicy) {
        if (usesDefaultSourcePolicy) {
            sourcePolicy = defaultPolicy;
        }
    }

    public boolean isUnderConstruction() {
        return underConstruction;
    }

    public void markUnderConstruction(Map<String, Integer> cost) {
        constructionCost.clear();
        constructionCost.putAll(cost);
        underConstruction = !constructionCost.isEmpty();
    }

    public Map<String, Integer> getConstructionCost() {
        return Collections.unmodifiableMap(constructionCost);
    }

    public void addPendingConstructionReceipts(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            pendingConstructionReceipts.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
    }

    public void removePendingConstructionReceipts(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            String item = entry.getKey();
            int remaining = pendingConstructionReceipts.getOrDefault(item, 0) - entry.getValue();
            if (remaining <= 0) {
                pendingConstructionReceipts.remove(item);
            } else {
                pendingConstructionReceipts.put(item, remaining);
            }
        }
    }

    public boolean isAwaitingConstructionItem(String itemName) {
        return underConstruction || pendingConstructionReceipts.getOrDefault(itemName, 0) > 0;
    }

    public boolean hasConstructionMaterials() {
        return hasItems(constructionCost);
    }

    public boolean hasItems(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            if (storage.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public void consumeItems(Map<String, Integer> requiredItems) {
        for (Map.Entry<String, Integer> entry : requiredItems.entrySet()) {
            String item = entry.getKey();
            int remaining = storage.getOrDefault(item, 0) - entry.getValue();
            if (remaining <= 0) {
                storage.remove(item);
            } else {
                storage.put(item, remaining);
            }
        }
    }

    public void completeConstruction() {
        if (!underConstruction || !hasConstructionMaterials()) {
            return;
        }
        consumeItems(constructionCost);
        constructionCost.clear();
        underConstruction = false;
    }

    public void markPendingRemoval() {
        pendingRemoval = true;
    }

    public boolean isPendingRemoval() {
        return pendingRemoval;
    }

    public boolean canRemoveNow() {
        return orderQueue.isEmpty();
    }

    public boolean isViable() {
        return !isUnderConstruction() && canAcceptAnyRequest();
    }

    public boolean canAcceptRequest(String itemName) {
        return canAcceptRequest(itemName, new HashSet<>());
    }

    protected boolean canAcceptRequest(String itemName, Set<String> visiting) {
        if (isUnderConstruction() || isPendingRemoval()) {
            return false;
        }

        Recipe recipe = getRecipeFor(itemName);
        if (recipe == null) {
            return false;
        }
        if (recipe.getIngredients().isEmpty()) {
            return true;
        }

        String visitKey = name + "|" + itemName;
        if (!visiting.add(visitKey)) {
            return false;
        }

        try {
            for (String ingredientName : recipe.getIngredients().keySet()) {
                boolean foundSource = false;
                for (Building source : sources) {
                    if (source.canAcceptRequest(ingredientName, visiting)) {
                        foundSource = true;
                        break;
                    }
                }
                if (!foundSource) {
                    return false;
                }
            }
            return true;
        } finally {
            visiting.remove(visitKey);
        }
    }

    protected boolean canAcceptAnyRequest() {
        return false;
    }

    public abstract boolean canProduce(String itemName);

    public abstract Recipe getRecipeFor(String itemName);

    public abstract void processRequest(String itemName, Building requester,
            int[] counter, int cycleNum, int verbosity, PrintStream out);

    public void receiveItem(String itemName, int count) {
        storage.merge(itemName, count, Integer::sum);
    }

    public void receiveItem(String itemName, int count, int cycleNum) {
        receiveItem(itemName, count);
    }

    public void onCycleStart(int cycleNum) {
        // Default buildings do not need cycle-start logic.
    }

    public Order tickWork() {
        if (underConstruction || currentWork == null) {
            return null;
        }
        boolean done = currentWork.tick();
        if (!done) {
            return null;
        }
        Order completed = currentWork;
        orderQueue.remove(currentWork);
        currentWork = null;
        return completed;
    }

    public List<Order> tickCompletedOrders() {
        Order completed = tickWork();
        if (completed == null) {
            return Collections.emptyList();
        }
        return List.of(completed);
    }

    public void tryStartWork(int cycleNum, int verbosity, PrintStream out) {
        if (underConstruction || currentWork != null || orderQueue.isEmpty()) {
            return;
        }

        if (verbosity >= 2) {
            out.println("[recipe selection]: " + name + " has "
                    + requestPolicy.getDisplayName() + " on cycle " + cycleNum);
            int idx = 0;
            for (Order order : orderQueue) {
                if (order.isReady(storage)) {
                    out.println(idx + ": is ready");
                } else {
                    out.println(idx + ": is not ready, waiting on {"
                            + formatMissingIngredients(order) + "}");
                }
                idx++;
            }
        }

        int selectedIndex = selectOrderIndexToStart();
        if (selectedIndex < 0) {
            return;
        }

        if (verbosity >= 2) {
            out.println("Selecting " + selectedIndex);
        }

        currentWork = orderQueue.get(selectedIndex);
        currentWork.startWorking();
        for (Map.Entry<String, Integer> entry : currentWork.getIngredients().entrySet()) {
            String ingredient = entry.getKey();
            int needed = entry.getValue();
            int remaining = storage.get(ingredient) - needed;
            if (remaining == 0) {
                storage.remove(ingredient);
            } else {
                storage.put(ingredient, remaining);
            }
        }
    }

    private int selectOrderIndexToStart() {
        if (requestPolicy == RequestPolicy.FIFO) {
            Order front = orderQueue.peekFirst();
            return (front != null && front.isReady(storage)) ? 0 : -1;
        }
        if (requestPolicy == RequestPolicy.READY) {
            for (int i = 0; i < orderQueue.size(); i++) {
                if (orderQueue.get(i).isReady(storage)) {
                    return i;
                }
            }
            return -1;
        }
        if (requestPolicy == RequestPolicy.SJF) {
            int bestIndex = -1;
            int bestLatency = Integer.MAX_VALUE;
            for (int i = 0; i < orderQueue.size(); i++) {
                Order order = orderQueue.get(i);
                if (!order.isReady(storage)) {
                    continue;
                }
                if (order.getLatency() < bestLatency) {
                    bestLatency = order.getLatency();
                    bestIndex = i;
                }
            }
            return bestIndex;
        }
        return -1;
    }

    private String formatMissingIngredients(Order order) {
        Map<String, Integer> missing = order.getMissingIngredients(storage);
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Integer> entry : missing.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            first = false;
            int count = entry.getValue();
            if (count == 1) {
                sb.append(entry.getKey());
            } else {
                sb.append(count).append("x ").append(entry.getKey());
            }
        }
        return sb.toString();
    }

    public List<String> getReadyOrderReports() {
        List<String> reports = new ArrayList<>();
        int idx = 0;
        for (Order order : orderQueue) {
            if (order != currentWork && order.isReady(storage)) {
                reports.add("   " + idx + ": " + order.getItemName() + " is ready");
            }
            idx++;
        }
        return reports;
    }

    public void performCycleMaintenance(int[] counter, int cycleNum,
            int verbosity, PrintStream out) {
        // Default buildings do not need per-cycle maintenance.
    }

    protected Building selectSource(String ingredient) {
        return selectSourceWithScores(ingredient).getSelectedSource();
    }

    protected SourceSelectionDecision selectSourceWithScores(String ingredient) {
        List<SourceScore> scores = new ArrayList<>();
        Building best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Building source : sources) {
            if (!source.canAcceptRequest(ingredient)) {
                continue;
            }
            int score = computeSourceScore(ingredient, source);
            scores.add(new SourceScore(source, score));
            if (score < bestScore) {
                best = source;
                bestScore = score;
            }
        }
        return new SourceSelectionDecision(best, scores);
    }

    protected int computeSourceScore(String ingredient, Building source) {
        if (sourcePolicy == SourcePolicy.QLEN) {
            return source.getQueueSize();
        }
        if (sourcePolicy == SourcePolicy.SIMPLE_LAT) {
            return source.getSimpleLatencyScore(ingredient, new PlanningState());
        }
        if (sourcePolicy == SourcePolicy.RECURSIVE_LAT) {
            return source.estimateProductionLatency(ingredient).getEstimatedLatency();
        }
        return EstimateResult.UNREACHABLE;
    }

    protected EstimateResult estimateProductionLatency(String itemName) {
        return estimateProductionLatency(itemName, new PlanningState(), new HashSet<>());
    }

    protected EstimateResult estimateProductionLatency(String itemName,
            PlanningState state, Set<String> visiting) {
        Recipe recipe = getRecipeFor(itemName);
        if (recipe == null) {
            return EstimateResult.unreachable(state);
        }

        String visitKey = name + "|" + itemName;
        if (!visiting.add(visitKey)) {
            return EstimateResult.unreachable(state);
        }

        int queueLatency = getSimpleLatencyScore(itemName, state);
        PlanningState nextState = state.copy();
        int maxDependencyLatency = 0;

        for (Map.Entry<String, Integer> entry : recipe.getIngredients().entrySet()) {
            String ingredient = entry.getKey();
            int quantity = entry.getValue();
            for (int i = 0; i < quantity; i++) {
                SourceEstimateDecision decision = selectSourceForEstimate(
                        ingredient, nextState, visiting);
                if (decision.getSelectedResult().isUnreachable()) {
                    visiting.remove(visitKey);
                    return EstimateResult.unreachable(state);
                }
                maxDependencyLatency = Math.max(maxDependencyLatency,
                        decision.getSelectedResult().getEstimatedLatency());
                nextState = decision.getSelectedResult().getNextState();
            }
        }

        nextState.addQueuedWork(this, recipe.getLatency());
        visiting.remove(visitKey);
        return new EstimateResult(
                safeAdd(Math.max(queueLatency, maxDependencyLatency), recipe.getLatency()),
                nextState);
    }

    protected int getSimpleLatencyScore(String itemName, PlanningState state) {
        return safeAdd(getTotalQueuedLatency(), state.getAddedQueueLatency(this));
    }

    protected int getEstimatedQueueSize(PlanningState state) {
        return getQueueSize() + state.getAddedQueueCount(this);
    }

    protected SourceEstimateDecision selectSourceForEstimate(String ingredient,
            PlanningState state, Set<String> visiting) {
        Building best = null;
        int bestScore = Integer.MAX_VALUE;
        EstimateResult bestResult = EstimateResult.unreachable(state);

        for (Building source : sources) {
            if (!source.canAcceptRequest(ingredient, visiting)) {
                continue;
            }

            int score;
            EstimateResult result = null;
            if (sourcePolicy == SourcePolicy.RECURSIVE_LAT) {
                result = source.estimateProductionLatency(
                        ingredient, state.copy(), new HashSet<>(visiting));
                score = result.getEstimatedLatency();
            } else if (sourcePolicy == SourcePolicy.SIMPLE_LAT) {
                score = source.getSimpleLatencyScore(ingredient, state);
            } else {
                score = source.getEstimatedQueueSize(state);
            }

            if (score < bestScore) {
                best = source;
                bestScore = score;
                bestResult = result;
            }
        }

        if (best == null) {
            return new SourceEstimateDecision(null, EstimateResult.unreachable(state));
        }
        if (sourcePolicy != SourcePolicy.RECURSIVE_LAT) {
            bestResult = best.estimateProductionLatency(
                    ingredient, state.copy(), new HashSet<>(visiting));
        }
        return new SourceEstimateDecision(best, bestResult);
    }

    protected int safeAdd(int left, int right) {
        if (left >= EstimateResult.UNREACHABLE || right >= EstimateResult.UNREACHABLE) {
            return EstimateResult.UNREACHABLE;
        }
        long total = (long) left + right;
        if (total >= EstimateResult.UNREACHABLE) {
            return EstimateResult.UNREACHABLE;
        }
        return (int) total;
    }

    protected static final class SourceScore {
        private final Building source;
        private final int score;

        SourceScore(Building source, int score) {
            this.source = source;
            this.score = score;
        }

        public Building getSource() {
            return source;
        }

        public int getScore() {
            return score;
        }
    }

    protected static final class SourceSelectionDecision {
        private final Building selectedSource;
        private final List<SourceScore> scores;

        SourceSelectionDecision(Building selectedSource, List<SourceScore> scores) {
            this.selectedSource = selectedSource;
            this.scores = scores;
        }

        public Building getSelectedSource() {
            return selectedSource;
        }

        public List<SourceScore> getScores() {
            return scores;
        }
    }

    protected static final class SourceEstimateDecision {
        private final Building selectedSource;
        private final EstimateResult selectedResult;

        SourceEstimateDecision(Building selectedSource, EstimateResult selectedResult) {
            this.selectedSource = selectedSource;
            this.selectedResult = selectedResult;
        }

        public Building getSelectedSource() {
            return selectedSource;
        }

        public EstimateResult getSelectedResult() {
            return selectedResult;
        }
    }

    protected static final class EstimateResult {
        static final int UNREACHABLE = Integer.MAX_VALUE / 4;

        private final int estimatedLatency;
        private final PlanningState nextState;

        EstimateResult(int estimatedLatency, PlanningState nextState) {
            this.estimatedLatency = estimatedLatency;
            this.nextState = nextState;
        }

        static EstimateResult unreachable(PlanningState state) {
            return new EstimateResult(UNREACHABLE, state.copy());
        }

        public int getEstimatedLatency() {
            return estimatedLatency;
        }

        public PlanningState getNextState() {
            return nextState;
        }

        public boolean isUnreachable() {
            return estimatedLatency >= UNREACHABLE;
        }
    }

    protected static final class PlanningState {
        private final Map<Building, Integer> addedQueueCounts;
        private final Map<Building, Integer> addedQueueLatencies;
        private final Map<Storage, Integer> reservedStock;

        PlanningState() {
            this.addedQueueCounts = new HashMap<>();
            this.addedQueueLatencies = new HashMap<>();
            this.reservedStock = new HashMap<>();
        }

        PlanningState(PlanningState other) {
            this.addedQueueCounts = new HashMap<>(other.addedQueueCounts);
            this.addedQueueLatencies = new HashMap<>(other.addedQueueLatencies);
            this.reservedStock = new HashMap<>(other.reservedStock);
        }

        PlanningState copy() {
            return new PlanningState(this);
        }

        void addQueuedWork(Building building, int latency) {
            addedQueueCounts.merge(building, 1, Integer::sum);
            addedQueueLatencies.merge(building, latency, Integer::sum);
        }

        int getAddedQueueCount(Building building) {
            return addedQueueCounts.getOrDefault(building, 0);
        }

        int getAddedQueueLatency(Building building) {
            return addedQueueLatencies.getOrDefault(building, 0);
        }

        void reserveStock(Storage storage) {
            reservedStock.merge(storage, 1, Integer::sum);
        }

        int getReservedStock(Storage storage) {
            return reservedStock.getOrDefault(storage, 0);
        }
    }
}
