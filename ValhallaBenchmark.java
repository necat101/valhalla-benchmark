/**
 * Valhalla-Style Benchmark
 * 
 * Demonstrates Project Valhalla concepts:
 * - Value Objects vs Identity Objects
 * - Memory layout optimizations
 * - Heap flattening
 * 
 * Based on: https://openjdk.org/projects/valhalla/
 * HN Discussion: https://news.ycombinator.com/item?id=48595511
 * 
 * This benchmark simulates Valhalla-style optimizations using current Java features
 * to demonstrate the performance benefits of value-based data layouts.
 */

import java.util.Random;

public class ValhallaBenchmark {
    
    // Traditional approach: Objects with identity
    // Each Point is a separate heap allocation with object header
    static class PointIdentity {
        final int x;
        final int y;
        
        PointIdentity(int x, int y) {
            this.x = x;
            this.y = y;
        }
        
        double distance(PointIdentity other) {
            int dx = this.x - other.x;
            int dy = this.y - other.y;
            return Math.sqrt(dx * dx + dy * dy);
        }
    }
    
    // Value-based approach: Simulating Valhalla value objects
    // Using record (immutable, no identity, can be flattened by JVM)
    static record PointValue(int x, int y) {
        double distance(PointValue other) {
            int dx = this.x - other.x;
            int dy = this.y - other.y;
            return Math.sqrt(dx * dx + dy * dy);
        }
    }
    
    // Simulated "flattened" storage - what Valhalla enables
    // Instead of Point[], we use parallel primitive arrays
    // This mimics heap flattening: values stored contiguously, no object headers
    static class FlattenedPoints {
        final int[] x;
        final int[] y;
        
        FlattenedPoints(int size) {
            this.x = new int[size];
            this.y = new int[size];
        }
        
        void set(int index, int xVal, int yVal) {
            x[index] = xVal;
            y[index] = yVal;
        }
        
        double distance(int i, int j) {
            int dx = x[i] - x[j];
            int dy = y[i] - y[j];
            return Math.sqrt(dx * dx + dy * dy);
        }
    }
    
    private static final int WARMUP_ITERATIONS = 100_000;
    private static final int TEST_SIZE = 1_000_000;
    private static final int BENCHMARK_ITERATIONS = 10;
    
    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("Project Valhalla Benchmark Simulation");
        System.out.println("Demonstrating Value Objects vs Identity Objects");
        System.out.println("=".repeat(70));
        System.out.println();
        
        System.out.println("Based on OpenJDK Project Valhalla:");
        System.out.println("https://openjdk.org/projects/valhalla/");
        System.out.println();
        System.out.println("Key Concept: Value objects lack identity and can be");
        System.out.println("stored inline (flattened) in arrays, eliminating object");
        System.out.println("headers and pointer indirection.");
        System.out.println();
        
        // Warmup
        System.out.println("Warming up JVM...");
        warmup();
        System.out.println("Warmup complete.\n");
        
        // Run benchmarks
        benchmarkIdentityObjects();
        System.out.println();
        benchmarkValueObjects();
        System.out.println();
        benchmarkFlattenedStorage();
        System.out.println();
        
