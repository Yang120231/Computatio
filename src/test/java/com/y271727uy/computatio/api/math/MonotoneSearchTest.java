package com.y271727uy.computatio.api.math;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MonotoneSearchTest {
    @Test
    void findsTheLastAcceptedValueOfEveryThreshold() {
        for (long low = 0; low < 12; low++) {
            for (long high = low; high < 40; high++) {
                for (long threshold = low; threshold <= high; threshold++) {
                    long limit = threshold;
                    assertEquals(threshold, MonotoneSearch.largestFeasible(low, high, value -> value <= limit));
                    assertEquals(BigInteger.valueOf(threshold), MonotoneSearch.largestFeasible(BigInteger.valueOf(low),
                        BigInteger.valueOf(high), value -> value.longValueExact() <= limit));
                }
            }
        }
    }

    @Test
    void neverTestsLowAndProbesUpperMidpoints() {
        Random random = new Random(0x5EA4L);
        for (int i = 0; i < 100_000; i++) {
            long low = random.nextLong() >> random.nextInt(64);
            long high = low + ((random.nextLong() & Long.MAX_VALUE) >>> random.nextInt(63));
            if (high < low) high = Long.MAX_VALUE;
            long threshold = low + (long) (random.nextDouble() * (double) (high - low));
            if (threshold < low || threshold > high) threshold = low;
            long limit = threshold;
            long[] bounds = {low, high};
            List<Long> probes = new ArrayList<>();
            long found = MonotoneSearch.largestFeasible(low, high, value -> {
                probes.add(value);
                assertTrue(value > bounds[0] && value <= bounds[1], "probe outside (low, high]");
                return value <= limit;
            });
            assertEquals(threshold, found);
            assertTrue(probes.size() <= 64);
        }
    }

    @Test
    void emptyRangeTestsNothing() {
        assertEquals(5L, MonotoneSearch.largestFeasible(5L, 5L, value -> fail("tested")));
        assertEquals(5L, MonotoneSearch.largestFeasible(5L, 2L, value -> fail("tested")));
        assertEquals(Long.MIN_VALUE, MonotoneSearch.largestFeasible(Long.MIN_VALUE, Long.MAX_VALUE, value -> false));
        assertEquals(Long.MAX_VALUE, MonotoneSearch.largestFeasible(Long.MIN_VALUE, Long.MAX_VALUE, value -> true));
        BigInteger huge = BigInteger.ONE.shiftLeft(300);
        assertEquals(huge, MonotoneSearch.largestFeasible(BigInteger.ZERO, huge, value -> true));
        assertEquals(BigInteger.TEN, MonotoneSearch.largestFeasible(BigInteger.ZERO, huge,
            value -> value.compareTo(BigInteger.TEN) <= 0));
    }
}
