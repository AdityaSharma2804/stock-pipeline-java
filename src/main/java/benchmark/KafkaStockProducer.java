package benchmark;

import com.google.protobuf.CodedOutputStream;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.io.ByteArrayOutputStream;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Produces synthetic stock tick messages to a Kafka topic using protobuf encoding.
 */
public class KafkaStockProducer {

    static final int    SYMBOLS_COUNT       = 100;
    static final int    MESSAGES_PER_SYMBOL = 22_500;
    static final int    PUBLISH_RATE_HZ     = 5_000;  // 0 = unlimited
    static final String TOPIC               = "stock-ticks";
    static final String BOOTSTRAP_SERVERS   = "localhost:9092";

    /**
     * Main method to start the producer and send stock data messages.
     *
     * @param args command line arguments (unused)
     * @throws Exception if an error occurs during production
     */
    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,       BOOTSTRAP_SERVERS);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,    StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,  ByteArraySerializer.class.getName());
        props.put(ProducerConfig.LINGER_MS_CONFIG,               "5");
        props.put(ProducerConfig.BATCH_SIZE_CONFIG,              String.valueOf(64 * 1024));
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG,        "lz4");
        props.put(ProducerConfig.ACKS_CONFIG,                    "1");

        String[] symbols = new String[SYMBOLS_COUNT];
        for (int i = 0; i < SYMBOLS_COUNT; i++) symbols[i] = String.format("STOCK%03d", i);

        long totalMessages = (long) SYMBOLS_COUNT * MESSAGES_PER_SYMBOL;
        long intervalNanos = PUBLISH_RATE_HZ > 0 ? 1_000_000_000L / PUBLISH_RATE_HZ : 0;

        System.out.printf("Producer starting: %d symbols x %,d ticks = %,d total messages%n",
                SYMBOLS_COUNT, MESSAGES_PER_SYMBOL, totalMessages);
        System.out.printf("Target rate: %s%n",
                PUBLISH_RATE_HZ == 0 ? "UNLIMITED" : PUBLISH_RATE_HZ + " msg/sec");
        System.out.println("-".repeat(60));

        AtomicLong sent   = new AtomicLong(0);
        AtomicLong errors = new AtomicLong(0);
        Random     rng    = new Random(42);
        double[]   prices = new double[SYMBOLS_COUNT];
        for (int i = 0; i < SYMBOLS_COUNT; i++) prices[i] = 100.0 + rng.nextDouble() * 400.0;

        long wallStart = System.nanoTime();

        try (KafkaProducer<String, byte[]> producer = new KafkaProducer<>(props)) {
            long nextSendTime = System.nanoTime();

            for (int tick = 0; tick < MESSAGES_PER_SYMBOL; tick++) {
                long timestamp = System.currentTimeMillis();

                for (int s = 0; s < SYMBOLS_COUNT; s++) {
                    prices[s] += (rng.nextDouble() - 0.5) * 2.0;
                    if (prices[s] < 1.0) prices[s] = 1.0;

                    byte[] payload = encodeStock(symbols[s], prices[s], timestamp);
                    producer.send(new ProducerRecord<>(TOPIC, symbols[s], payload),
                            (metadata, ex) -> {
                                if (ex != null) errors.incrementAndGet();
                                else            sent.incrementAndGet();
                            });

                    if (intervalNanos > 0) {
                        nextSendTime += intervalNanos;
                        long now = System.nanoTime();
                        if (nextSendTime > now)
                            while (System.nanoTime() < nextSendTime) Thread.onSpinWait();
                    }
                }

                if (tick > 0 && tick % 1_000 == 0) {
                    long elapsed = (System.nanoTime() - wallStart) / 1_000_000;
                    long sentNow = sent.get();
                    double rate  = sentNow * 1000.0 / Math.max(elapsed, 1);
                    System.out.printf("  tick %6d / %d | sent %,d | rate %.0f msg/sec | errors %d%n",
                            tick, MESSAGES_PER_SYMBOL, sentNow, rate, errors.get());
                }
            }
            producer.flush();
        }

        long wallMs = (System.nanoTime() - wallStart) / 1_000_000;
        long finalSent = sent.get();
        System.out.println("-".repeat(60));
        System.out.printf("Done. Sent %,d messages in %,d ms (%.0f msg/sec) | errors: %d%n",
                finalSent, wallMs, finalSent * 1000.0 / wallMs, errors.get());
    }

    /**
     * Encodes a stock record into a protobuf byte array.
     *
     * @param symbol the stock symbol
     * @param price the stock price
     * @param timestamp the timestamp in milliseconds
     * @return the encoded byte array
     * @throws Exception if encoding fails
     */
    static byte[] encodeStock(String symbol, double price, long timestamp) throws Exception {
        int protoSize = 0;
        protoSize += 1 + CodedOutputStream.computeStringSizeNoTag(symbol);
        protoSize += 1 + 8;
        protoSize += 1 + CodedOutputStream.computeInt64SizeNoTag(timestamp);

        ByteArrayOutputStream baos = new ByteArrayOutputStream(protoSize + 4);
        CodedOutputStream cos = CodedOutputStream.newInstance(baos);
        cos.writeUInt32NoTag(protoSize);
        cos.writeString(1, symbol);
        cos.writeDouble(2, price);
        cos.writeInt64(3, timestamp);
        cos.flush();
        return baos.toByteArray();
    }
}
