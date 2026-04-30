package vector;

import com.google.protobuf.CodedInputStream;
import stock.StockOuterClass.Stock;

import java.io.*;
import java.util.*;
import java.lang.management.ThreadMXBean;
import java.lang.management.ManagementFactory;

/**
 * Loads stock data from a binary protobuf file and computes statistics using SIMD vector operations.
 */
public class VectorFromBin {

    /**
     * Loads prices grouped by stock symbol from a binary protobuf file.
     *
     * @param filePath the path to the binary file
     * @return map of symbol to list of prices
     * @throws Exception if loading fails
     */
    public static Map<String, List<Double>> loadPricesByStock(String filePath) throws Exception {

        Map<String, List<Double>> map = new HashMap<>();

        FileInputStream fis = new FileInputStream(filePath);
        BufferedInputStream bis = new BufferedInputStream(fis, 1024 * 1024);           // Use large buffer for efficient I/O
        DataInputStream dis = new DataInputStream(bis);

        while (true) {
            
            int length = readVarint(dis);                                   // Read size of next record
            if (length < 0) break; // EOF

            byte[] buf = new byte[length];
            try {
                dis.readFully(buf);
            } catch (EOFException e) {
                break;
            }

            // Decode protobuf message into Stock object
            Stock stock = Stock.parseFrom(buf);

            map.computeIfAbsent(stock.getSymbol(), k -> new ArrayList<>())
               .add(stock.getPrice());
        }

        dis.close();
        return map;
    }

    /**
     * Reads a variable-length integer from the data input stream.
     *
     * @param dis the data input stream
     * @return the integer value or -1 on EOF/error
     */
    private static int readVarint(DataInputStream dis) {
        int result = 0;
        int shift = 0;

        try {
            while (true) {
                int b = dis.read();
                if (b == -1) return -1; // EOF

                result |= (b & 0x7F) << shift;

                if ((b & 0x80) == 0) break;

                shift += 7;
            }
        } catch (IOException e) {
            return -1;
        }

        return result;
    }

    /**
     * Main method to load binary data and compute statistics for each stock.
     *
     * @param args command line arguments (unused)
     * @throws Exception if an error occurs
     */
    public static void main(String[] args) throws Exception {

        String path = "stock_data.bin";

        System.out.println("Loading binary protobuf file: " + path);
        Map<String, List<Double>> data = loadPricesByStock(path);
        System.out.println("Total stocks loaded: " + data.size());

        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long startWall = System.nanoTime();
        long startCpu  = bean.getCurrentThreadCpuTime();

        int count = 0;

        for (String symbol : data.keySet()) {

            List<Double> list = data.get(symbol);

            // Convert to primitive array for SIMD
            double[] prices = new double[list.size()];
            for (int i = 0; i < list.size(); i++) {
                prices[i] = list.get(i);
            }

            // Compute statistics using SIMD
            double min  = VectorSum.vectorMin(prices);
            double max  = VectorSum.vectorMax(prices);
            double[] ms = VectorSum.vectorMeanStd(prices);
            double mean = ms[0];
            double std  = ms[1];

            System.out.printf(
                "%-10s  count=%-6d  min=%-10.4f  max=%-10.4f  mean=%-10.4f  std=%-10.4f%n",
                symbol, list.size(), min, max, mean, std
            );

            count++;
        }

        long endWall = System.nanoTime();
        long endCpu  = bean.getCurrentThreadCpuTime();

        double wallMs = (endWall - startWall) / 1_000_000.0;
        double cpuMs  = (endCpu  - startCpu)  / 1_000_000.0;

        System.out.println("\n--- Timing Results ---");
        System.out.printf("Total stocks processed : %d%n", count);
        System.out.printf("Wall Time              : %.2f ms%n", wallMs);
        System.out.printf("CPU Time               : %.2f ms%n", cpuMs);
        System.out.printf("CPU Efficiency         : %.2f%%%n", (cpuMs / wallMs) * 100);
    }
}