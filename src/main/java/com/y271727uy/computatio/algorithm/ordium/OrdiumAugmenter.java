package com.y271727uy.computatio.algorithm.ordium;

import java.util.Arrays;

final class OrdiumAugmenter {
    private enum Phase { SEARCH, MEASURE, PUSH }

    private static final int SOURCE = 0;

    private final OrdiumNetwork network;
    private final int sink;
    private final OrdiumNetwork.Edge[] parent;
    private final int[] queue;
    private final int[] seen;
    private int generation;
    private int head;
    private int tail;
    private int scanning;
    private int edgeCursor;

    private Phase phase;
    private int pathNode;
    private long bottleneck;

    private boolean done;
    private long lastWork;

    OrdiumAugmenter(OrdiumNetwork network, int sink) {
        this.network = network;
        this.sink = sink;
        int nodes = network.nodes();
        parent = new OrdiumNetwork.Edge[nodes];
        queue = new int[nodes];
        seen = new int[nodes];
        beginSearch();
    }

    boolean advance(long workLimit) {
        lastWork = 0;
        while (!done && lastWork < workLimit) {
            if (phase == Phase.SEARCH) searchStep();
            else pathStep();
        }
        return done;
    }

    long lastWork() { return lastWork; }

    private void beginSearch() {
        if (++generation == 0) { Arrays.fill(seen, 0); generation = 1; }
        head = 0;
        tail = 1;
        queue[0] = SOURCE;
        seen[SOURCE] = generation;
        scanning = -1;
        phase = Phase.SEARCH;
    }

    private void searchStep() {
        if (seen[sink] == generation) {
            phase = Phase.MEASURE;
            pathNode = sink;
            bottleneck = Long.MAX_VALUE;
            return;
        }
        if (scanning < 0) {
            if (head == tail) { done = true; return; }
            scanning = queue[head++];
            edgeCursor = 0;
            lastWork++;
        }
        var edges = network.edges(scanning);
        if (edgeCursor == edges.size()) { scanning = -1; return; }
        var edge = edges.get(edgeCursor++);
        lastWork++;
        if (edge.remaining > 0 && seen[edge.to] != generation) {
            parent[edge.to] = edge;
            seen[edge.to] = generation;
            queue[tail++] = edge.to;
        }
    }

    private void pathStep() {
        if (pathNode == SOURCE) {
            if (phase == Phase.MEASURE) {
                phase = Phase.PUSH;
                pathNode = sink;
            } else {
                beginSearch();
                return;
            }
        }
        var edge = parent[pathNode];
        if (phase == Phase.MEASURE) {
            bottleneck = Math.min(bottleneck, edge.remaining);
        } else {
            edge.remaining -= bottleneck;
            edge.reverse.remaining = Math.addExact(edge.reverse.remaining, bottleneck);
        }
        pathNode = edge.from;
        lastWork++;
    }
}
