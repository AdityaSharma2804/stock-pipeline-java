package benchmark;

/**
 * Accumulates statistical data using Welford's online algorithm for computing mean and variance.
 */
public class WelfordAccumulator {
    private long   count = 0;
    private double min   = Double.MAX_VALUE;
    private double max   = Double.MIN_VALUE;
    private double mean  = 0.0;
    private double m2    = 0.0;

    /**
     * Updates the accumulator with a new value.
     *
     * @param value the new value to add
     */
    public void update(double value) {
        count++;
        if (value < min) min = value;
        if (value > max) max = value;
        double delta  = value - mean;
        mean         += delta / count;
        double delta2 = value - mean;
        m2           += delta * delta2;
    }

    /**
     * Returns the number of values added.
     *
     * @return the count
     */
    public long   count()  { return count; }

    /**
     * Returns the minimum value.
     *
     * @return the minimum or NaN if no values
     */
    public double min()    { return count == 0 ? Double.NaN : min; }

    /**
     * Returns the maximum value.
     *
     * @return the maximum or NaN if no values
     */
    public double max()    { return count == 0 ? Double.NaN : max; }

    /**
     * Returns the mean value.
     *
     * @return the mean or NaN if no values
     */
    public double mean()   { return count == 0 ? Double.NaN : mean; }

    /**
     * Returns the standard deviation.
     *
     * @return the standard deviation or NaN if fewer than 2 values
     */
    public double stdDev() {
        if (count < 2) return Double.NaN;
        return Math.sqrt(m2 / (count - 1));
    }

    /**
     * Merges another accumulator into this one.
     *
     * @param other the other accumulator to merge
     */
    public void merge(WelfordAccumulator other) {
        if (other.count == 0) return;
        long   combinedCount = this.count + other.count;
        double delta         = other.mean - this.mean;
        double newMean       = this.mean + delta * other.count / combinedCount;
        double newM2         = this.m2 + other.m2
                + delta * delta * this.count * other.count / combinedCount;
        this.count = combinedCount;
        this.mean  = newMean;
        this.m2    = newM2;
        this.min   = Math.min(this.min, other.min);
        this.max   = Math.max(this.max, other.max);
    }

    /**
     * Returns a string representation of the statistics.
     *
     * @return the string representation
     */
    @Override
    public String toString() {
        return String.format("n=%,d  min=%.4f  max=%.4f  mean=%.4f  std=%.4f",
                count, min(), max(), mean(), stdDev());
    }
}
