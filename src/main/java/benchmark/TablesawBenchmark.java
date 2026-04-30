package benchmark;

import tech.tablesaw.api.Table;
import tech.tablesaw.aggregate.AggregateFunctions;

/**
 * Benchmarks data processing using the Tablesaw library on stock price data.
 */
public class TablesawBenchmark {

    /**
     * Main method to load CSV data and compute statistics grouped by stock symbol.
     *
     * @param args command line arguments (unused)
     * @throws Exception if an error occurs during processing
     */
    public static void main(String[] args) throws Exception {

        long startTime = System.currentTimeMillis();

        // Load the CSV file
        Table table = Table.read().csv("stock_data.csv");

        System.out.println("Rows loaded: " + table.rowCount());

        // Group by symbol and compute statistics
        Table summary = table.summarize("price",
                AggregateFunctions.min,
                AggregateFunctions.max,
                AggregateFunctions.mean,
                AggregateFunctions.stdDev)
                .by("symbol");

        long endTime = System.currentTimeMillis();

        System.out.println("Total stocks processed: " + summary.rowCount());

        // Print first few rows
        // System.out.println(summary.first(10));

        // System.out.println(summary); // print summary for all stocks
        System.out.println(summary.printAll()); // print all stock summaries
        // System.out.println(summary.last(10)); // print last 10 stocks
        // System.out.println(summary.where(summary.stringColumn("symbol").isEqualTo("STOCK25"))); // filter by symbol

        // Execution time calculation
        System.out.println("Processing Time: " + (endTime - startTime) + " ms");

    }
}