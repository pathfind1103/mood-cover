package academy.moodcover.service;

import academy.moodcover.benchmark.BenchmarkReport;
import academy.moodcover.benchmark.BenchmarkResult;
import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.output.BenchmarkReportWriter;
import academy.moodcover.output.PngWriter;
import academy.moodcover.render.ParallelFlameRenderer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Сравнивает время рендеринга для разных чисел потоков. После предварительных запусков выполняет три измерения и
 * выбирает медиану.
 */
public class BenchmarkService {
    private static final Logger LOG = LoggerFactory.getLogger(BenchmarkService.class);

    private static final int MEASUREMENT_RUNS = 3;

    private final JsonConfigLoader configLoader;
    private final ConfigResolver configResolver;
    private final ParallelFlameRenderer renderer;
    private final PngWriter pngWriter;
    private final BenchmarkReportWriter reportWriter;

    public BenchmarkService(
            JsonConfigLoader configLoader,
            ConfigResolver configResolver,
            ParallelFlameRenderer renderer,
            PngWriter pngWriter,
            BenchmarkReportWriter reportWriter) {
        if (configLoader == null) {
            throw new IllegalArgumentException("Config loader must not be null");
        }

        if (configResolver == null) {
            throw new IllegalArgumentException("Config resolver must not be null");
        }

        if (renderer == null) {
            throw new IllegalArgumentException("Parallel flame renderer must not be null");
        }

        if (pngWriter == null) {
            throw new IllegalArgumentException("PNG writer must not be null");
        }

        if (reportWriter == null) {
            throw new IllegalArgumentException("Benchmark report writer must not be null");
        }

        this.configLoader = configLoader;
        this.configResolver = configResolver;
        this.renderer = renderer;
        this.pngWriter = pngWriter;
        this.reportWriter = reportWriter;
    }

    /** Выполняет benchmark и возвращает абсолютный путь к сохранённому отчёту. */
    public Path run(
            ConfigOverrides cliOverrides, @Nullable Path configPath, List<Integer> threadCounts, Path outputPath)
            throws IOException {
        if (cliOverrides == null) {
            throw new IllegalArgumentException("CLI overrides must not be null");
        }

        List<Integer> counts = normalizeThreadCounts(threadCounts);

        reportWriter.validateOutputPath(outputPath);

        Path reportPath = outputPath.toAbsolutePath().normalize();
        List<Path> pngPaths = createPngPaths(reportPath, counts);

        @Nullable ConfigOverrides jsonOverrides = configPath == null ? null : configLoader.load(configPath);

        ConfigOverrides benchmarkOverrides = createBenchmarkOverrides(cliOverrides, pngPaths.getFirst());

        GenerationOptions options = configResolver.resolve(benchmarkOverrides, jsonOverrides);

        warmUp(options, counts);

        long[][] durations = measure(options, counts, pngPaths);
        List<BenchmarkResult> results = createResults(counts, pngPaths, durations);

        reportWriter.write(new BenchmarkReport(options, results), reportPath);

        LOG.info("Benchmark report saved to {}", reportPath);

        return reportPath;
    }

    private List<Integer> normalizeThreadCounts(List<Integer> threadCounts) {
        if (threadCounts == null) {
            throw new IllegalArgumentException("Thread counts must not be null");
        }

        if (threadCounts.isEmpty()) {
            throw new UserInputException("Benchmark thread counts must not be empty");
        }

        TreeSet<Integer> normalized = new TreeSet<>();
        normalized.add(1);

        for (Integer threads : threadCounts) {
            if (threads == null || threads <= 0) {
                throw new UserInputException("Benchmark thread counts must be positive");
            }

            normalized.add(threads);
        }

        return List.copyOf(normalized);
    }

    private List<Path> createPngPaths(Path reportPath, List<Integer> threadCounts) {
        String fileName = Objects.requireNonNull(reportPath.getFileName()).toString();
        String baseName = fileName.substring(0, fileName.length() - ".md".length());

        List<Path> paths = new ArrayList<>();

        for (int threads : threadCounts) {
            Path pngPath = reportPath.resolveSibling(baseName + "-" + threads + ".png");

            pngWriter.validateOutputPath(pngPath);
            paths.add(pngPath);
        }

        return List.copyOf(paths);
    }

    private ConfigOverrides createBenchmarkOverrides(ConfigOverrides cli, Path pngPath) {
        return new ConfigOverrides(
                cli.width(),
                cli.height(),
                cli.iterations(),
                pngPath,
                1,
                cli.seed(),
                cli.preset(),
                cli.palette(),
                cli.functions(),
                cli.affineParams());
    }

    private void warmUp(GenerationOptions options, List<Integer> threadCounts) {
        for (int threads : threadCounts) {
            LOG.info("Benchmark warmup: {} thread(s)", threads);

            BufferedImage image = renderer.render(options.renderConfig(), options.seed(), threads, false);

            image.flush();
        }
    }

    private long[][] measure(GenerationOptions options, List<Integer> threadCounts, List<Path> pngPaths)
            throws IOException {
        long[][] durations = new long[threadCounts.size()][MEASUREMENT_RUNS];

        for (int run = 0; run < MEASUREMENT_RUNS; run++) {
            for (int index = 0; index < threadCounts.size(); index++) {
                int threads = threadCounts.get(index);

                LOG.info("Benchmark measurement: {} thread(s), run {}/{}", threads, run + 1, MEASUREMENT_RUNS);

                durations[index][run] = measureOnce(options, threads, pngPaths.get(index), run == MEASUREMENT_RUNS - 1);
            }
        }

        return durations;
    }

    private long measureOnce(GenerationOptions options, int threads, Path pngPath, boolean saveImage)
            throws IOException {
        long started = System.nanoTime();

        BufferedImage image = renderer.render(options.renderConfig(), options.seed(), threads, false);

        long duration = System.nanoTime() - started;

        try {
            if (duration <= 0) {
                throw new IllegalStateException("Measured rendering duration must be positive");
            }

            if (saveImage) {
                pngWriter.write(image, pngPath);
            }

            return duration;
        } finally {
            image.flush();
        }
    }

    private List<BenchmarkResult> createResults(List<Integer> threadCounts, List<Path> pngPaths, long[][] durations) {
        List<BenchmarkResult> results = new ArrayList<>();
        long baseline = median(durations[0]);

        for (int index = 0; index < threadCounts.size(); index++) {
            long duration = median(durations[index]);
            double speedup = (double) baseline / (double) duration;

            BenchmarkResult result =
                    new BenchmarkResult(threadCounts.get(index), duration, speedup, pngPaths.get(index));

            results.add(result);

            LOG.info(
                    "Benchmark result: {} thread(s), {} ms, speedup {}",
                    result.threads(),
                    result.durationMillis(),
                    result.speedup());
        }

        return results;
    }

    private long median(long[] values) {
        Arrays.sort(values);

        return values[values.length / 2];
    }
}
