package com.y271727uy.computatio.algorithm.cycle;

import com.y271727uy.computatio.algorithm.amount.PlannerAmount;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collects one cyclic component in the caller's key and recipe types and builds the {@link CycleNet} by the rules
 * NeoECO's {@code BoundedCycleSolver} applies to a {@code CycleSolveRequest}; the public contract is
 * {@link com.y271727uy.computatio.api.cycle.CycleProblem}. Arguments are not validated here.
 */
public final class CycleNetAssembler<K, R> {
    private final List<K> members = new ArrayList<>();
    private final Set<K> boundary = new LinkedHashSet<>();
    private final Set<K> unbounded = new LinkedHashSet<>();
    private final Map<K, PlannerAmount> importCaps = new LinkedHashMap<>();
    private final Map<K, PlannerAmount> stock = new LinkedHashMap<>();
    private final Map<K, PlannerAmount> required = new LinkedHashMap<>();
    private final List<View<K, R>> views = new ArrayList<>();
    private boolean growthSelfLoop = true;

    public void member(K key) { members.add(key); }

    public void boundary(K key) { boundary.add(key); }

    public void unbounded(K key) { unbounded.add(key); }

    public void importCap(K key, PlannerAmount cap) { importCaps.put(key, cap); }

    public void stock(K key, PlannerAmount amount) { stock.put(key, amount); }

    public void required(K key, PlannerAmount amount) { required.put(key, amount); }

    public void growthSelfLoop(boolean value) { growthSelfLoop = value; }

    /** A new view; it takes part in the component only once {@link #add(View)} is called. */
    public View<K, R> view(R recipe, int id) { return new View<>(recipe, id); }

    public void add(View<K, R> view) { views.add(view); }

    public KeyedCycleNet<K, R> build() {
        // The solver models the lowest-id view; the growth calculator reads the first declared view.
        List<View<K, R>> sorted = new ArrayList<>(views);
        sorted.sort(Comparator.comparingInt(spec -> spec.id));
        Map<R, View<K, R>> modelled = new LinkedHashMap<>();
        for (View<K, R> spec : sorted) modelled.putIfAbsent(spec.recipe, spec);
        Map<R, View<K, R>> growthView = new LinkedHashMap<>();
        for (View<K, R> spec : views) growthView.putIfAbsent(spec.recipe, spec);
        List<View<K, R>> transitions = new ArrayList<>(modelled.values());

        LinkedHashMap<K, Integer> index = new LinkedHashMap<>();
        for (K member : members) index.putIfAbsent(member, index.size());
        for (View<K, R> spec : transitions) {
            for (Input<K> input : spec.inputs) index.putIfAbsent(input.key, index.size());
            for (Output<K> output : spec.outputs) index.putIfAbsent(output.key, index.size());
        }
        for (K key : required.keySet()) index.putIfAbsent(key, index.size());
        List<K> keys = new ArrayList<>(index.keySet());
        int n = keys.size();
        Set<K> memberSet = new LinkedHashSet<>(members);

        CycleNet.Builder net = CycleNet.builder(n).declaredTransitions(views.size()).growthSelfLoop(growthSelfLoop);
        for (int k = 0; k < n; k++) {
            K key = keys.get(k);
            net.keyName(k, String.valueOf(key));
            if (memberSet.contains(key)) net.member(k);
            if (boundary.contains(key)) net.boundary(k);
            if (unbounded.contains(key)) net.unbounded(k);
            if (importCaps.containsKey(key)) net.importCap(k, importCaps.get(key));
            net.stock(k, stock.getOrDefault(key, PlannerAmount.ZERO));
            net.required(k, required.getOrDefault(key, PlannerAmount.ZERO));
        }
        List<R> recipeOrder = new ArrayList<>();
        // Vectors stay sparse; the solver allocates dense rows only after its memory estimate admits them.
        for (View<K, R> spec : transitions) {
            View<K, R> growth = growthView.get(spec.recipe);
            int t = net.addTransition(String.valueOf(spec.id), spec.consumed(index), spec.produced(index),
                spec.circuitSafe, growth.growthSafe);
            if (growth != spec) net.growthProfile(t, growth.consumed(index), growth.produced(index));
            Map<Integer, PlannerAmount> remainder = growth.remainder(index);
            if (!remainder.isEmpty()) net.growthRemainder(t, remainder);
            if (spec.rejection != null) net.rejectTransition(t, spec.rejection);
            recipeOrder.add(spec.recipe);
        }
        return new KeyedCycleNet<>(net.build(), keys, recipeOrder);
    }

    /** One recipe view under construction. */
    public static final class View<K, R> {
        private final R recipe;
        private final int id;
        private final List<Input<K>> inputs = new ArrayList<>();
        private final List<Output<K>> outputs = new ArrayList<>();
        private boolean circuitSafe = true;
        private boolean growthSafe = true;
        private String rejection;

        private View(R recipe, int id) {
            this.recipe = recipe;
            this.id = id;
        }

        /** A consumed input per firing; {@code remainderKey} may be {@code null}. */
        public void input(K key, PlannerAmount amount, K remainderKey, PlannerAmount remainderAmount) {
            inputs.add(new Input<>(key, amount, remainderKey, remainderAmount));
        }

        public void output(K key, long amount) { outputs.add(new Output<>(key, amount)); }

        public void circuitSafe(boolean value) { circuitSafe = value; }

        public void growthSafe(boolean value) { growthSafe = value; }

        public void reject(String reason) { rejection = reason; }

        /** Per-firing consumption by key index; repeats of a key are summed. */
        private Map<Integer, PlannerAmount> consumed(Map<K, Integer> index) {
            Map<Integer, PlannerAmount> result = new LinkedHashMap<>();
            for (Input<K> input : inputs) {
                Integer slot = index.get(input.key);
                if (slot != null) result.merge(slot, input.amount, PlannerAmount::add);
            }
            return result;
        }

        private Map<Integer, PlannerAmount> produced(Map<K, Integer> index) {
            Map<Integer, PlannerAmount> result = new LinkedHashMap<>();
            for (Output<K> output : outputs) {
                Integer slot = index.get(output.key);
                if (slot != null) result.merge(slot, PlannerAmount.of(output.amount), PlannerAmount::add);
            }
            return result;
        }

        private Map<Integer, PlannerAmount> remainder(Map<K, Integer> index) {
            Map<Integer, PlannerAmount> result = new LinkedHashMap<>();
            for (Input<K> input : inputs) {
                if (input.remainderKey == null) continue;
                Integer slot = index.get(input.remainderKey);
                if (slot != null) result.merge(slot, input.remainderAmount, PlannerAmount::add);
            }
            return result;
        }
    }

    private record Input<K>(K key, PlannerAmount amount, K remainderKey, PlannerAmount remainderAmount) {}

    private record Output<K>(K key, long amount) {}
}
