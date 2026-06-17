# Stock Data Pipeline Benchmarks (Java)

A Java-based benchmark suite evaluating multiple approaches for high-performance financial data processing. The project compares traditional dataframe processing with modern SIMD-accelerated techniques using Java Vector API and Protocol Buffers.

## Overview

The project implements and benchmarks:

1. Tablesaw CSV Processing
2. Java Vector API on CSV
3. Java Vector API on Protobuf Binary
4. GraalVM Warmup Analysis
5. Kafka Streaming Pipeline

## Dataset

* Symbols: 100
* Records per Symbol: 22,500
* Total Records: 2,250,000
* CSV Size: ~100 MB
* Binary Size: ~58 MB

## Modules

### GenerateStockData

Generates synthetic stock market tick data for benchmarking.

### Tablesaw Benchmark

High-level dataframe implementation used as the baseline benchmark.

### Vector API Benchmark

SIMD-accelerated processing using Java's incubating Vector API.

### GraalVM Warmup Benchmark

Measures JVM warmup behavior and steady-state performance.

### Kafka Streaming

Real-time stock tick producer-consumer pipeline.

## Project Structure

```text
src/main/java/

benchmark/
├── GenerateStockData.java
├── TablesawBenchmark.java
├── KafkaStockProducer.java
├── KafkaStockConsumer.java
└── WelfordAccumulator.java

vector/
├── VectorSum.java
├── VectorFromCSV.java
├── VectorFromBin.java
└── GraalWarmupBenchmark.java

stock/
└── StockOuterClass.java
```

## Build

```bash
mvn clean package
```

## Run Vector API CSV Benchmark

```bash
java --add-modules jdk.incubator.vector \
     -cp target/classes \
     vector.VectorFromCSV
```

## Run GraalVM Warmup Benchmark

```bash
java --enable-preview \
     --add-modules jdk.incubator.vector \
     -cp target/classes:$(cat /tmp/cp.txt) \
     vector.GraalWarmupBenchmark
```

## Technologies

* Java 17
* Vector API
* Maven
* Tablesaw
* Apache Kafka
* Protocol Buffers
* GraalVM

## Statistics Computed

* Count
* Minimum Price
* Maximum Price
* Mean Price
* Standard Deviation

## Author

Aditya Sharma
Manipal University Jaipur
NSE Internship Project

