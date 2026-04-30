package vector;

import jdk.incubator.vector.*;

/**
 * Provides SIMD vector operations for computing statistical aggregates on arrays.
 */
public class VectorSum {

    /**
     * Computes the sum of an array using SIMD vector operations.
     *
     * @param prices the array of prices
     * @return the sum
     */
    public static double vectorSum(double[] prices) {
        VectorSpecies<Double> species = DoubleVector.SPECIES_PREFERRED;
        DoubleVector sumVector = DoubleVector.zero(species);                    // Process multiple elements at once

        int i = 0;
        int length = prices.length;

        for (; i <= length - species.length(); i += species.length()) {
            DoubleVector vec = DoubleVector.fromArray(species, prices, i);
            sumVector = sumVector.add(vec);
        }

        double sum = sumVector.reduceLanes(VectorOperators.ADD);

        for (; i < length; i++) {
            sum += prices[i];
        }

        return sum;
    }

    /**
     * Computes the minimum of an array using SIMD vector operations.
     *
     * @param prices the array of prices
     * @return the minimum
     */
    public static double vectorMin(double[] prices) {
        VectorSpecies<Double> species = DoubleVector.SPECIES_PREFERRED;
        DoubleVector minVector = DoubleVector.broadcast(species, Double.MAX_VALUE);

        int i = 0;
        int length = prices.length;

        for (; i <= length - species.length(); i += species.length()) {
            DoubleVector vec = DoubleVector.fromArray(species, prices, i);
            minVector = minVector.min(vec);
        }

        double min = minVector.reduceLanes(VectorOperators.MIN);

        for (; i < length; i++) {
            if (prices[i] < min) {
                min = prices[i];
            }
        }

        return min;
    }

    /**
     * Computes the maximum of an array using SIMD vector operations.
     *
     * @param prices the array of prices
     * @return the maximum
     */
    public static double vectorMax(double[] prices) {
        VectorSpecies<Double> species = DoubleVector.SPECIES_PREFERRED;
        DoubleVector maxVector = DoubleVector.broadcast(species, -Double.MAX_VALUE);

        int i = 0;
        int length = prices.length;

        for (; i <= length - species.length(); i += species.length()) {
            DoubleVector vec = DoubleVector.fromArray(species, prices, i);
            maxVector = maxVector.max(vec);
        }

        double max = maxVector.reduceLanes(VectorOperators.MAX);

        for (; i < length; i++) {
            if (prices[i] > max) {
                max = prices[i];
            }
        }

        return max;
    }
    /**
     * Computes mean and standard deviation using SIMD vector operations.
     *
     * @param prices the array of prices
     * @return array with [mean, stdDev]
     */
    public static double[] vectorMeanStd(double[] prices) {

        VectorSpecies<Double> species = DoubleVector.SPECIES_PREFERRED;

        int length = prices.length;

        // Mean
        double sum = vectorSum(prices);
        double mean = sum / length;

        // Variance
        DoubleVector varianceVec = DoubleVector.zero(species);
        DoubleVector meanVec = DoubleVector.broadcast(species, mean);

        int i = 0;

        for (; i <= length - species.length(); i += species.length()) {
            DoubleVector vec = DoubleVector.fromArray(species, prices, i);

            DoubleVector diff = vec.sub(meanVec);
            DoubleVector squared = diff.mul(diff);

            varianceVec = varianceVec.add(squared);
        }

        double varianceSum = varianceVec.reduceLanes(VectorOperators.ADD);

        for (; i < length; i++) {
            double diff = prices[i] - mean;
            varianceSum += diff * diff;
        }

        double variance = varianceSum / length;
        double stdDev = Math.sqrt(variance);

        return new double[]{mean, stdDev};
    }
}