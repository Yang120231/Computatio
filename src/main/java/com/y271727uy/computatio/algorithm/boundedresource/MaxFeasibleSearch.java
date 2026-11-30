package com.y271727uy.computatio.algorithm.boundedresource;

import java.math.BigInteger;
import java.util.Objects;
import java.util.function.LongPredicate;
import java.util.function.Predicate;

/** Searches the largest value accepted by a monotonic feasibility predicate. */
public final class MaxFeasibleSearch {
    private MaxFeasibleSearch() {}

    /**
     * Returns the largest value in [0, maximum] accepted by {@code feasible}.
     * The predicate must be monotonic: once true, every smaller value is true.
     */
    public static long find(long maximum, LongPredicate feasible) {
        if (maximum < 0L) throw new IllegalArgumentException("maximum must not be negative");
        if (feasible == null) throw new NullPointerException("feasible");
        if (!feasible.test(0L)) return 0L;
        long low = 0L;
        long high = maximum;
        while (low < high) {
            long mid = low + (high - low) / 2L + 1L;
            if (feasible.test(mid)) low = mid;
            else high = mid - 1L;
        }
        return low;
    }

    /**
     * Largest value in {@code [low, high]} accepted by {@code feasible}, given that {@code low} is accepted; it is
     * never tested. Probes are upper midpoints, {@code low + ceil((high - low) / 2)}, the order NeoECO's batch and
     * energy searches use. With {@code low >= high} nothing is tested and {@code low} is returned.
     */
    public static long largestFeasible(long low, long high, LongPredicate feasible) {
        Objects.requireNonNull(feasible, "feasible");
        while (low < high) {
            // Unsigned difference: exact for every low < high, including ranges wider than Long.MAX_VALUE.
            long difference = high - low;
            long candidate = low + (difference >>> 1) + (difference & 1L);
            if (feasible.test(candidate)) low = candidate;
            else high = candidate - 1L;
        }
        return low;
    }

    /** {@link #largestFeasible(long, long, LongPredicate)} for exact amounts beyond the long range. */
    public static BigInteger largestFeasible(BigInteger low, BigInteger high, Predicate<BigInteger> feasible) {
        Objects.requireNonNull(low, "low");
        Objects.requireNonNull(high, "high");
        Objects.requireNonNull(feasible, "feasible");
        while (low.compareTo(high) < 0) {
            BigInteger candidate = low.add(high.subtract(low).add(BigInteger.ONE).shiftRight(1));
            if (feasible.test(candidate)) low = candidate;
            else high = candidate.subtract(BigInteger.ONE);
        }
        return low;
    }
}
