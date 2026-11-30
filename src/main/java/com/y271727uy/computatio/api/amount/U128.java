package com.y271727uy.computatio.api.amount;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Unsigned 128-bit magnitude stored in two longs. Arithmetic never allocates BigInteger; an overflowing add,
 * multiply or left shift, and a subtraction below zero, return {@code null} so the caller can fall back to a wider
 * tier.
 *
 * <p>Public view of {@link com.y271727uy.computatio.algorithm.amount.U128}.</p>
 */
public final class U128 implements Comparable<U128> {
    public static final U128 ZERO = new U128(com.y271727uy.computatio.algorithm.amount.U128.ZERO);
    public static final U128 ONE = new U128(com.y271727uy.computatio.algorithm.amount.U128.ONE);
    public static final U128 MAX = new U128(com.y271727uy.computatio.algorithm.amount.U128.MAX);

    private final com.y271727uy.computatio.algorithm.amount.U128 value;

    private U128(com.y271727uy.computatio.algorithm.amount.U128 value) {
        this.value = value;
    }

    /** {@code null} stays {@code null}: the implementation's overflow signal. */
    static U128 wrap(com.y271727uy.computatio.algorithm.amount.U128 value) {
        if (value == null) return null;
        if (value == com.y271727uy.computatio.algorithm.amount.U128.ZERO) return ZERO;
        if (value == com.y271727uy.computatio.algorithm.amount.U128.ONE) return ONE;
        return new U128(value);
    }

    com.y271727uy.computatio.algorithm.amount.U128 internal() {
        return value;
    }

    private U128 result(com.y271727uy.computatio.algorithm.amount.U128 computed, U128 other) {
        if (computed == value) return this;
        if (other != null && computed == other.value) return other;
        return wrap(computed);
    }

    public static U128 of(long value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.U128.of(value));
    }

    /** {@code null} when {@code value} is negative or needs more than 128 bits. */
    public static U128 of(BigInteger value) {
        return wrap(com.y271727uy.computatio.algorithm.amount.U128.of(value));
    }

    /** Both arguments are unsigned word bit patterns, including negative Java long values. */
    public static U128 ofParts(long hi, long lo) {
        return wrap(com.y271727uy.computatio.algorithm.amount.U128.ofParts(hi, lo));
    }

    public boolean isZero() { return value.isZero(); }

    public long highWord() { return value.highWord(); }

    public long lowWord() { return value.lowWord(); }

    public boolean fitsLong() { return value.fitsLong(); }

    public long longValue() { return value.longValue(); }

    public long toLongSaturated() { return value.toLongSaturated(); }

    public int bitLength() { return value.bitLength(); }

    public BigInteger toBigInteger() { return value.toBigInteger(); }

    /** Correctly rounded (round half to even), as {@link BigInteger#doubleValue()}. */
    public double doubleValue() { return value.doubleValue(); }

    public U128 add(U128 other) { return result(value.add(other.value), other); }

    public U128 add(long other) { return result(value.add(other), null); }

    public U128 subtract(U128 other) { return result(value.subtract(other.value), other); }

    public U128 subtract(long other) { return result(value.subtract(other), null); }

    public U128 multiply(long factor) { return result(value.multiply(factor), null); }

    public U128 multiply(U128 other) { return result(value.multiply(other.value), other); }

    public U128 shiftLeft(int distance) { return result(value.shiftLeft(distance), null); }

    public U128 shiftRight(int distance) { return result(value.shiftRight(distance), null); }

    public record Division(U128 quotient, U128 remainder) {}

    /** One division computes both results. */
    public Division divideAndRemainder(U128 divisor) {
        var division = value.divideAndRemainder(divisor.value);
        return new Division(result(division.quotient(), divisor), result(division.remainder(), divisor));
    }

    public U128 divide(long divisor) { return result(value.divide(divisor), null); }

    public long remainder(long divisor) { return value.remainder(divisor); }

    @Override
    public int compareTo(U128 other) {
        Objects.requireNonNull(other, "other");
        return value.compareTo(other.value);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof U128 magnitude && value.equals(magnitude.value);
    }

    /** Same magnitude hash as BigInteger. */
    @Override
    public int hashCode() { return value.hashCode(); }

    /** BigInteger's hash of the magnitude {@code high * 2^64 + low}, both unsigned. */
    public static int hashWords(long high, long low) {
        return com.y271727uy.computatio.algorithm.amount.U128.hashWords(high, low);
    }

    @Override
    public String toString() { return value.toString(); }
}
