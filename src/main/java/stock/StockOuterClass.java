/*
 * Generated classes for Stock protobuf messages.
 *
 * Do not modify directly; this file is produced by protoc.
 */
package stock;

import com.google.protobuf.CodedInputStream;
import java.io.IOException;

/**
 * Generated class for Stock protobuf messages.
 */
public class StockOuterClass {

    /**
     * Represents a stock data record with symbol, price, and timestamp.
     */
    public static class Stock {
        private String symbol = "";
        private double price = 0.0;
        private long timestamp = 0L;

        /**
         * Gets the stock symbol.
         *
         * @return the symbol
         */
        public String getSymbol()    { return symbol; }

        /**
         * Gets the stock price.
         *
         * @return the price
         */
        public double getPrice()     { return price; }

        /**
         * Gets the timestamp.
         *
         * @return the timestamp
         */
        public long getTimestamp()   { return timestamp; }

        // Decode binary data into Stock object
        /**
         * Parses a Stock object from a byte array.
         *
         * @param data the byte array containing protobuf data
         * @return the parsed Stock object
         * @throws IOException if parsing fails
         */
        public static Stock parseFrom(byte[] data) throws IOException {
            Stock stock = new Stock();
            CodedInputStream input = CodedInputStream.newInstance(data);

            while (true) {
                int tag = input.readTag();              // Check which field is next
                if (tag == 0) break;

                switch (tag >> 3) {                     // Reading actual values
                    
                    case 1 -> stock.symbol    = input.readString();  // field 1: symbol
                    case 2 -> stock.price     = input.readDouble();  // field 2: price
                    case 3 -> stock.timestamp = input.readInt64();   // field 3: timestamp
                    default -> input.skipField(tag);
                }
            }
            return stock;
        }
    }
}