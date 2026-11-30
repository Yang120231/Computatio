package com.y271727uy.computatio.api.cycle;

import com.y271727uy.computatio.algorithm.amount.PlannerAmount;
import com.y271727uy.computatio.algorithm.cycle.BoundedCycleSolver;
import com.y271727uy.computatio.algorithm.cycle.CycleNetAssembler;
import com.y271727uy.computatio.algorithm.cycle.CycleSolution;
import com.y271727uy.computatio.algorithm.cycle.KeyedCycleNet;
import com.y271727uy.computatio.algorithm.cycle.PlanningBudget;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

/**
 * One cyclic recipe component in the caller's own key and recipe types, turned into a cycle net by exactly the
 * rules NeoECO's {@code BoundedCycleSolver} applies to a {@code CycleSolveRequest}, with the answer mapped back.
 *
 * <ul>
 *   <li>Recipe views are ordered by id (stable) and deduplicated by recipe identity; the solver models the lowest-id
 *   view, while the single-recipe growth profile reads the first declared view, as NeoECO's growth calculator does.
 *   Every added view counts towards the declared-view budget.</li>
 *   <li>Keys are indexed as NeoECO indexes them: members, then each modelled view's inputs and gross outputs, then the
 *   required keys in the order they were added. Views of one recipe must touch the same keys.</li>
 *   <li>A boundary key is importable unless it is a member; an unbounded key is always importable; an import cap turns
 *   an importable key into finite stock. Stock and targets are passed raw, as NeoECO passes them.</li>
 * </ul>
 *
 * <p>{@code K} and {@code R} need stable {@code equals}/{@code hashCode}. Instances are immutable and thread-safe.
 * The rules live in {@link CycleNetAssembler}; this class validates arguments and maps types.
 */
public final class CycleProblem<K, R> {
    private final KeyedCycleNet<K, R> net;

    private CycleProblem(KeyedCycleNet<K, R> net) {
        this.net = net;
    }

    public static <K, R> Builder<K, R> builder() {
        return new Builder<>();
    }

    public List<K> keys() { return net.keys(); }
    public List<R> recipes() { return net.recipes(); }
    public int keyIndex(K key) { return net.keyIndex(key); }
    public int recipeIndex(R recipe) { return net.recipeIndex(recipe); }

    /**
     * NeoECO's {@code BoundedCycleSolver.solve}. Pass a {@link CycleBudget} to share one allowance with the caller's
     * own planning; any other check gets the default budget. Throws {@link CycleBudgetExhaustedException} when the
     * budget runs out, as NeoECO's solver lets its budget exhaustion through.
     */
    public CyclePlan<K, R> solve(CycleLimits limits, CycleCheck check) throws InterruptedException {
        try {
            return toPlan(net.solve(new BoundedCycleSolver(CycleLimits.memory(limits)), CycleLimits.internal(limits),
                Bridge.cancellation(check)));
        } catch (PlanningBudget.Exhausted exhausted) {
            throw Bridge.exhausted(exhausted);
        }
    }

    /**
     * NeoECO's {@code verifyFirings}: verifies a fixed firing candidate with prefix/repeat algebra, without optimizing
     * it again. Returns {@code null} when the component does not admit circuit algebra, a count is negative, or the
     * answer's firing counts do not equal {@code counts} exactly, so an explicit zero or a foreign recipe gives
     * {@code null}.
     */
    public CyclePlan<K, R> verifyFirings(Map<R, BigInteger> counts, CycleLimits limits, CycleCheck check)
            throws InterruptedException {
        Map<Integer, PlannerAmount> byIndex = net.byIndex(Bridge.amounts(counts));
        try {
            CycleSolution solution = net.verifyFirings(new BoundedCycleSolver(CycleLimits.memory(limits)), byIndex,
                CycleLimits.internal(limits), Bridge.cancellation(check));
            return solution == null ? null : toPlan(solution);
        } catch (PlanningBudget.Exhausted exhausted) {
            throw Bridge.exhausted(exhausted);
        }
    }

    /**
     * {@link #solve} on {@code workerExecutor} with the default budget. Cancelling the future stops the solve at its
     * next checkpoint and completes it as {@link CycleStatus#CANCELLED}.
     */
    public CompletableFuture<CyclePlan<K, R>> solveAsync(CycleLimits limits, Executor workerExecutor) {
        Objects.requireNonNull(workerExecutor, "workerExecutor");
        CompletableFuture<CyclePlan<K, R>> future = new CompletableFuture<>();
        workerExecutor.execute(() -> {
            if (future.isDone()) return;
            CycleCheck onCancel = () -> {
                if (future.isCancelled()) throw new InterruptedException("Cycle solve was cancelled");
            };
            try {
                future.complete(solve(limits, CycleBudget.withDefaults(onCancel)));
            } catch (InterruptedException cancelled) {
                future.complete(toPlan(CycleSolution.cancelled()));
            } catch (Throwable failure) {
                future.completeExceptionally(failure instanceof CompletionException ? failure
                    : new CompletionException(failure));
            }
        });
        return future;
    }

