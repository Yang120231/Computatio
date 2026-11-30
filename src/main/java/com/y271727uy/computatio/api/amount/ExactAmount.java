package com.y271727uy.computatio.api.amount;

import java.math.BigInteger;

/**
 * A non-negative exact amount that may also be unbounded. An unbounded amount absorbs every addition; its
 * {@code value} is zero and carries no meaning.
 */
public record ExactAmount(BigInteger value, boolean infinite) {
    public ExactAmount {
        if (value == null || value.signum() < 0) throw new IllegalArgumentException("Amount must not be negative");
    }

    public static ExactAmount finite(BigInteger value) { return new ExactAmount(value, false); }

    public static ExactAmount unbounded() { return new ExactAmount(BigInteger.ZERO, true); }

    /** The finite value as a {@link PlannerAmount}; zero when unbounded. */
    public PlannerAmount quantity() { return PlannerAmount.of(value); }

    /** {@code Long.MAX_VALUE} when unbounded or too large for a long. */
    public long longValueSaturated() { return infinite ? Long.MAX_VALUE : quantity().longValueSaturated(); }

    /** Rejects a result below zero. */
    public ExactAmount add(long amount) {
        return infinite ? this : finite(quantity().add(amount).toBigInteger());
    }

    public ExactAmount add(ExactAmount other) {
        return infinite || other.infinite ? unbounded()
                : finite(quantity().add(other.quantity()).toBigInteger());
    }
}
