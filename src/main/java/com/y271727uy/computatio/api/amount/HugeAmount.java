package com.y271727uy.computatio.api.amount;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Non-negative exact amount in three tiers, normalized to the smallest that fits: {@code long}, {@link U128} below
 * 2^128, and {@link UnsignedLongArray} beyond that. It is the unsigned storage counterpart of the signed
 * {@link PlannerAmount}; {@link #quantity()} converts between them. Negative operands and results are rejected.
 *
 * <p>Serialization stays with the caller: write {@link #toString()} or {@link #toBigInteger()} and read back with
 * {@link #of(BigInteger)}. Public view of {@link com.y271727uy.computatio.algorithm.amount.HugeAmount}.</p>
 */
public final class HugeAmount implements Comparable<HugeAmount> {
    public static final HugeAmount ZERO = new HugeAmount(com.y271727uy.computatio.algorithm.amount.HugeAmount.ZERO);

    private final com.y271727uy.computatio.algorithm.amount.HugeAmount value;

    private HugeAmount(com.y271727uy.computatio.algorithm.amount.HugeAmount value) {
        this.value = value;
    }

    static HugeAmount wrap(com.y271727uy.computatio.algorithm.amount.HugeAmount value) {
        return value == com.y271727uy.computatio.algorithm.amount.HugeAmount.ZERO ? ZERO : new HugeAmount(value);
    }

    private HugeAmount result(com.y271727uy.computatio.algorithm.amount.HugeAmount computed, HugeAmount other) {
        if (computed == value) return this;
        if (other != null && computed == other.value) return other;
        return wrap(computed);
    }

    public static HugeAmount of(long value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.HugeAmount.of(value));
    }

    public static HugeAmount of(BigInteger value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.HugeAmount.of(value));
    }

    public static HugeAmount of(U128 value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.HugeAmount.of(
            Objects.requireNonNull(value, "value").internal()));
    }

    /** Normalizes an immutable segmented magnitude without a BigInteger round trip. */
    public static HugeAmount of(UnsignedLongArray value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.HugeAmount.of(
            Objects.requireNonNull(value, "value").internal()));
    }

    public HugeAmount add(HugeAmount other) {
        Objects.requireNonNull(other, "other");
        return result(value.add(other.value), other);
    }

    public HugeAmount add(long other) { return result(value.add(other), null); }

    public HugeAmount subtract(HugeAmount other) {
        Objects.requireNonNull(other, "other");
        return result(value.subtract(other.value), other);
    }

    public HugeAmount subtract(long other) { return result(value.subtract(other), null); }

    public HugeAmount min(HugeAmount other) {
        return other == null || compareTo(other) <= 0 ? this : other;
    }

    public boolean isZero() { return value.isZero(); }

    /** Whether the amount exceeds {@code Long.MAX_VALUE}. */
    public boolean isBig() { return value.isBig(); }

    public long toLongSaturated() { return value.toLongSaturated(); }

    /** {@code null} only for values of 2^128 and above. */
    public U128 toU128() { return U128.wrap(value.toU128()); }

    public BigInteger toBigInteger() { return value.toBigInteger(); }

    public UnsignedLongArray toUnsignedLongArray() { return UnsignedLongArray.wrap(value.toUnsignedLongArray()); }

    /** Native arithmetic view for byte accounting and mixed quantity calculations. */
    public PlannerAmount quantity() { return PlannerAmount.wrap(value.quantity()); }

    /** A {@code null} other compares as smaller. */
    @Override
    public int compareTo(HugeAmount other) {
        return other == null ? 1 : value.compareTo(other.value);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof HugeAmount amount && value.equals(amount.value);
    }

    @Override
    public int hashCode() { return value.hashCode(); }

    @Override
    public String toString() { return value.toString(); }
}
