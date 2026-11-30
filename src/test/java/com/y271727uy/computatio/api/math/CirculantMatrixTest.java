package com.y271727uy.computatio.api.math;

import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CirculantMatrixTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void firstColumnDeterminesTheDirectionOfEachCyclicShift() {
        CirculantMatrix matrix = CirculantMatrix.ofFirstColumn(new double[]{2, -3, 5});

        assertArrayEquals(new double[]{2, -3, 5}, matrix.multiply(new double[]{1, 0, 0}), TOLERANCE);
        assertArrayEquals(new double[]{5, 2, -3}, matrix.multiply(new double[]{0, 1, 0}), TOLERANCE);
        assertArrayEquals(new double[]{-3, 5, 2}, matrix.multiply(new double[]{0, 0, 1}), TOLERANCE);
    }

    @Test
    void matchesDenseMultiplicationForPowerOfTwoAndOtherSizes() {
        Random random = new Random(271727);
        int[] sizes = {1, 2, 3, 4, 5, 6, 8, 15, 16, 17, 31, 32, 64, 127, 256, 257};
        for (int size : sizes) {
            double[] firstColumn = random.doubles(size, -10, 10).toArray();
            CirculantMatrix matrix = CirculantMatrix.ofFirstColumn(firstColumn);
            assertEquals(size, matrix.size());
            for (int sample = 0; sample < 4; sample++) {
                double[] vector = random.doubles(size, -10, 10).toArray();
                double[] expected = new double[size];
                for (int row = 0; row < size; row++) {
                    for (int column = 0; column < size; column++) {
                        expected[row] += firstColumn[Math.floorMod(row - column, size)] * vector[column];
                    }
                }
                assertArrayEquals(expected, matrix.multiply(vector), TOLERANCE, "size " + size);
            }
        }
    }

    @Test
    void matrixAndInputsAreIndependentOfTheReturnedArray() {
        double[] firstColumn = {1, 2, 4, 8};
        double[] vector = {1, 0, 0, 0};
        CirculantMatrix matrix = CirculantMatrix.ofFirstColumn(firstColumn);
        firstColumn[0] = 99;

        double[] result = matrix.multiply(vector);
        assertArrayEquals(new double[]{1, 2, 4, 8}, result, TOLERANCE);
        assertArrayEquals(new double[]{1, 0, 0, 0}, vector, 0.0);

        result[0] = -10;
        assertArrayEquals(new double[]{1, 2, 4, 8}, matrix.multiply(vector), TOLERANCE);
    }

    @Test
    void rejectsInvalidDimensionsAndNullArrays() {
        assertThrows(IllegalArgumentException.class, () -> CirculantMatrix.ofFirstColumn(new double[0]));
        assertThrows(NullPointerException.class, () -> CirculantMatrix.ofFirstColumn(null));
        CirculantMatrix matrix = CirculantMatrix.ofFirstColumn(new double[]{1, 2});
        assertThrows(IllegalArgumentException.class, () -> matrix.multiply(new double[]{1}));
        assertThrows(NullPointerException.class, () -> matrix.multiply(null));
    }
}
