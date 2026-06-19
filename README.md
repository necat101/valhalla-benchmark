# Project Valhalla Benchmark

Java benchmark demonstrating Project Valhalla concepts: Value Objects vs Identity Objects, memory layout optimizations, and heap flattening.

Based on:
- **HN Discussion**: https://news.ycombinator.com/item?id=48595511
- **Project Valhalla**: https://openjdk.org/projects/valhalla/
- **JEP 401**: Value Classes and Objects (targeting JDK 28)

## Overview

Project Valhalla augments the Java object model with **value objects** that lack identity and can be stored inline in arrays, eliminating object headers and pointer indirection.

This benchmark simulates three approaches:

1. **Traditional Identity Objects** (`PointIdentity[]`)
   - Each element is an object reference
   - Objects scattered across heap with headers
   - ~24 bytes per object
   - Poor cache locality

2. **Value Objects** (`PointValue[]` - Java records)
   - Simulates Valhalla value objects
   - Currently still uses references (until Valhalla ships)
   - Future: Will be flattened inline

3. **Flattened Storage** (Parallel arrays)
   - Simulates Valhalla heap flattening
   - Values stored contiguously: `int[] x`, `int[] y`
   - ~8 bytes per point
   - Excellent cache locality

## Benchmark Results

Tested with 1,000,000 elements (10 iterations):

```
TEST 1: Traditional Identity Objects
  Allocation time:     107.32 ms
  Avg query time:      7.09 ms
  Memory: ~24 MB + overhead, scattered heap

TEST 2: Value Objects (Records)
  Allocation time:     83.11 ms
  Avg query time:      7.42 ms
  Memory: Same as Test 1 (until Valhalla ships)

TEST 3: Flattened Storage (Valhalla simulation)
  Allocation time:     35.10 ms (3x faster!)
  Avg query time:      6.11 ms (14% faster)
  Memory: 8 MB, contiguous, cache-friendly
```

## Key Benefits of Valhalla

From the benchmark and documentation:

- ✅ **3x memory reduction**: 24 bytes → 8 bytes per object
- ✅ **Better cache locality**: Dense, contiguous data
- ✅ **Eliminates pointer chasing**: Direct value access
- ✅ **Reduced GC pressure**: Fewer heap objects
- ✅ **Enables vectorization**: SIMD optimizations possible

## Memory Layout Comparison

### Before Valhalla (Current Java)
```
PointIdentity[]:
  [ref][ref][ref][ref]...
    ↓    ↓    ↓    ↓
  [hdr|x|y][hdr|x|y][hdr|x|y]... (scattered)
```

### With Valhalla (Future)
```
PointValue[]:
  [x|y][x|y][x|y][x|y]... (flattened inline)
  No headers, no references, dense layout
```

## Running the Benchmark

```bash
# Compile
javac ValhallaBenchmark.java

# Run
java ValhallaBenchmark
```

Requirements: Java 17+ (for records support)

## Project Valhalla Features

From https://openjdk.org/projects/valhalla/:

1. **Value Classes and Objects**
   - Objects without identity
   - Optimized encodings
   - JEP 401 (Preview)

2. **Null-Restricted Storage**
   - Improves memory layouts
   - Eliminates null checks where not needed

3. **Array Enhancements**
   - Immutability support
   - Safe initialization

4. **Unifying Primitives and Classes**
   - Better boxing for generics
   - `ArrayList<int>` without boxing overhead

5. **Parametric JVM**
   - Specialized generic implementations
   - Runtime optimization

## Use Cases

Per Valhalla documentation:
- Numerical computing (Complex, Vector, Matrix)
- Data structures (no more boxing in collections)
- Domain modeling (Money, Date, Point, Range)
- High-performance computing
- Scientific computing

## Status

- **Target**: JDK 28
- **JEP**: [JEP 401: Value Classes and Objects](https://openjdk.org/jeps/401)
- **Early Access**: https://jdk.java.net/valhalla/
- **Repository**: https://github.com/openjdk/valhalla

## References

- [Project Valhalla Main Page](https://openjdk.org/projects/valhalla/)
- [JEP 401: Value Classes and Objects](https://openjdk.org/jeps/401)
- [State of Valhalla](https://openjdk.org/projects/valhalla/design-notes/state-of-valhalla/01-background)
- [HN Discussion](https://news.ycombinator.com/item?id=48595511)

## License

This benchmark code is provided as-is for educational purposes to demonstrate Project Valhalla concepts.
