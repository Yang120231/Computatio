package com.y271727uy.computatio.api.math;

import com.y271727uy.computatio.algorithm.boundedresource.MaxFeasibleSearch;

import java.math.BigInteger;
import java.util.function.LongPredicate;
import java.util.function.Predicate;

/**
 * Binary search for the largest value a monotone predicate accepts (true on a prefix, false after it).
 *
 * <p>{@code low} is assumed feasible and is never tested; callers that are unsure test it first. Every probe is the
 * upper midpoint {@code low + ceil((high - low) / 2)}, so the probe sequence is fixed by the arguments and the
 * answers. With {@code low >= high} nothing is tested and {@code low} is returned.</p>
 */
public final class MonotoneSearch {
    private MonotoneSearch() {
    }

    /** Largest value in {@code [low, high]} accepted by {@code feasible}, given that {@code low} is accepted. */
    public static long largestFeasible(long low, long high, LongPredicate feasible) {
        return MaxFeasibleSearch.largestFeasible(low, high, feasible);
    }

    /** {@link #largestFeasible(long, long, LongPredicate)} for exact amounts beyond the long range. */
    public static BigInteger largestFeasible(BigInteger low, BigInteger high, Predicate<BigInteger> feasible) {
        return MaxFeasibleSearch.largestFeasible(low, high, feasible);
    }
}
