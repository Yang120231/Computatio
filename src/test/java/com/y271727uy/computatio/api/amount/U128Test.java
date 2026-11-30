package com.y271727uy.computatio.api.amount;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.Random;
import org.junit.jupiter.api.Test;

class U128Test {
    private static final BigInteger TWO_128 = BigInteger.ONE.shiftLeft(128);

    @Test
    void randomArithmeticAgreesWithBigIntegerOrOverflowsToNull() {
        Random random = new Random(0xD1CEL);
        for (int i = 0; i < 300_000; i++) {
            BigInteger a = sample(random);
            BigInteger b = sample(random);
            U128 x = U128.of(a);
            U128 y = U128.of(b);
            String context = a + " , " + b;
            assertEquals(a, x.toBigInteger(), context);
            expect(a.add(b), x.add(y), context + " add");
            expect(a.subtract(b), x.subtract(y), context + " subtract");
            expect(a.multiply(b), x.multiply(y), context + " multiply");
            assertEquals(Integer.signum(a.compareTo(b)), Integer.signum(x.compareTo(y)), context);
            assertEquals(a.equals(b), x.equals(y), context);
            assertEquals(a.hashCode(), x.hashCode(), context);
            assertEquals(a.bitLength(), x.bitLength(), context);
            assertEquals(a.doubleValue(), x.doubleValue(), context);
            if (b.signum() != 0) {
                BigInteger[] expected = a.divideAndRemainder(b);
                U128.Division actual = x.divideAndRemainder(y);
                assertEquals(expected[0], actual.quotient().toBigInteger(), context + " quotient");
                assertEquals(expected[1], actual.remainder().toBigInteger(), context + " remainder");
            }
        }
    }

    @Test
    void longOperandsAgreeWithBigInteger() {
        Random random = new Random(0x64L);
        for (int i = 0; i < 200_000; i++) {
            BigInteger a = sample(random);
            long b = random.nextInt(8) == 0 ? Long.MIN_VALUE : random.nextLong();
            U128 x = U128.of(a);
            BigInteger big = BigInteger.valueOf(b);
            String context = a + " , " + b;
            expect(a.add(big), x.add(b), context + " add");
            expect(a.subtract(big), x.subtract(b), context + " subtract");
            if (b >= 0L) expect(a.multiply(big), x.multiply(b), context + " multiply");
            if (b > 0L) {
                assertEquals(a.divide(big), x.divide(b).toBigInteger(), context + " divide");
                assertEquals(a.remainder(big).longValueExact(), x.remainder(b), context + " remainder");
            }
            int distance = random.nextInt(140);
            expect(a.shiftLeft(distance), x.shiftLeft(distance), context + " shiftLeft " + distance);
            assertEquals(a.shiftRight(distance), x.shiftRight(distance).toBigInteger(), context + " shiftRight");
        }
    }

    @Test
    void boundaryValues() {
        assertNull(U128.of(TWO_128));
        assertNull(U128.of(BigInteger.ONE.negate()));
        assertEquals(TWO_128.subtract(BigInteger.ONE), U128.MAX.toBigInteger());
        assertNull(U128.MAX.add(1L));
        assertNull(U128.ZERO.subtract(1L));
        assertNull(U128.MAX.shiftLeft(1));
        assertThrows(IllegalArgumentException.class, () -> U128.of(-1L));
        assertThrows(ArithmeticException.class, () -> U128.ONE.divideAndRemainder(U128.ZERO));
        assertEquals(Long.MAX_VALUE, U128.MAX.toLongSaturated());
    }

    private static void expect(BigInteger exact, U128 actual, String context) {
        if (exact.signum() < 0 || exact.compareTo(TWO_128) >= 0) {
            assertNull(actual, context);
        } else {
            assertNotNull(actual, context);
            assertEquals(exact, actual.toBigInteger(), context);
        }
    }

    /** Covers every division path: one word, power of two, long divisor (Knuth) and shift-subtract. */
    private static BigInteger sample(Random random) {
        switch (random.nextInt(6)) {
            case 0: return new BigInteger(random.nextInt(129), random);
            case 1: return new BigInteger(64, random);
            case 2: return BigInteger.ONE.shiftLeft(random.nextInt(128));
            case 3: return BigInteger.ONE.shiftLeft(random.nextInt(128)).subtract(BigInteger.ONE).max(BigInteger.ONE);
            case 4: return BigInteger.valueOf(1 + random.nextInt(1000));
            default: return TWO_128.subtract(BigInteger.valueOf(1 + random.nextInt(1000)));
        }
    }
}
