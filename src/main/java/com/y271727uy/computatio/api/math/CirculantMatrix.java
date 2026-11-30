package com.y271727uy.computatio.api.math;

import com.y271727uy.computatio.algorithm.fft.CirculantProduct;

import java.util.Objects;

/**
 * An immutable real circulant matrix defined by its first column {@code c}.
 * Entry {@code (row, column)} is {@code c[(row - column) mod size]} using a nonnegative remainder.
 *
 * <p>Construction and multiplication take {@code O(n log n)} time and {@code O(n)} space.
 * The first column's spectrum is reused across products, and instances can be used concurrently.
 * Computation uses double-precision FFT arithmetic, so products may have rounding error and
 * large inputs can overflow intermediate values.
 */
public final class CirculantMatrix {
    private final CirculantProduct product;

    private CirculantMatrix(CirculantProduct product) {
        this.product = product;
    }

    /**
     * Creates a circulant matrix from a snapshot of its first column.
     *
     * @throws NullPointerException if {@code firstColumn} is null
     * @throws IllegalArgumentException if the column is empty or requires an FFT length greater than {@code 2^30}
     */
    public static CirculantMatrix ofFirstColumn(double[] firstColumn) {
        return new CirculantMatrix(new CirculantProduct(Objects.requireNonNull(firstColumn, "firstColumn")));
    }

    /** Returns the number of rows and columns. */
    public int size() {
        return product.size();
    }

    /**
     * Returns the matrix-vector product in a new array and leaves {@code vector} unchanged.
     *
     * @throws NullPointerException if {@code vector} is null
     * @throws IllegalArgumentException if the vector length differs from the matrix size
     */
    public double[] multiply(double[] vector) {
        Objects.requireNonNull(vector, "vector");
        if (vector.length != product.size()) {
            throw new IllegalArgumentException("Vector length must match matrix size");
        }
        return product.multiply(vector);
    }
}
