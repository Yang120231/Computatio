package com.y271727uy.computatio.api.amount;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Exact signed integer arithmetic; native tiers avoid BigInteger allocation.
 *
 * <p>Values are immutable and compared by value. Every operation is exact. Values stay on a {@code long}, then a sign
 * plus a 128-bit magnitude, and only beyond 2^128 on {@link BigInteger}, normalized to the smallest tier that fits.
 * The type is signed because subtraction is useful while calculating deltas, although ordinary material quantities
 * are non-negative.</p>
 *
 * <p>Public view of {@link com.y271727uy.computatio.algorithm.amount.PlannerAmount}. Results equal to an operand are
 * returned as that operand, and small values are shared, so most operations allocate at most this view.</p>
 */
public final class PlannerAmount implements Comparable<PlannerAmount> {
    private static final int CACHE_LOW = -128;
    private static final int CACHE_HIGH = 1024;
    private static final PlannerAmount[] CACHE = new PlannerAmount[CACHE_HIGH - CACHE_LOW + 1];

    public static final PlannerAmount ZERO =
        new PlannerAmount(com.y271727uy.computatio.algorithm.amount.PlannerAmount.ZERO);
    public static final PlannerAmount ONE =
        new PlannerAmount(com.y271727uy.computatio.algorithm.amount.PlannerAmount.ONE);

    private final com.y271727uy.computatio.algorithm.amount.PlannerAmount value;

    private PlannerAmount(com.y271727uy.computatio.algorithm.amount.PlannerAmount value) {
        this.value = value;
    }

    static PlannerAmount wrap(com.y271727uy.computatio.algorithm.amount.PlannerAmount value) {
        if (value == com.y271727uy.computatio.algorithm.amount.PlannerAmount.ZERO) return ZERO;
        if (value == com.y271727uy.computatio.algorithm.amount.PlannerAmount.ONE) return ONE;
        if (value.fitsLong()) {
            long small = value.longValue();
            if (small >= CACHE_LOW && small <= CACHE_HIGH) {
                int slot = (int) small - CACHE_LOW;
                PlannerAmount cached = CACHE[slot];
                if (cached == null) CACHE[slot] = cached = new PlannerAmount(value);
                return cached;
            }
        }
        return new PlannerAmount(value);
    }

    com.y271727uy.computatio.algorithm.amount.PlannerAmount internal() {
        return value;
    }

    /** Keeps the identity of an operand the implementation returned unchanged. */
    private PlannerAmount result(com.y271727uy.computatio.algorithm.amount.PlannerAmount computed, PlannerAmount other) {
        if (computed == value) return this;
        if (other != null && computed == other.value) return other;
        return wrap(computed);
    }

    public static PlannerAmount of(long value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.PlannerAmount.of(value));
    }

    public static PlannerAmount of(BigInteger value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.PlannerAmount.of(value));
    }

    /** Shares an immutable native magnitude without a BigInteger round trip. */
    public static PlannerAmount of(U128 value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.PlannerAmount.of(
            Objects.requireNonNull(value, "value").internal()));
    }

    /** Decimal parsing is an input boundary; subsequent arithmetic uses the normalized native tier. */
    public static PlannerAmount parse(String value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.PlannerAmount.parse(value));
    }

    public PlannerAmount add(PlannerAmount other) { return result(value.add(other.value), other); }

    public PlannerAmount add(long other) { return result(value.add(other), null); }

    public PlannerAmount subtract(PlannerAmount other) { return result(value.subtract(other.value), other); }

    public PlannerAmount subtract(long other) { return result(value.subtract(other), null); }

    public PlannerAmount negate() { return result(value.negate(), null); }

    public PlannerAmount multiply(PlannerAmount other) { return result(value.multiply(other.value), other); }

    public PlannerAmount multiply(long other) { return result(value.multiply(other), null); }

    /** Exact ceiling division for non-negative values and a positive divisor. */
    public PlannerAmount ceilDiv(PlannerAmount divisor) { return result(value.ceilDiv(divisor.value), divisor); }

    public PlannerAmount divide(PlannerAmount divisor) { return result(value.divide(divisor.value), divisor); }

    public PlannerAmount remainder(PlannerAmount divisor) { return result(value.remainder(divisor.value), divisor); }

    /** Truncating quotient and remainder (the remainder takes the dividend's sign), as BigInteger does. */
    public PlannerAmount[] divideAndRemainder(PlannerAmount divisor) {
        var division = value.divideAndRemainder(divisor.value);
        return new PlannerAmount[] {result(division[0], divisor), result(division[1], divisor)};
    }

    public PlannerAmount abs() { return result(value.abs(), null); }

    /** Non-negative greatest common divisor, as BigInteger does (gcd(0, 0) = 0). */
    public PlannerAmount gcd(PlannerAmount other) { return result(value.gcd(other.value), other); }

    /** Exact power by repeated squaring; {@code pow(0)} is one, including {@code 0^0}. */
    public PlannerAmount pow(int exponent) { return result(value.pow(exponent), null); }

    /** {@code this * 2^distance}; a negative distance shifts right. */
    public PlannerAmount shiftLeft(int distance) { return result(value.shiftLeft(distance), null); }

    /** Floor of {@code this / 2^distance}, rounding toward negative infinity as BigInteger does. */
    public PlannerAmount shiftRight(int distance) { return result(value.shiftRight(distance), null); }

    /** Same as {@link BigInteger#bitLength()}. */
    public int bitLength() { return value.bitLength(); }

    /** Exact planner storage estimate for a stack amount. */
    public static PlannerAmount stackBytes(PlannerAmount amount, long amountPerByte) {
        Objects.requireNonNull(amount, "amount");
        return amount.result(com.y271727uy.computatio.algorithm.amount.PlannerAmount.stackBytes(amount.value,
            amountPerByte), null);
    }

    public PlannerAmount min(PlannerAmount other) { return compareTo(other) <= 0 ? this : other; }

    public PlannerAmount max(PlannerAmount other) { return compareTo(other) >= 0 ? this : other; }

    public int signum() { return value.signum(); }

    public boolean isZero() { return value.isZero(); }

    public boolean fitsLong() { return value.fitsLong(); }

    /** True when the magnitude is below 2^128 (the native 128-bit tier or narrower). */
    public boolean fitsDoubleLong() { return value.fitsDoubleLong(); }

    /** Low 64 bits, as {@link BigInteger#longValue()}. */
    public long longValue() { return value.longValue(); }

    public int intValue() { return value.intValue(); }

    public int intValueExact() { return value.intValueExact(); }

    /** The value clamped to the long range (NeoECO's bounded projection). */
    public long longValueSaturated() { return value.longValueSaturated(); }

    /** Correctly rounded, as {@link BigInteger#doubleValue()}. */
    public double doubleValue() { return value.doubleValue(); }

    public long longValueExact() { return value.longValueExact(); }

    public BigInteger toBigInteger() { return value.toBigInteger(); }

    @Override
    public int compareTo(PlannerAmount other) {
        Objects.requireNonNull(other, "other");
        return value.compareTo(other.value);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof PlannerAmount amount && value.equals(amount.value);
    }

    /** Identical to {@code toBigInteger().hashCode()}. */
    @Override
    public int hashCode() { return value.hashCode(); }

    @Override
    public String toString() { return value.toString(); }
}
