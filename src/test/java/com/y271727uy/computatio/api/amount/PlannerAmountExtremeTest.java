package com.y271727uy.computatio.api.amount;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PlannerAmountExtremeTest {
    private static final long[] EDGES = {
        Long.MIN_VALUE, Long.MIN_VALUE + 1, -(1L << 32), -2, -1, 0, 1, 2, (1L << 31) - 1, 1L << 31, 1L << 32,
        3_037_000_499L, 3_037_000_500L, Long.MAX_VALUE / 2, Long.MAX_VALUE - 1, Long.MAX_VALUE
    };

    @Test
    void everyEdgePairAgreesWithBigInteger() {
        for (long a : EDGES) {
            for (long b : EDGES) {
                check(BigInteger.valueOf(a), BigInteger.valueOf(b));
            }
        }
    }

    @Test
    void randomMixedWidthOperationsAgreeWithBigInteger() {
        Random random = new Random(0xC0FFEE);
        for (int i = 0; i < 200_000; i++) {
            check(sample(random), sample(random));
        }
    }

    @Test
    void u128TierBoundariesAgreeWithBigInteger() {
        BigInteger[] edges = tierEdges();
        for (BigInteger a : edges) {
            for (BigInteger b : edges) {
                check(a, b);
            }
        }
    }

    @Test
    void randomU128TierOperationsAgreeWithBigInteger() {
        Random random = new Random(0x128128L);
        for (int i = 0; i < 200_000; i++) {
            check(sampleU128Tier(random), sampleU128Tier(random));
        }
    }

    @Test
    void shiftsPowersAndNarrowingAgreeWithBigInteger() {
        Random random = new Random(0x5A1FL);
        for (int i = 0; i < 50_000; i++) {
            BigInteger a = random.nextBoolean() ? sampleU128Tier(random) : sample(random);
            PlannerAmount x = PlannerAmount.of(a);
            int distance = random.nextInt(260) - 130;
            String context = a + " shift " + distance;
            assertEquals(a.shiftLeft(distance), x.shiftLeft(distance).toBigInteger(), context);
            assertEquals(a.shiftRight(distance), x.shiftRight(distance).toBigInteger(), context);
            assertEquals(a.bitLength(), x.bitLength(), context);
            assertEquals(a.longValue(), x.longValue(), context);
            assertEquals(a.intValue(), x.intValue(), context);
            assertEquals(a.doubleValue(), x.doubleValue(), context);
            assertEquals(a.abs().bitLength() <= 128, x.fitsDoubleLong(), context);
            assertEquals(a, PlannerAmount.parse(a.toString()).toBigInteger(), context);
            assertEquals(a.toString(), x.toString(), context);
            assertEquals(a.negate(), x.negate().toBigInteger(), context);
            assertEquals(a.abs(), x.abs().toBigInteger(), context);
            int exponent = random.nextInt(4);
            assertEquals(a.pow(exponent), x.pow(exponent).toBigInteger(), context + " pow " + exponent);
        }
    }

    @Test
    void longOperandOverloadsAgreeWithBigInteger() {
        Random random = new Random(0x10A6L);
        for (int i = 0; i < 100_000; i++) {
            BigInteger a = random.nextBoolean() ? sampleU128Tier(random) : sample(random);
            long b = random.nextInt(4) == 0 ? EDGES[random.nextInt(EDGES.length)] : random.nextLong();
            PlannerAmount x = PlannerAmount.of(a);
            BigInteger big = BigInteger.valueOf(b);
            String context = a + " , " + b;
            assertEquals(a.add(big), x.add(b).toBigInteger(), context);
            assertEquals(a.subtract(big), x.subtract(b).toBigInteger(), context);
            assertEquals(a.multiply(big), x.multiply(b).toBigInteger(), context);
        }
    }

    @Test
    void promotionAndDemotionAreValueBased() {
        PlannerAmount max = PlannerAmount.of(Long.MAX_VALUE);
        PlannerAmount wide = max.add(PlannerAmount.ONE);
        assertFalse(wide.fitsLong());
        PlannerAmount back = wide.subtract(PlannerAmount.ONE);
        assertTrue(back.fitsLong());
        assertEquals(max, back);
        assertEquals(max.hashCode(), back.hashCode());
        assertEquals(PlannerAmount.of(BigInteger.valueOf(Long.MAX_VALUE)), max);
        assertThrows(ArithmeticException.class, wide::longValueExact);
        assertEquals(BigInteger.valueOf(Long.MIN_VALUE).negate(),
            PlannerAmount.of(Long.MIN_VALUE).divide(PlannerAmount.of(-1)).toBigInteger());
        assertEquals(PlannerAmount.ZERO, PlannerAmount.of(Long.MIN_VALUE).remainder(PlannerAmount.of(-1)));
    }

    @Test
    void hugeExactValuesKeepEveryDigit() {
        BigInteger googolPlusOne = BigInteger.TEN.pow(100).add(BigInteger.ONE);
        PlannerAmount amount = PlannerAmount.of(googolPlusOne);
        assertEquals(googolPlusOne.multiply(googolPlusOne), amount.multiply(amount).toBigInteger());
        assertEquals(BigInteger.ONE, amount.subtract(PlannerAmount.of(BigInteger.TEN.pow(100))).toBigInteger());
        BigInteger huge = BigInteger.ONE.shiftLeft(100_000).add(BigInteger.ONE);
        assertEquals(BigInteger.ONE.shiftLeft(99_999).add(BigInteger.ONE),
            PlannerAmount.of(huge).ceilDiv(PlannerAmount.of(2)).toBigInteger());
    }

    @Test
    void invalidDivisionIsRejected() {
        assertThrows(ArithmeticException.class, () -> PlannerAmount.ONE.divide(PlannerAmount.ZERO));
        assertThrows(ArithmeticException.class, () -> PlannerAmount.ONE.remainder(PlannerAmount.ZERO));
        assertThrows(IllegalArgumentException.class, () -> PlannerAmount.of(-1).ceilDiv(PlannerAmount.ONE));
        assertThrows(IllegalArgumentException.class, () -> PlannerAmount.ONE.ceilDiv(PlannerAmount.ZERO));
    }

    private static void check(BigInteger a, BigInteger b) {
        PlannerAmount x = PlannerAmount.of(a);
        PlannerAmount y = PlannerAmount.of(b);
        String context = a + " , " + b;
        assertEquals(a.add(b), x.add(y).toBigInteger(), context);
        assertEquals(a.subtract(b), x.subtract(y).toBigInteger(), context);
        assertEquals(a.multiply(b), x.multiply(y).toBigInteger(), context);
        assertEquals(Integer.signum(a.compareTo(b)), Integer.signum(x.compareTo(y)), context);
        assertEquals(a.equals(b), x.equals(y), context);
        assertEquals(a.hashCode(), x.hashCode(), context);
        assertEquals(b.hashCode(), y.hashCode(), context);
        assertEquals(a.min(b), x.min(y).toBigInteger(), context);
        assertEquals(a.max(b), x.max(y).toBigInteger(), context);
        assertEquals(a.signum(), x.signum(), context);
        assertEquals(a.bitLength() <= 63, x.fitsLong(), context);
        assertEquals(a.gcd(b), x.gcd(y).toBigInteger(), context);
        if (b.signum() != 0) {
            assertEquals(a.divide(b), x.divide(y).toBigInteger(), context);
            assertEquals(a.remainder(b), x.remainder(y).toBigInteger(), context);
            BigInteger[] expected = a.divideAndRemainder(b);
            PlannerAmount[] actual = x.divideAndRemainder(y);
            assertEquals(expected[0], actual[0].toBigInteger(), context);
            assertEquals(expected[1], actual[1].toBigInteger(), context);
        }
        if (a.signum() >= 0 && b.signum() > 0) {
            BigInteger[] qr = a.divideAndRemainder(b);
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(ceil, x.ceilDiv(y).toBigInteger(), context);
        }
    }

    /** Values around the long/U128 and U128/BigInteger boundaries, with both signs. */
    private static BigInteger[] tierEdges() {
        BigInteger two64 = BigInteger.ONE.shiftLeft(64);
        BigInteger two127 = BigInteger.ONE.shiftLeft(127);
        BigInteger two128 = BigInteger.ONE.shiftLeft(128);
        BigInteger longMax = BigInteger.valueOf(Long.MAX_VALUE);
        BigInteger[] bases = {BigInteger.ZERO, BigInteger.ONE, BigInteger.valueOf(3), longMax, longMax.add(BigInteger.ONE),
            two64.subtract(BigInteger.ONE), two64, two64.add(BigInteger.ONE), two64.multiply(BigInteger.valueOf(3)),
            two127.subtract(BigInteger.ONE), two127, two128.subtract(BigInteger.ONE), two128, two128.add(BigInteger.ONE)};
        BigInteger[] result = new BigInteger[bases.length * 2];
        for (int i = 0; i < bases.length; i++) {
            result[2 * i] = bases[i];
            result[2 * i + 1] = bases[i].negate();
        }
        return result;
    }

    /** Mostly magnitudes in [2^63, 2^128], where the U128 tier is used, plus small divisors for Knuth's path. */
    private static BigInteger sampleU128Tier(Random random) {
        BigInteger magnitude;
        switch (random.nextInt(4)) {
            case 0: magnitude = new BigInteger(64 + random.nextInt(65), random); break;
            case 1: magnitude = BigInteger.ONE.shiftLeft(63 + random.nextInt(66))
                .add(BigInteger.valueOf(random.nextInt(5) - 2)); break;
            case 2: magnitude = BigInteger.valueOf(random.nextLong()).abs().add(BigInteger.ONE); break;
            default: magnitude = BigInteger.valueOf(1 + random.nextInt(1 << 20)); break;
        }
        return random.nextBoolean() ? magnitude : magnitude.negate();
    }

    private static BigInteger sample(Random random) {
        switch (random.nextInt(5)) {
            case 0: return BigInteger.valueOf(EDGES[random.nextInt(EDGES.length)] + random.nextInt(5) - 2);
            case 1: return BigInteger.valueOf(random.nextLong());
            case 2: return BigInteger.valueOf(random.nextInt(2001) - 1000);
            case 3: return new BigInteger(64 + random.nextInt(200), random).multiply(BigInteger.valueOf(random.nextBoolean() ? 1 : -1));
            default: return BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.valueOf(random.nextInt(5) - 2));
        }
    }
}
