package com.y271727uy.computatio.algorithm.fft;

import java.util.Arrays;

/**
 * Products with a real circulant matrix through the convolution theorem: the first column's spectrum is computed
 * once, each product is one forward and one inverse FFT. Sizes that are not powers of two are zero-padded to a
 * linear convolution whose tail is folded back modulo the size. Backs
 * {@link com.y271727uy.computatio.api.math.CirculantMatrix}; immutable after construction.
 */
public final class CirculantProduct {
    private static final int MAX_FFT_LENGTH = 1 << 30;

    private final int size;
    private final Radix2Fft fft;
    private final double[] spectrumReal;
    private final double[] spectrumImaginary;

    /**
     * @throws IllegalArgumentException if the column is empty or requires an FFT length greater than {@code 2^30}
     */
    public CirculantProduct(double[] firstColumn) {
        size = firstColumn.length;
        int length = fftLength(size);
        fft = new Radix2Fft(length);
        spectrumReal = Arrays.copyOf(firstColumn, length);
        spectrumImaginary = new double[length];
        fft.transform(spectrumReal, spectrumImaginary, false);
    }

    public int size() {
        return size;
    }

    /** The product in a new array; {@code vector} must have length {@link #size()} and is left unchanged. */
    public double[] multiply(double[] vector) {
        int length = spectrumReal.length;
        double[] real = Arrays.copyOf(vector, length);
        double[] imaginary = new double[length];
        fft.transform(real, imaginary, false);
        for (int i = 0; i < length; i++) {
            double productReal = real[i] * spectrumReal[i] - imaginary[i] * spectrumImaginary[i];
            imaginary[i] = real[i] * spectrumImaginary[i] + imaginary[i] * spectrumReal[i];
            real[i] = productReal;
        }
        fft.transform(real, imaginary, true);

        if (length == size) {
            return real;
        }
        // Zero padding yields linear convolution. Fold its tail back modulo the matrix size.
        for (int i = 0; i < size - 1; i++) {
            real[i] += real[i + size];
        }
        return Arrays.copyOf(real, size);
    }

    private static int fftLength(int size) {
        if (size == 0) {
            throw new IllegalArgumentException("First column must be nonempty");
        }
        if (Integer.bitCount(size) == 1) {
            return size;
        }
        long linearLength = 2L * size - 1;
        if (linearLength > MAX_FFT_LENGTH) {
            throw new IllegalArgumentException("Matrix size exceeds the supported FFT length");
        }
        return Integer.highestOneBit((int) linearLength - 1) << 1;
    }
}
