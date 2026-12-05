package academy.moodcover.benchmark;

import academy.moodcover.service.GenerationOptions;
import java.util.List;

/** Итоговые настройки генерации и результаты измерений для разных чисел потоков. */
public record BenchmarkReport(GenerationOptions options, List<BenchmarkResult> results) {
    public BenchmarkReport {
        if (options == null) {
            throw new IllegalArgumentException("Generation options must not be null");
        }

        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException("Benchmark results must not be null or empty");
        }

        results = List.copyOf(results);
    }
}
