
package vector;

import java.io.*;
import java.util.*;
import java.lang.management.ThreadMXBean;
import java.lang.management.ManagementFactory;

/**
 * Loads stock data from a CSV file and computes statistics using SIMD vector operations.
 */
public class VectorFromCSV {

    /**
     * Loads prices grouped by stock symbol from a CSV file.
     *
     * @param filePath the path to the CSV file
     * @return map of symbol to list of prices
     * @throws Exception if loading fails
     */
    public static Map<String, List<Double>> loadPricesByStock(String filePath) throws Exception {

        Map<String, List<Double>> map = new HashMap<>();

        // Read the CSV file
        BufferedReader br = new BufferedReader(new FileReader(filePath));       // Buffered reader for efficient reading
        String line;

        br.readLine(); 

        while ((line = br.readLine()) != null) {
            String[] parts = line.split(",");                   // Parse CSV line

            String symbol = parts[0];
            double price = Double.parseDouble(parts[2]);

            map.computeIfAbsent(symbol, k -> new ArrayList<>()).add(price);          // Group by stock symbol
        }

        br.close();
        return map;
    }

    /**
     * Main method to load CSV data and compute statistics for each stock.
     *
     * @param args command line arguments (unused)
     * @throws Exception if an error occurs
     */
    public static void main(String[] args) throws Exception {

        Map<String, List<Double>> data = loadPricesByStock("stock_data.csv");

        System.out.println("Total stocks: " + data.size());

        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long startWallTime = System.nanoTime();
        long startCpuTime = bean.getCurrentThreadCpuTime();

        int count = 0;

        for (String symbol : data.keySet()) {

            List<Double> list = data.get(symbol);

            // Convert to primitive array for SIMD
            double[] prices = new double[list.size()];
            for (int i = 0; i < list.size(); i++) {
                prices[i] = list.get(i);
            }
            

            // Compute statistics using SIMD for multiple values
            double sum = VectorSum.vectorSum(prices);
            double min = VectorSum.vectorMin(prices);
            double max = VectorSum.vectorMax(prices);

            double[] stats = VectorSum.vectorMeanStd(prices);
            double mean = stats[0];
            double std = stats[1];

            // print only first 3 stocks
            // if (count < 3) {
            //     System.out.println(symbol +
            //             " → Min: " + min +
            //             " Max: " + max +
            //             " Mean: " + mean +
            //             " Std: " + std);
            // }
            System.out.printf(
                "%-8s  Min: %-10.2f Max: %-10.2f Mean: %-10.2f Std: %-10.4f%n",
                symbol, min, max, mean, std
            );
            count++;
        }

        long endWallTime = System.nanoTime();
        long endCpuTime = bean.getCurrentThreadCpuTime();

        double wallTimeMs = (endWallTime - startWallTime) / 1_000_000.0;
        double cpuTimeMs = (endCpuTime - startCpuTime) / 1_000_000.0;

        System.out.println("\n--- Timing Results ---");
        System.out.println("Wall Time: " + String.format("%.2f", wallTimeMs) + " ms");
        System.out.println("CPU Time: " + String.format("%.2f", cpuTimeMs) + " ms");
        System.out.println("CPU Efficiency: " + String.format("%.2f%%", (cpuTimeMs / wallTimeMs) * 100));
    }
}