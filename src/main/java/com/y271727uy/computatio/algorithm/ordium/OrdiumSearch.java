package com.y271727uy.computatio.algorithm.ordium;

import java.util.List;
import java.util.Map;

final class OrdiumSearch<Chokmah> {
    record Request<Chokmah>(Map<Chokmah, Long> options, long copies, long multiplier, boolean perBatch) { }

    private final List<Request<Chokmah>> requests;
    private final Map<Chokmah, Long> stock;
    private final long quantum;
    private final boolean binary;

    private long trialCopies;
    private long low = 1;
    private long high;
    private boolean firstTrial = true;
    private OrdiumTrial<Chokmah> trial;

    private Map<Integer, Map<Chokmah, Long>> best;
    private boolean done;
    private long lastWork;

    OrdiumSearch(List<Request<Chokmah>> requests, Map<Chokmah, Long> stock, long quantum,
            long maxCopies, boolean binary) {
        this.requests = List.copyOf(requests);
        this.stock = Map.copyOf(stock);
        this.quantum = quantum;
        this.binary = binary;
        this.trialCopies = maxCopies;
        this.high = maxCopies - 1;
    }

    boolean advance(long workLimit) {
        lastWork = 0;
        while (!done && lastWork < workLimit) {
            if (trial == null) {
                trial = new OrdiumTrial<>(requests, stock, quantum, trialCopies);
                lastWork += trial.buildWork();
            }
            boolean decided = trial.advance(Math.max(0, workLimit - lastWork));
            lastWork += trial.lastWork();
            if (!decided) return false;
            record(trial.result());
            trial = null;
        }
        return done;
    }

    private void record(Map<Integer, Map<Chokmah, Long>> result) {
        if (firstTrial) {
            firstTrial = false;
            if (result != null || !binary) {
                best = result;
                done = true;
                return;
            }
        } else if (result != null) {
            best = result;
            low = trialCopies + 1;
        } else {
            high = trialCopies - 1;
        }
        if (low > high) done = true;
        else trialCopies = low + (high - low) / 2;
    }

    long lastWork() { return lastWork; }

    Map<Integer, Map<Chokmah, Long>> result() {
        if (!done) throw new IllegalStateException("It's not an infeasible result");
        return best;
    }
}
