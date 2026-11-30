package com.y271727uy.computatio.api.amount;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HugeAmountTest {
    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger TWO_64 = BigInteger.ONE.shiftLeft(64);
    private static final BigInteger TWO_128 = BigInteger.ONE.shiftLeft(128);

    @Test
    void randomArithmeticAgreesWithBigInteger() {
        Random random = new Random(0x4A6EL);
        for (int i = 0; i < 300_000; i++) {
            BigInteger a = sample(random), b = sample(random);
            long l = random.nextBoolean() ? random.nextLong() & Long.MAX_VALUE : random.nextInt(1000);
            HugeAmount x = HugeAmount.of(a), y = HugeAmount.of(b);
            BigInteger big = BigInteger.valueOf(l);
            String context = a + " , " + b + " , " + l;
            assertEquals(a, x.toBigInteger(), context);
            assertEquals(a.toString(), x.toString(), context);
            assertEquals(a.add(b), x.add(y).toBigInteger(), context);
            assertEquals(a.add(big), x.add(l).toBigInteger(), context);
            if (a.compareTo(b) >= 0) assertEquals(a.subtract(b), x.subtract(y).toBigInteger(), context);
            else assertThrows(IllegalArgumentException.class, () -> x.subtract(y), context);
            if (a.compareTo(big) >= 0) assertEquals(a.subtract(big), x.subtract(l).toBigInteger(), context);
            else assertThrows(IllegalArgumentException.class, () -> x.subtract(l), context);
            assertEquals(Integer.signum(a.compareTo(b)), Integer.signum(x.compareTo(y)), context);
            assertEquals(a.equals(b), x.equals(y), context);
            assertEquals(a.hashCode(), x.hashCode(), context);
            assertEquals(a.min(b), x.min(y).toBigInteger(), context);
            assertEquals(a.compareTo(LONG_MAX) > 0, x.isBig(), context);
            assertEquals(a.signum() == 0, x.isZero(), context);
            assertEquals(a.min(LONG_MAX).longValueExact(), x.toLongSaturated(), context);
            assertEquals(a, x.quantity().toBigInteger(), context);
            assertEquals(a, x.toUnsignedLongArray().toBigInteger(), context);
            U128 u = x.toU128();
            if (a.compareTo(TWO_128) < 0) assertEquals(a, u.toBigInteger(), context);
            else assertNull(u, context);
            assertEquals(x, HugeAmount.of(x.toUnsignedLongArray()), context);
            if (u != null) assertEquals(x, HugeAmount.of(u), context);
        }
    }

    @Test
    void unsignedLongArrayAgreesWithBigInteger() {
        Random random = new Random(0x0A11L);
        for (int i = 0; i < 300_000; i++) {
            BigInteger a = sample(random), b = sample(random);
            long l = random.nextLong() & Long.MAX_VALUE;
            UnsignedLongArray x = UnsignedLongArray.fromBigInteger(a), y = UnsignedLongArray.fromBigInteger(b);
            String context = a + " , " + b + " , " + l;
            assertEquals(a, x.toBigInteger(), context);
            assertEquals(a.add(b), x.add(y).toBigInteger(), context);
            assertEquals(a.add(BigInteger.valueOf(l)), x.add(l).toBigInteger(), context);
            if (a.compareTo(b) >= 0) assertEquals(a.subtract(b), x.subtract(y).toBigInteger(), context);
            else assertThrows(ArithmeticException.class, () -> x.subtract(y), context);
            if (a.compareTo(BigInteger.valueOf(l)) >= 0) {
                assertEquals(a.subtract(BigInteger.valueOf(l)), x.subtract(l).toBigInteger(), context);
            } else {
                assertThrows(ArithmeticException.class, () -> x.subtract(l), context);
            }
            assertEquals(Integer.signum(a.compareTo(b)), Integer.signum(x.compareTo(y)), context);
            assertEquals(a.equals(b), x.equals(y), context);
            assertEquals(a.hashCode(), x.hashCode(), context);
            assertEquals(a.bitLength(), x.bitLength(), context);
            assertEquals(x, UnsignedLongArray.fromLimbs(x.toLongArray()), context);
        }
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> HugeAmount.of(-1L));
        assertThrows(IllegalArgumentException.class, () -> HugeAmount.of(BigInteger.valueOf(-1)));
        assertThrows(IllegalArgumentException.class, () -> HugeAmount.ZERO.add(-1L));
        assertThrows(IllegalArgumentException.class, () -> HugeAmount.ZERO.subtract(1L));
        assertThrows(IllegalArgumentException.class, () -> UnsignedLongArray.fromLong(-1L));
        assertSame(HugeAmount.ZERO, HugeAmount.of(0L));
    }

    /** Magnitudes around the long, U128 and multi-limb boundaries, where carries and borrows cross words. */
    private static BigInteger sample(Random random) {
        switch (random.nextInt(7)) {
            case 0: return BigInteger.valueOf(random.nextInt(1000));
            case 1: return BigInteger.valueOf(random.nextLong() & Long.MAX_VALUE);
            case 2: return LONG_MAX.add(BigInteger.valueOf(random.nextInt(5) - 2));
            case 3: return TWO_64.add(BigInteger.valueOf(random.nextInt(5) - 2));
            case 4: return TWO_128.add(BigInteger.valueOf(random.nextInt(5) - 2));
            case 5: return BigInteger.ONE.shiftLeft(64 * (1 + random.nextInt(4))).subtract(BigInteger.ONE);
            default: return new BigInteger(1 + random.nextInt(320), random);
        }
    }
}
