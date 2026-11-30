package com.y271727uy.computatio.algorithm.fft;

/** A reusable radix-2 FFT over separate real and imaginary arrays. */
public final class Radix2Fft {
    private final int length;
    private final double[] cosine;
    private final double[] sine;

    public Radix2Fft(int length) {
        if (length <= 0 || Integer.bitCount(length) != 1) {
            throw new IllegalArgumentException("FFT length must be a positive power of two");
        }
        this.length = length;
        cosine = new double[length / 2];
        sine = new double[length / 2];
        for (int i = 0; i < cosine.length; i++) {
            double angle = 2.0 * Math.PI * i / length;
            cosine[i] = Math.cos(angle);
            sine[i] = Math.sin(angle);
        }
    }

    /** Transforms both arrays in place. The inverse includes normalization by the length. */
    public void transform(double[] real, double[] imaginary, boolean inverse) {
        if (real.length != length || imaginary.length != length || real == imaginary) {
            throw new IllegalArgumentException("FFT requires distinct arrays of the configured length");
        }
        for (int i = 1, reversed = 0; i < length; i++) {
            int bit = length >>> 1;
            while ((reversed & bit) != 0) {
                reversed ^= bit;
                bit >>>= 1;
            }
            reversed ^= bit;
            if (i < reversed) {
                double realValue = real[i];
                double imaginaryValue = imaginary[i];
                real[i] = real[reversed];
                imaginary[i] = imaginary[reversed];
                real[reversed] = realValue;
                imaginary[reversed] = imaginaryValue;
            }
        }

        double direction = inverse ? 1.0 : -1.0;
        for (int half = 1; half < length; half <<= 1) {
            int blockSize = half << 1;
            int step = length / blockSize;
            for (int start = 0; start < length; start += blockSize) {
                for (int offset = 0; offset < half; offset++) {
                    int even = start + offset;
                    int odd = even + half;
                    int angleIndex = offset * step;
                    double cos = cosine[angleIndex];
                    double sin = direction * sine[angleIndex];
                    double rotatedReal = cos * real[odd] - sin * imaginary[odd];
                    double rotatedImaginary = cos * imaginary[odd] + sin * real[odd];
                    real[odd] = real[even] - rotatedReal;
                    imaginary[odd] = imaginary[even] - rotatedImaginary;
                    real[even] += rotatedReal;
                    imaginary[even] += rotatedImaginary;
                }
            }
        }

        if (inverse) {
            for (int i = 0; i < length; i++) {
                real[i] /= length;
                imaginary[i] /= length;
            }
        }
    }
}
