package vector;

import stock.StockOuterClass.Stock;
import java.io.*;
import java.util.*;

/**
 * Benchmarks Graal JIT warmup by running vector operations on stock data multiple times.
 */
public class GraalWarmupBenchmark {

    static final String BIN_FILE = "stock_data.bin";
    static final int ITERATIONS = 200;

    /**
     * Reads a variable-length integer from the data input stream.
     *
     * @param dis the data input stream
     * @return the integer value or -1 on EOF/error
     */
    private static int readVarint(DataInputStream dis) {
        int result = 0, shift = 0;
        try {
            while (true) {
                int b = dis.read();
                if (b == -1) return -1;
                result |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) break;
                shift += 7;
            }
        } catch (IOException e) { return -1; }
        return result;
    }

    /**
     * Main method to load binary data and run benchmark iterations.
     *
     * @param args command line arguments (unused)
     * @throws Exception if an error occurs
     */
    public static void main(String[] args) throws Exception {

        // Load all data once into memory
        Map<String, List<Double>> data = new HashMap<>();
        FileInputStream fis = new FileInputStream(BIN_FILE);
        BufferedInputStream bis = new BufferedInputStream(fis, 1024 * 1024);
        DataInputStream dis = new DataInputStream(bis);
        while (true) {
            int length = readVarint(dis);
            if (length < 0) break;
            byte[] buf = new byte[length];
            try { dis.readFully(buf); } catch (EOFException e) { break; }
            Stock stock = Stock.parseFrom(buf);
            data.computeIfAbsent(stock.getSymbol(), k -> new ArrayList<>())
                .add(stock.getPrice());
        }
        dis.close();

        // Convert to primitive arrays once
        Map<String, double[]> priceArrays = new HashMap<>();
        for (Map.Entry<String, List<Double>> e : data.entrySet()) {
            List<Double> list = e.getValue();
            double[] arr = new double[list.size()];
            for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
            priceArrays.put(e.getKey(), arr);
        }

        System.out.println("Loaded " + data.size() + " symbols. Running " + ITERATIONS + " iterations...\n");

        // Run iterations simulating long-running service
        for (int iter = 0; iter < ITERATIONS; iter++) {

            long start = System.nanoTime();

            for (Map.Entry<String, double[]> e : priceArrays.entrySet()) {
                double[] prices = e.getValue();
                double min  = VectorSum.vectorMin(prices);
                double max  = VectorSum.vectorMax(prices);
                double[] ms = VectorSum.vectorMeanStd(prices);
            }

            long end = System.nanoTime();
            double wallMs = (end - start) / 1_000_000.0;
            System.out.printf("Iteration %3d : %.2f ms%n", iter + 1, wallMs);
        }

        System.out.println("\nDone! Notice how time drops after first few iterations.");
    }
}
