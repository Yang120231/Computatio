package com.y271727uy.computatio.api.cycle;

import com.y271727uy.computatio.algorithm.cycle.DominanceMemo;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Remembers proven failures of a monotone feasibility question so that repeated or harder requests skip the solver.
 *
 * <p>A request has a structure (everything except amounts, compared with {@code equals}) and three amount maps:
 * what it requires, the stock it owns and the caps on what it may import per key. The caller must only record a
 * failure that is monotone in these amounts, such as "the material cannot be produced from this stock". Then a
 * request with the same structure fails too when it requires at least as much of every key the proof required,
 * owns at most the proof's stock of every key, and caps every key the proof capped at most as high. A key missing
 * from {@code required} or {@code stock} counts as {@code zero}; a key missing from {@code caps} is uncapped.</p>
 *
 * <ul>
 *   <li>{@link #exact}: the answer recorded for an equal request (same structure and equal maps).</li>
 *   <li>{@link #dominating}: the oldest remembered proof that dominates the request. Each structure keeps its most
 *   recent {@code proofsPerStructure} proofs, because the check is linear in their number.</li>
 * </ul>
 *
 * <p>Not thread-safe. Exact answers are not evicted, so a memo is meant to live for one planning invocation.</p>
 *
 * @param <S> structure; {@code equals} and {@code hashCode} must cover everything but the amounts
 * @param <K> resource key
 * @param <A> amount, ordered by {@link Comparable}
 * @param <R> the remembered answer
 */
public final class FailureMemo<S, K, A extends Comparable<? super A>, R> {
    /** Proofs kept per structure unless the caller chooses another bound. */
    public static final int DEFAULT_PROOFS_PER_STRUCTURE = 64;

    /** One question; equal requests share their exact answer. */
    public record Request<S, K, A>(S structure, Map<K, A> required, Map<K, A> stock, Map<K, A> caps) {
        public Request {
            Objects.requireNonNull(structure, "structure");
            Objects.requireNonNull(required, "required");
            Objects.requireNonNull(stock, "stock");
            Objects.requireNonNull(caps, "caps");
        }
    }

    private final DominanceMemo<S, K, A, R> memo;

    public FailureMemo(A zero) {
        this(zero, DEFAULT_PROOFS_PER_STRUCTURE);
    }

    public FailureMemo(A zero, int proofsPerStructure) {
        memo = new DominanceMemo<>(zero, proofsPerStructure);
    }

    /** The answer recorded for an equal request, or {@code null}. */
    public R exact(Request<S, K, A> request) {
        Objects.requireNonNull(request, "request");
        return memo.exact(request.structure(), request.required(), request.stock(), request.caps());
    }

    public boolean hasExact(Request<S, K, A> request) {
        Objects.requireNonNull(request, "request");
        return memo.hasExact(request.structure(), request.required(), request.stock(), request.caps());
    }

    /**
     * The answer of the oldest remembered proof that dominates {@code request}, or {@code null}. {@code check} is
     * polled before each proof is examined.
     */
    public R dominating(Request<S, K, A> request, CycleCheck check) throws InterruptedException {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(check, "check");
        return memo.dominating(request.structure(), request.required(), request.stock(), request.caps(),
            Bridge.cancellation(check));
    }

    /** Records a monotone failure: its exact answer and a proof for later dominance checks. */
    public void recordFailure(Request<S, K, A> request, R answer) {
        Objects.requireNonNull(request, "request");
        memo.recordFailure(request.structure(), request.required(), request.stock(), request.caps(), answer);
    }

    /** Remembered proofs of one structure, oldest first. */
    public List<R> proofs(S structure) {
        return memo.proofs(structure);
    }
}
