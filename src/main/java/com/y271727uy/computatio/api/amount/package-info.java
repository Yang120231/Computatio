/**
 * Exact integer amounts.
 *
 * <ul>
 *   <li>{@link com.y271727uy.computatio.api.amount.PlannerAmount}: signed, exact and immutable; it stays on a
 *   {@code long}, then a sign plus {@link com.y271727uy.computatio.api.amount.U128} magnitude, and only beyond 2^128
 *   on {@link java.math.BigInteger}, normalized to the smallest tier that fits.</li>
 *   <li>{@link com.y271727uy.computatio.api.amount.U128}: unsigned 128-bit magnitude in two words; overflowing
 *   operations return {@code null} instead of allocating.</li>
 *   <li>{@link com.y271727uy.computatio.api.amount.HugeAmount}: non-negative storage amount on a {@code long}, then a
 *   {@link com.y271727uy.computatio.api.amount.U128}, then an
 *   {@link com.y271727uy.computatio.api.amount.UnsignedLongArray} (adapted from Bigger AE2, MIT).</li>
 *   <li>{@link com.y271727uy.computatio.api.amount.ExactAmount}: a non-negative amount that may be unbounded.</li>
 * </ul>
 *
 * <p>The arithmetic lives in {@code algorithm.amount}; these classes are thin views over it. A result equal to an
 * operand is returned as that operand and small planner amounts are shared, but other results allocate one view
 * object in addition to the implementation's own.</p>
 */
package com.y271727uy.computatio.api.amount;