        // Memory layout comparison
        printMemoryLayoutInfo();
    }
    
    private static void warmup() {
        Random rand = new Random(42);
        PointIdentity[] points = new PointIdentity[1000];
        for (int i = 0; i < points.length; i++) {
            points[i] = new PointIdentity(rand.nextInt(), rand.nextInt());
        }
        
        double sum = 0;
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            int idx1 = rand.nextInt(points.length);
            int idx2 = rand.nextInt(points.length);
            sum += points[idx1].distance(points[idx2]);
        }
        // Prevent optimization
        if (sum == 0) System.out.println("Warmup");
    }
    
    private static void benchmarkIdentityObjects() {
        System.out.println("-".repeat(70));
        System.out.println("TEST 1: Traditional Identity Objects");
        System.out.println("PointIdentity[] - Each element is an object reference");
        System.out.println("-".repeat(70));
        
        Random rand = new Random(42);
        PointIdentity[] points = new PointIdentity[TEST_SIZE];
        
        // Allocate objects
        long allocStart = System.nanoTime();
        for (int i = 0; i < TEST_SIZE; i++) {
            points[i] = new PointIdentity(rand.nextInt(1000), rand.nextInt(1000));
        }
        long allocTime = System.nanoTime() - allocStart;
        
        // Benchmark access pattern
        long totalTime = 0;
        double result = 0;
        
        for (int iter = 0; iter < BENCHMARK_ITERATIONS; iter++) {
            long start = System.nanoTime();
            double sum = 0;
            for (int i = 0; i < TEST_SIZE - 1; i++) {
                sum += points[i].distance(points[i + 1]);
            }
            long elapsed = System.nanoTime() - start;
            totalTime += elapsed;
            result = sum;
        }
        
        double avgTimeMs = (totalTime / BENCHMARK_ITERATIONS) / 1_000_000.0;
        
        System.out.printf("Array size:          %,d elements%n", TEST_SIZE);
        System.out.printf("Allocation time:     %.2f ms%n", allocTime / 1_000_000.0);
        System.out.printf("Avg query time:      %.2f ms%n", avgTimeMs);
        System.out.printf("Result checksum:     %.2f%n", result);
        System.out.println();
        System.out.println("Memory layout:");
        System.out.println("  [ref][ref][ref]... → heap objects");
        System.out.println("   ↓    ↓    ↓");
        System.out.println("  [Point][Point][Point] (scattered in heap)");
        System.out.println("  Each Point: [header][x][y] ~24 bytes");
        System.out.println("  Total: ~24MB + array overhead + pointer chasing");
    }
    
    private static void benchmarkValueObjects() {
        System.out.println("-".repeat(70));
        System.out.println("TEST 2: Value Objects (Records - Simulating Valhalla)");
        System.out.println("PointValue[] - Records are immutable, no identity");
        System.out.println("-".repeat(70));
        
        Random rand = new Random(42);
        PointValue[] points = new PointValue[TEST_SIZE];
        
        // Allocate objects
        long allocStart = System.nanoTime();
        for (int i = 0; i < TEST_SIZE; i++) {
            points[i] = new PointValue(rand.nextInt(1000), rand.nextInt(1000));
        }
        long allocTime = System.nanoTime() - allocStart;
        
        // Benchmark access pattern
        long totalTime = 0;
        double result = 0;
        
        for (int iter = 0; iter < BENCHMARK_ITERATIONS; iter++) {
            long start = System.nanoTime();
            double sum = 0;
            for (int i = 0; i < TEST_SIZE - 1; i++) {
                sum += points[i].distance(points[i + 1]);
            }
            long elapsed = System.nanoTime() - start;
            totalTime += elapsed;
            result = sum;
        }
        
        double avgTimeMs = (totalTime / BENCHMARK_ITERATIONS) / 1_000_000.0;
        
        System.out.printf("Array size:          %,d elements%n", TEST_SIZE);
        System.out.printf("Allocation time:     %.2f ms%n", allocTime / 1_000_000.0);
        System.out.printf("Avg query time:      %.2f ms%n", avgTimeMs);
        System.out.printf("Result checksum:     %.2f%n", result);
        System.out.println();
        System.out.println("Memory layout (current JDK):");
        System.out.println("  [ref][ref][ref]... → heap objects");
        System.out.println("   ↓    ↓    ↓");
        System.out.println("  [PointValue][PointValue][PointValue]");
        System.out.println();
        System.out.println("With Valhalla (future):");
        System.out.println("  [x,y][x,y][x,y]... (flattened inline)");
        System.out.println("  No object headers, no references, dense layout");
        System.out.println("  ~8 bytes per element vs ~24 bytes");
    }
    
    private static void benchmarkFlattenedStorage() {
        System.out.println("-".repeat(70));
        System.out.println("TEST 3: Flattened Storage (Simulating Valhalla Heap Flattening)");
        System.out.println("Parallel int[] arrays - Values stored contiguously");
        System.out.println("-".repeat(70));
        
        Random rand = new Random(42);
        FlattenedPoints points = new FlattenedPoints(TEST_SIZE);
        
        // Allocate/initialize
        long allocStart = System.nanoTime();
        for (int i = 0; i < TEST_SIZE; i++) {
            points.set(i, rand.nextInt(1000), rand.nextInt(1000));
        }
        long allocTime = System.nanoTime() - allocStart;
        
        // Benchmark access pattern
        long totalTime = 0;
        double result = 0;
        
        for (int iter = 0; iter < BENCHMARK_ITERATIONS; iter++) {
            long start = System.nanoTime();
            double sum = 0;
            for (int i = 0; i < TEST_SIZE - 1; i++) {
                sum += points.distance(i, i + 1);
            }
            long elapsed = System.nanoTime() - start;
            totalTime += elapsed;
            result = sum;
        }
        
        double avgTimeMs = (totalTime / BENCHMARK_ITERATIONS) / 1_000_000.0;
        
        System.out.printf("Array size:          %,d elements%n", TEST_SIZE);
        System.out.printf("Allocation time:     %.2f ms%n", allocTime / 1_000_000.0);
        System.out.printf("Avg query time:      %.2f ms%n", avgTimeMs);
        System.out.printf("Result checksum:     %.2f%n", result);
        System.out.println();
        System.out.println("Memory layout (SIMULATES Valhalla flattening):");
        System.out.println("  x: [0][1][2][3]... (contiguous int array)");
        System.out.println("  y: [0][1][2][3]... (contiguous int array)");
        System.out.println("  Total: 8 bytes per point, cache-friendly");
        System.out.println("  No object headers, no indirection, excellent locality");
    }
    
    private static void printMemoryLayoutInfo() {
        System.out.println("=".repeat(70));
        System.out.println("MEMORY LAYOUT COMPARISON");
        System.out.println("=".repeat(70));
        System.out.println();
        System.out.println("Traditional Identity Objects:");
        System.out.println("  PointIdentity[] array:");
        System.out.println("    - Array of references (8 bytes each on 64-bit JVM)");
        System.out.println("    - Each PointIdentity object:");
        System.out.println("      * Object header: 12-16 bytes");
        System.out.println("      * int x: 4 bytes");
        System.out.println("      * int y: 4 bytes");
        System.out.println("      * Padding: 0-4 bytes");
        System.out.println("      * Total: ~24 bytes per object");
        System.out.println("    - Objects scattered across heap");
        System.out.println("    - Poor cache locality");
        System.out.println("    - Pointer chasing required");
        System.out.println();
        System.out.println("Valhalla Value Objects (Projected):");
        System.out.println("  PointValue[] array (flattened):");
        System.out.println("    - Values stored inline in array");
        System.out.println("    - No object headers");
        System.out.println("    - No references/pointers");
        System.out.println("    - Layout: [x][y][x][y][x][y]...");
        System.out.println("    - Total: 8 bytes per element");
        System.out.println("    - Contiguous memory, excellent cache locality");
        System.out.println("    - 3x memory reduction");
        System.out.println();
        System.out.println("Benefits of Valhalla:");
        System.out.println("  ✓ Reduced memory footprint (no headers, no padding)");
        System.out.println("  ✓ Better cache locality (dense, contiguous data)");
        System.out.println("  ✓ Eliminates pointer chasing");
        System.out.println("  ✓ Enables vectorization optimizations");
        System.out.println("  ✓ Reduces GC pressure");
        System.out.println();
        System.out.println("Use cases from Valhalla documentation:");
        System.out.println("  • Numerical computing (Complex numbers, vectors)");
        System.out.println("  • Data structures (ArrayList<int> without boxing)");
        System.out.println("  • Domain modeling (Money, Date, Point, etc.)");
        System.out.println("  • High-performance computing");
        System.out.println();
        System.out.println("Status: Targeting JDK 28 (JEP 401)");
        System.out.println("Early access builds: https://jdk.java.net/valhalla/");
        System.out.println("=".repeat(70));
    }
}