package com.y271727uy.computatio.algorithm.cycle;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Exact and dominance reuse of proven monotone failures; the public contract is
 * {@link com.y271727uy.computatio.api.cycle.FailureMemo}. Port of the bookkeeping in NeoECO's
 * {@code CycleFailureCache} (2026-11-30).
 */
public final class DominanceMemo<S, K, A extends Comparable<? super A>, R> {
    private record Key<S, K, A>(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps) {}

    private record Proof<K, A, R>(Map<K, A> required, Map<K, A> stock, Map<K, A> caps, R answer) {}

    private final A zero;
    private final int proofsPerStructure;
    private final Map<Key<S, K, A>, R> exact = new HashMap<>();
    private final Map<S, ArrayDeque<Proof<K, A, R>>> proofs = new HashMap<>();

    public DominanceMemo(A zero, int proofsPerStructure) {
        this.zero = Objects.requireNonNull(zero, "zero");
        if (proofsPerStructure <= 0) throw new IllegalArgumentException("proofsPerStructure must be positive");
        this.proofsPerStructure = proofsPerStructure;
    }

    public R exact(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps) {
        return exact.get(new Key<>(structure, required, stock, caps));
    }

    public boolean hasExact(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps) {
        return exact.containsKey(new Key<>(structure, required, stock, caps));
    }

    /** Oldest remembered proof dominating the request, or {@code null}; polls before each proof. */
    public R dominating(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps, Cancellation cancellation)
            throws InterruptedException {
        for (Proof<K, A, R> proof : proofs.getOrDefault(structure, new ArrayDeque<>())) {
            cancellation.checkpoint();
            if (dominates(proof, required, stock, caps)) return proof.answer();
        }
        return null;
    }

    public void recordFailure(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps, R answer) {
        exact.put(new Key<>(structure, required, stock, caps), answer);
        ArrayDeque<Proof<K, A, R>> kept = proofs.computeIfAbsent(structure, ignored -> new ArrayDeque<>());
        if (kept.size() >= proofsPerStructure) kept.removeFirst();
        kept.addLast(new Proof<>(required, stock, caps, answer));
    }

    public List<R> proofs(S structure) {
        return proofs.getOrDefault(structure, new ArrayDeque<>()).stream().map(Proof::answer).toList();
    }

    private boolean dominates(Proof<K, A, R> proof, Map<K, A> required, Map<K, A> stock, Map<K, A> caps) {
        for (var entry : proof.required().entrySet()) {
            A asked = required.getOrDefault(entry.getKey(), zero);
            if (asked.compareTo(entry.getValue()) < 0) return false;
        }
        for (var entry : stock.entrySet()) {
            if (entry.getValue().compareTo(proof.stock().getOrDefault(entry.getKey(), zero)) > 0) return false;
        }
        // An uncapped key imports without limit; a request may only tighten what the proof allowed.
        for (var entry : proof.caps().entrySet()) {
            A allowed = caps.get(entry.getKey());
            if (allowed == null || allowed.compareTo(entry.getValue()) > 0) return false;
        }
        return true;
    }
}
