package com.y271727uy.computatio.algorithm.ordium;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class OrdiumBuckets<Chokmah> {
    private record Acceptance(int row, long unit) { }

    final Map<Chokmah, Chokmah> bucketOf = new HashMap<>();
    final Map<Chokmah, Long> unitOf = new HashMap<>();
    final Map<Chokmah, Long> capacity = new LinkedHashMap<>();
    final List<Map<Chokmah, Long>> options;
    final long edges;

    OrdiumBuckets(List<? extends Map<Chokmah, Long>> rows, Map<Chokmah, Long> stock) {
        edges = rows.stream().mapToLong(Map::size).sum();
        var representatives = new HashMap<List<Acceptance>, Chokmah>();
        acceptancesByKey(rows).forEach((key, signature) -> {
            var bucket = representatives.computeIfAbsent(signature, ignored -> key);
            long unit = sharedUnit(signature);
            long amount = Math.max(0, stock.getOrDefault(key, 0L));
            bucketOf.put(key, bucket);
            unitOf.put(key, unit);
            capacity.merge(bucket, amount - amount % unit, Math::addExact);
        });
        options = compress(rows);
    }

    private static <Chokmah> Map<Chokmah, List<Acceptance>> acceptancesByKey(List<? extends Map<Chokmah, Long>> rows) {
        var acceptances = new LinkedHashMap<Chokmah, List<Acceptance>>();
        for (int row = 0; row < rows.size(); row++) {
            for (var entry : rows.get(row).entrySet()) {
                acceptances.computeIfAbsent(entry.getKey(), ignored -> new ArrayList<>())
                        .add(new Acceptance(row, entry.getValue()));
            }
        }
        acceptances.replaceAll((key, list) -> List.copyOf(list));
        return acceptances;
    }

    private static long sharedUnit(List<Acceptance> signature) {
        long unit = signature.get(0).unit();
        for (var acceptance : signature) if (acceptance.unit() != unit) return 1;
        return unit;
    }

    private List<Map<Chokmah, Long>> compress(List<? extends Map<Chokmah, Long>> rows) {
        var compressed = new ArrayList<Map<Chokmah, Long>>(rows.size());
        for (var row : rows) {
            var buckets = new LinkedHashMap<Chokmah, Long>();
            row.forEach((key, amount) -> buckets.putIfAbsent(bucketOf.get(key), amount));
            compressed.add(buckets);
        }
        return compressed;
    }
}
