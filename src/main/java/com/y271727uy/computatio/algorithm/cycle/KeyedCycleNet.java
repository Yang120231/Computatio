package com.y271727uy.computatio.algorithm.cycle;

import com.y271727uy.computatio.algorithm.amount.PlannerAmount;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A built {@link CycleNet} together with the caller's keys and recipes in index order. Immutable and thread-safe
 * when {@code K} and {@code R} are.
 */
public final class KeyedCycleNet<K, R> {
    private final CycleNet net;
    private final List<K> keys;
    private final List<R> recipes;
    private final Map<K, Integer> keyIndex;
    private final Map<R, Integer> recipeIndex;

    KeyedCycleNet(CycleNet net, List<K> keys, List<R> recipes) {
        this.net = net;
        this.keys = List.copyOf(keys);
        this.recipes = List.copyOf(recipes);
        Map<K, Integer> byKey = new LinkedHashMap<>();
        for (int i = 0; i < keys.size(); i++) byKey.put(keys.get(i), i);
        Map<R, Integer> byRecipe = new LinkedHashMap<>();
        for (int i = 0; i < recipes.size(); i++) byRecipe.put(recipes.get(i), i);
        this.keyIndex = Collections.unmodifiableMap(byKey);
        this.recipeIndex = Collections.unmodifiableMap(byRecipe);
    }

    public List<K> keys() { return keys; }

    public List<R> recipes() { return recipes; }

    public int keyIndex(K key) { return keyIndex.getOrDefault(key, -1); }

    public int recipeIndex(R recipe) { return recipeIndex.getOrDefault(recipe, -1); }

    public CycleSolution solve(BoundedCycleSolver solver, CycleSolveLimits limits, Cancellation cancellation)
            throws InterruptedException {
        return solver.solve(net, limits, cancellation);
    }

    /**
     * Firing counts keyed by transition index. A recipe outside this net gets its own negative index, so it can never
     * match a transition and verification fails as for any foreign firing.
     */
    public Map<Integer, PlannerAmount> byIndex(Map<R, PlannerAmount> counts) {
        Map<Integer, PlannerAmount> byIndex = new LinkedHashMap<>();
        int foreign = -1;
        for (var entry : counts.entrySet()) {
            int index = recipeIndex(entry.getKey());
            byIndex.put(index >= 0 ? index : foreign--, entry.getValue());
        }
        return byIndex;
    }

    /** Verifies counts from {@link #byIndex} without optimizing them again. */
    public CycleSolution verifyFirings(BoundedCycleSolver solver, Map<Integer, PlannerAmount> byIndex,
            CycleSolveLimits limits, Cancellation cancellation) throws InterruptedException {
        return solver.verifyFirings(net, byIndex, limits, cancellation);
    }
}