    private CyclePlan<K, R> toPlan(CycleSolution solution) {
        return Bridge.plan(solution, net.keys(), net.recipes());
    }

    public static final class Builder<K, R> {
        private final CycleNetAssembler<K, R> assembler = new CycleNetAssembler<>();

        private Builder() {}

        /** A key of the cyclic component itself, in declaration order. */
        public Builder<K, R> member(K key) { assembler.member(Objects.requireNonNull(key, "key")); return this; }

        /** A key named by the external resource boundary; importable unless it is a member. */
        public Builder<K, R> boundary(K key) { assembler.boundary(Objects.requireNonNull(key, "key")); return this; }

        /** A key with unlimited stock; always importable (NeoECO's {@code unboundedStock}). */
        public Builder<K, R> unbounded(K key) { assembler.unbounded(Objects.requireNonNull(key, "key")); return this; }

        /** Caps the total import of an importable key over the whole witness. */
        public Builder<K, R> importCap(K key, BigInteger cap) {
            if (cap.signum() < 0) throw new IllegalArgumentException("Negative boundary import cap");
            assembler.importCap(Objects.requireNonNull(key, "key"), Bridge.amount(cap));
            return this;
        }

        public Builder<K, R> importCap(K key, long cap) { return importCap(key, BigInteger.valueOf(cap)); }

        /** Relevant stock, raw (NeoECO's {@code plannerRelevantStock}). */
        public Builder<K, R> stock(K key, BigInteger amount) {
            assembler.stock(Objects.requireNonNull(key, "key"), Bridge.amount(amount));
            return this;
        }

        public Builder<K, R> stock(K key, long amount) { return stock(key, BigInteger.valueOf(amount)); }

        /** Absolute on-hand target, raw (NeoECO's {@code plannerRequiredOutputs}); required keys are indexed in this order. */
        public Builder<K, R> required(K key, BigInteger amount) {
            assembler.required(Objects.requireNonNull(key, "key"), Bridge.amount(amount));
            return this;
        }

        public Builder<K, R> required(K key, long amount) { return required(key, BigInteger.valueOf(amount)); }

        /** Whether every internal edge of the component is a self-loop of its single recipe on its single member. */
        public Builder<K, R> growthSelfLoop(boolean value) { assembler.growthSelfLoop(value); return this; }

        /** Starts one recipe view; finish it with {@link RecipeSpec#add()}. */
        public RecipeSpec<K, R> recipe(R recipe, int id) {
            return new RecipeSpec<>(this, assembler.view(Objects.requireNonNull(recipe, "recipe"), id));
        }

        public CycleProblem<K, R> build() {
            return new CycleProblem<>(assembler.build());
        }
    }

    /** One recipe view under construction. */
    public static final class RecipeSpec<K, R> {
        private final Builder<K, R> owner;
        private final CycleNetAssembler.View<K, R> view;

        private RecipeSpec(Builder<K, R> owner, CycleNetAssembler.View<K, R> view) {
            this.owner = owner;
            this.view = view;
        }

        /** A consumed input per firing (repeats of a key are summed). */
        public RecipeSpec<K, R> input(K key, BigInteger amount) { return input(key, amount, null, null); }

        public RecipeSpec<K, R> input(K key, long amount) { return input(key, BigInteger.valueOf(amount)); }

        /** A consumed input whose slot hands {@code remainderAmount} of {@code remainderKey} back per firing. */
        public RecipeSpec<K, R> input(K key, BigInteger amount, K remainderKey, BigInteger remainderAmount) {
            view.input(Objects.requireNonNull(key, "key"), Bridge.amount(amount), remainderKey,
                remainderAmount == null ? PlannerAmount.ZERO : Bridge.amount(remainderAmount));
            return this;
        }

        /** A gross output per firing: normal products and normalised returned stock alike. */
        public RecipeSpec<K, R> output(K key, long amount) {
            view.output(Objects.requireNonNull(key, "key"), amount);
            return this;
        }

        /** NeoECO: cycle-safe static semantics and no durability requirement. Default true. */
        public RecipeSpec<K, R> circuitSafe(boolean value) { view.circuitSafe(value); return this; }

        /** NeoECO's validated profile is NET_GROWTH_SAFE. Default true. */
        public RecipeSpec<K, R> growthSafe(boolean value) { view.growthSafe(value); return this; }

        /** NeoECO's {@code unsupportedReason} for this view. */
        public RecipeSpec<K, R> reject(String reason) { view.reject(Objects.requireNonNull(reason, "reason")); return this; }

        public Builder<K, R> add() {
            owner.assembler.add(view);
            return owner;
        }
    }
}
