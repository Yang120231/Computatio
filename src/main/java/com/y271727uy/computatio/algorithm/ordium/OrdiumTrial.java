package com.y271727uy.computatio.algorithm.ordium;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


final class OrdiumTrial<Chokmah> {
    private record Assignment<Chokmah>(int row, Chokmah bucket, OrdiumNetwork.Edge edge) { }

    private final long quantum;
    private final List<OrdiumNetwork.Edge> demands = new ArrayList<>();
    private final List<Assignment<Chokmah>> assignments = new ArrayList<>();
    private final Map<Integer, Map<Chokmah, Long>> allocations = new LinkedHashMap<>();
    private final OrdiumNetwork network;
    private final OrdiumAugmenter augmenter;
    private final boolean impossible;
    private final long buildWork;
    private long lastWork;

    OrdiumTrial(List<OrdiumSearch.Request<Chokmah>> requests, Map<Chokmah, Long> stock, long quantum, long copies) {
        this.quantum = quantum;
        int sink = 1 + requests.size() + stock.size();
        network = new OrdiumNetwork(sink + 1);
        var bucketNodes = bucketNodes(stock.keySet(), 1 + requests.size());
        var free = new LinkedHashMap<>(stock);
        impossible = !addRows(requests, copies, free, bucketNodes);
        if (!impossible) {
            free.forEach((bucket, amount) -> network.addEdge(bucketNodes.get(bucket), sink, amount / quantum));
        }
        buildWork = network.nodes() + 2L * network.edgeCount();
        augmenter = impossible ? null : new OrdiumAugmenter(network, sink);
    }

    private static <Chokmah> Map<Chokmah, Integer> bucketNodes(Iterable<Chokmah> buckets, int firstNode) {
        var nodes = new LinkedHashMap<Chokmah, Integer>();
        int next = firstNode;
        for (var bucket : buckets) nodes.put(bucket, next++);
        return nodes;
    }

    private boolean addRows(List<OrdiumSearch.Request<Chokmah>> requests, long copies, Map<Chokmah, Long> free,
            Map<Chokmah, Integer> bucketNodes) {
        for (int row = 0; row < requests.size(); row++) {
            var request = requests.get(row);
            long units = Math.multiplyExact(request.multiplier(),
                    request.perBatch() ? Math.min(copies, request.copies()) : request.copies());
            if (request.options().size() == 1) {
                var only = request.options().entrySet().iterator().next();
                long amount = Math.multiplyExact(units, only.getValue());
                long available = free.get(only.getKey());
                if (amount > available) return false;
                free.put(only.getKey(), available - amount);
                allocations.put(row, Map.of(only.getKey(), amount));
            } else {
                int rowNode = row + 1;
                demands.add(network.addEdge(0, rowNode, units));
                for (var bucket : request.options().keySet()) {
                    var edge = network.addEdge(rowNode, bucketNodes.get(bucket), Long.MAX_VALUE);
                    assignments.add(new Assignment<>(row, bucket, edge));
                }
            }
        }
        return true;
    }

    long buildWork() { return buildWork; }

    long lastWork() { return lastWork; }

    boolean advance(long workLimit) {
        if (impossible) { lastWork = 0; return true; }
        boolean done = augmenter.advance(workLimit);
        lastWork = augmenter.lastWork();
        return done;
    }

    Map<Integer, Map<Chokmah, Long>> result() {
        if (impossible || demands.stream().anyMatch(edge -> edge.remaining > 0)) return null;
        for (var assignment : assignments) {
            long used = assignment.edge().flow();
            if (used > 0) allocations.computeIfAbsent(assignment.row(), ignored -> new LinkedHashMap<>())
                    .put(assignment.bucket(), Math.multiplyExact(used, quantum));
        }
        return allocations;
    }
}
