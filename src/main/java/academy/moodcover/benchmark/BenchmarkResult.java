package academy.moodcover.benchmark;

import java.nio.file.Path;

/** Результат измерения для одного числа потоков. */
public record BenchmarkResult(int threads, long durationNanos, double speedup, Path pngPath) {
    private static final double NANOS_PER_MILLISECOND = 1_000_000.0;

    public BenchmarkResult {
        if (threads <= 0) {
            throw new IllegalArgumentException("Thread count must be positive");
        }

        if (durationNanos <= 0) {
            throw new IllegalArgumentException("Measured duration must be positive");
        }

        if (!Double.isFinite(speedup) || speedup <= 0) {
            throw new IllegalArgumentException("Speedup must be finite and positive");
        }

        if (pngPath == null) {
            throw new IllegalArgumentException("PNG path must not be null");
        }
    }

    /** Возвращает время измерения в миллисекундах. */
    public double durationMillis() {
        return (double) durationNanos / NANOS_PER_MILLISECOND;
    }
}
