package benchmark;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Generates synthetic stock data and writes it to a CSV file for benchmarking purposes.
 */
public class GenerateStockData {

    /**
     * Main method that generates stock data for multiple symbols over a time period.
     *
     * @param args command line arguments (unused)
     */
    public static void main(String[] args) {

        int numStocks = 100;

        String[] symbols = new String[numStocks];
        double[] basePrices = new double[numStocks];

        Random random = new Random();

        // Create stock symbols and base prices
        for (int i = 0; i < numStocks; i++) {
            symbols[i] = "STOCK" + (i + 1);
            basePrices[i] = 100 + random.nextDouble() * 900; // Generate random base price between 100 and 1000
        }

        // Start and end timestamps
        LocalDateTime start = LocalDateTime.of(2026, 3, 11, 9, 15, 0);
        LocalDateTime end = LocalDateTime.of(2026, 3, 11, 15, 30, 0);

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        try (FileWriter writer = new FileWriter("stock_data.csv")) {

            // CSV Header
            writer.write("symbol,timestamp,price\n");

            LocalDateTime current = start;

            while (!current.isAfter(end)) {

                for (int i = 0; i < numStocks; i++) {

                    double fluctuation = random.nextGaussian(); // Generate Gaussian fluctuation
                    double price = basePrices[i] + fluctuation;

                    writer.write(
                            symbols[i] + "," +
                            current.format(formatter) + "," +
                            price + "\n"
                    );
                }

                current = current.plusSeconds(1);
            }

            System.out.println("CSV generated successfully: stock_data.csv");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}