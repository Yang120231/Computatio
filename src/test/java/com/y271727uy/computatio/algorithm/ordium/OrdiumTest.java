package com.y271727uy.computatio.algorithm.ordium;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class OrdiumTest {
    // ---- Ported from LT InputCapacityBucketsTest (AE2 keys replaced by strings) ----

    @Test
    void tenThousandKeysWithTwoConsumersUseOneBucket() {
        var options = new LinkedHashMap<String, Long>();
        var stock = new LinkedHashMap<String, Long>();
        for (int i = 0; i < 10_000; i++) {
            String key = "bucket_key_" + i;
            options.put(key, 1L);
            stock.put(key, 1L);
        }
        var buckets = new OrdiumBuckets<>(List.of(options, options), stock);
        assertEquals(1, buckets.capacity.size());
        assertEquals(10_000L, buckets.capacity.values().iterator().next());
        assertEquals(1, buckets.options.get(0).size());
        assertEquals(20_000L, buckets.edges);
    }

    @Test
    void exactConsumerAndDifferentUnitSizesParticipateInBucketSignatures() {
        var buckets = new OrdiumBuckets<>(List.of(Map.of("a", 1L, "b", 1L), Map.of("a", 1L)), Map.of("a", 2L, "b", 2L));
        assertEquals(2, buckets.capacity.size());
        var units = new OrdiumBuckets<>(List.of(Map.of("a", 1L, "b", 2L)), Map.of("a", 2L, "b", 2L));
        assertEquals(2, units.capacity.size());
    }

    @Test
    void subTemplateFragmentsAreNotPooledIntoACompleteInput() {
        var buckets = new OrdiumBuckets<>(List.of(Map.of("fluid_a", 1_000L, "fluid_b", 1_000L)),
                Map.of("fluid_a", 500L, "fluid_b", 500L));
        assertEquals(1, buckets.capacity.size());
        assertEquals(0, buckets.capacity.values().iterator().next());
    }

    @Test
    void sparseMatchingResumesInsteadOfRestartingAndDoesNotUseARowKeyMatrix() {
        var requests = new ArrayList<OrdiumSearch.Request<String>>();
        var stock = new LinkedHashMap<String, Long>();
        String[] keys = new String[501];
        for (int i = 0; i < keys.length; i++) { keys[i] = "chain_" + i; stock.put(keys[i], 1L); }
        for (int i = 0; i < 500; i++) requests.add(new OrdiumSearch.Request<>(
                Map.of(keys[i], 1L, keys[i + 1], 1L), 1, 1, false));
        var search = new OrdiumSearch<>(requests, stock, 1, 1, false);
        int slices = 0;
        while (!search.advance(113)) assertTrue(++slices < 20_000, "saved BFS/path progress must eventually finish");
        assertTrue(slices > 1);
        var result = search.result();
        assertNotNull(result);
        var used = new HashMap<String, Long>();
        for (int i = 0; i < 500; i++) {
            assertEquals(1L, result.get(i).values().stream().mapToLong(Long::longValue).sum());
            result.get(i).forEach((key, amount) -> { assertTrue(stock.containsKey(key)); used.merge(key, amount, Long::sum); });
        }
        assertTrue(used.values().stream().allMatch(amount -> amount == 1));
    }

    @Test
    void renewableBatchSearchRetainsItsBinarySearchAcrossSlices() {
        var search = new OrdiumSearch<>(List.of(
                new OrdiumSearch.Request<>(Map.of("a", 1L, "b", 1L), 100, 1, true),
                new OrdiumSearch.Request<>(Map.of("a", 1L), 3, 1, false)),
                Map.of("a", 3L, "b", 7L), 1, 100, true);
        int slices = 0;
        while (!search.advance(7)) assertTrue(++slices < 1_000);
        assertNotNull(search.result());
        assertEquals(7L, search.result().get(0).values().stream().mapToLong(Long::longValue).sum());
        assertEquals(Map.of("a", 3L), search.result().get(1));
    }
}
