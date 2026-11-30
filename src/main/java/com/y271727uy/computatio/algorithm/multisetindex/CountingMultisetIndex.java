package com.y271727uy.computatio.algorithm.multisetindex;

import java.util.Comparator;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A multiset index whose policies are supplied as functions, counting how many values were indexed and how many fell
 * back to the unindexed lists (values with no features). Backs
 * {@link com.y271727uy.computatio.api.multisetindex.MultisetIndex}.
 */
public final class CountingMultisetIndex<R> extends AbstractMultisetIndex<R> {
    private final Function<R, IntLongMultiset> featureExtractor;
    private final Predicate<R> supportsParallel;
    private final BiConsumer<R, FeatureCountTable> tableConsumer;
    private final Comparator<? super R> fallbackComparator;
    private int valueCount;
    private int indexedValueCount;
    private int fallbackValueCount;

    /** {@code fallbackComparator} may be {@code null} to keep the unindexed serial values in insertion order. */
    public CountingMultisetIndex(Function<R, IntLongMultiset> featureExtractor, Predicate<R> supportsParallel,
            BiConsumer<R, FeatureCountTable> tableConsumer, Comparator<? super R> fallbackComparator) {
        this.featureExtractor = featureExtractor;
        this.supportsParallel = supportsParallel;
        this.tableConsumer = tableConsumer;
        this.fallbackComparator = fallbackComparator;
    }

    public int valueCount() {
        return valueCount;
    }

    public int indexedValueCount() {
        return indexedValueCount;
    }

    public int fallbackValueCount() {
        return fallbackValueCount;
    }

    @Override
    protected IntLongMultiset extractFeatureMultiset(R value) {
        valueCount++;
        IntLongMultiset features = featureExtractor.apply(value);
        if (features.size() == 0) {
            fallbackValueCount++;
        } else {
            indexedValueCount++;
        }
        return features;
    }

    @Override
    protected void setFeatureCountTable(R value, FeatureCountTable table) {
        tableConsumer.accept(value, table);
    }

    @Override
    protected boolean supportsParallel(R value) {
        return supportsParallel.test(value);
    }

    @Override
    protected void finishBuild() {
        super.finishBuild();
        if (fallbackComparator != null) {
            unindexedSerial.sort(fallbackComparator);
        }
    }
}
