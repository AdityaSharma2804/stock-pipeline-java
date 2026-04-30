package benchmark;

import com.google.protobuf.CodedInputStream;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Consumes stock tick messages from a Kafka topic and computes rolling statistics for each stock symbol.
 */
public class KafkaStockConsumer {

    static final String TOPIC              = "stock-ticks";
    static final String BOOTSTRAP_SERVERS  = "localhost:9092";
    static final String GROUP_ID           = "stock-stats-group";
    static final int    ROLLING_PRINT_EVERY = 500;
    static final long   PERIODIC_FLUSH_MS   = 2_000;
    static final int    POLL_TIMEOUT_MS     = 200;

    private final Map<String, WelfordAccumulator> accumulators    = new HashMap<>();
    private final Map<String, Long>               lastRollingPrint = new HashMap<>();
    private final AtomicLong totalMessages = new AtomicLong(0);
    private final AtomicLong decodeErrors  = new AtomicLong(0);
    private       long       wallStart;

    /**
     * Main method to start the Kafka stock consumer.
     *
     * @param args command line arguments (unused)
     */
    public static void main(String[] args) throws Exception {
        new KafkaStockConsumer().run();
    }

    /**
     * Runs the consumer loop, polling for messages and processing them.
     *
     * @throws Exception if an error occurs during consumption
     */
    void run() throws Exception {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,        BOOTSTRAP_SERVERS);
        props.put(ConsumerConfig.GROUP_ID_CONFIG,                 GROUP_ID);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,   StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,        "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,       "true");
        props.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG,          String.valueOf(64 * 1024));
        props.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG,        "100");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG,         "2000");

        System.out.println("Consumer starting...");
        System.out.printf("  Rolling report : every %,d messages per symbol%n", ROLLING_PRINT_EVERY);
        System.out.printf("  Periodic flush : every %,d ms%n", PERIODIC_FLUSH_MS);
        System.out.println("-".repeat(72));

        wallStart = System.currentTimeMillis();
        long lastPeriodicFlush = wallStart;

        Runtime.getRuntime().addShutdownHook(new Thread(this::printFinalSummary));

        try (KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(TOPIC));

            while (true) {
                ConsumerRecords<String, byte[]> records =
                        consumer.poll(Duration.ofMillis(POLL_TIMEOUT_MS));

                for (ConsumerRecord<String, byte[]> record : records) {
                    processRecord(record);
                }

                long now = System.currentTimeMillis();
                if (now - lastPeriodicFlush >= PERIODIC_FLUSH_MS) {
                    printPeriodicSnapshot(now);
                    lastPeriodicFlush = now;
                }
            }
        }
    }

    /**
     * Processes a single consumer record by decoding the payload and updating statistics.
     *
     * @param record the Kafka consumer record to process
     */
    private void processRecord(ConsumerRecord<String, byte[]> record) {
        try {
            StockRecord stock = decodeStock(record.value());
            if (stock == null) return;

            totalMessages.incrementAndGet();

            WelfordAccumulator acc = accumulators.computeIfAbsent(
                    stock.symbol(), k -> new WelfordAccumulator());
            acc.update(stock.price());

            long count     = acc.count();
            long lastPrint = lastRollingPrint.getOrDefault(stock.symbol(), 0L);
            if (count - lastPrint >= ROLLING_PRINT_EVERY) {
                printRolling(stock.symbol(), acc, count);
                lastRollingPrint.put(stock.symbol(), count);
            }
        } catch (Exception e) {
            decodeErrors.incrementAndGet();
        }
    }

    /**
     * Decodes a protobuf payload into a StockRecord.
     *
     * @param payload the byte array containing the protobuf message
     * @return the decoded StockRecord or null if invalid
     * @throws Exception if decoding fails
     */
    private StockRecord decodeStock(byte[] payload) throws Exception {
        if (payload == null || payload.length == 0) return null;

        CodedInputStream cis = CodedInputStream.newInstance(payload);
        int protoLen = cis.readRawVarint32();
        int oldLimit = cis.pushLimit(protoLen);

        String symbol    = null;
        double price     = 0.0;
        long   timestamp = 0L;

        while (!cis.isAtEnd()) {
            int tag      = cis.readTag();
            int fieldNum = tag >>> 3;
            switch (fieldNum) {
                case 1 -> symbol    = cis.readString();
                case 2 -> price     = cis.readDouble();
                case 3 -> timestamp = cis.readInt64();
                default -> cis.skipField(tag);
            }
        }
        cis.popLimit(oldLimit);

        if (symbol == null) return null;
        return new StockRecord(symbol, price, timestamp);
    }

    /**
     * Prints rolling statistics for a stock symbol.
     *
     * @param symbol the stock symbol
     * @param acc the accumulator with statistics
     * @param count the current count
     */
    private void printRolling(String symbol, WelfordAccumulator acc, long count) {
        System.out.printf("[ROLLING] %-12s  n=%,6d  min=%8.3f  max=%8.3f  mean=%8.3f  std=%7.4f%n",
                symbol, count, acc.min(), acc.max(), acc.mean(), acc.stdDev());
    }

    /**
     * Prints a periodic snapshot of all stock statistics.
     *
     * @param nowMs the current time in milliseconds
     */
    private void printPeriodicSnapshot(long nowMs) {
        long elapsedMs = nowMs - wallStart;
        long total     = totalMessages.get();
        double rate    = total * 1000.0 / Math.max(elapsedMs, 1);

        System.out.println();
        System.out.printf("== SNAPSHOT @ +%,dms | %,d msg | %.0f msg/sec | %d symbols | %d errors ==%n",
                elapsedMs, total, rate, accumulators.size(), decodeErrors.get());

        accumulators.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> {
                    WelfordAccumulator acc = e.getValue();
                    System.out.printf("  %-12s  n=%,6d  min=%8.3f  max=%8.3f  mean=%8.3f  std=%7.4f%n",
                            e.getKey(), acc.count(), acc.min(), acc.max(), acc.mean(), acc.stdDev());
                });
        System.out.println();
    }

    /**
     * Prints the final summary of consumption statistics.
     */
    private void printFinalSummary() {
        long total   = totalMessages.get();
        long elapsed = System.currentTimeMillis() - wallStart;
        System.out.println("\n" + "=".repeat(72));
        System.out.println("FINAL SUMMARY");
        System.out.printf("  Total messages : %,d%n", total);
        System.out.printf("  Wall time      : %,d ms%n", elapsed);
        System.out.printf("  Throughput     : %.0f msg/sec%n", total * 1000.0 / Math.max(elapsed, 1));
        System.out.printf("  Symbols seen   : %d%n", accumulators.size());
        System.out.printf("  Decode errors  : %d%n", decodeErrors.get());
        System.out.println("=".repeat(72));
    }

    /**
     * Holds decoded stock data from a protobuf message.
     */
    record StockRecord(String symbol, double price, long timestamp) {}
}
