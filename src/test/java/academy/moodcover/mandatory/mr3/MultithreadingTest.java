package academy.moodcover.mandatory.mr3;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.cli.BenchmarkCommand;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.config.RenderConfig;
import academy.moodcover.output.BenchmarkReportWriter;
import academy.moodcover.output.PngWriter;
import academy.moodcover.palette.PaletteType;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.render.ImageConverter;
import academy.moodcover.render.ParallelFlameRenderer;
import academy.moodcover.service.BenchmarkService;
import academy.moodcover.transform.AffineTransform;
import academy.moodcover.transform.FlameTransform;
import academy.moodcover.transform.variation.JuliaVariation;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;

/** Обязательные тесты: многопоточность и benchmark. */
@DisplayName("MR3. Многопоточность и benchmark")
@Timeout(30)
class MultithreadingTest {
    @TempDir
    Path tempDir;

    private final ParallelFlameRenderer renderer = createRenderer();

    @ParameterizedTest
    @ValueSource(ints = {2, 4})
    @DisplayName("Рендер на {0} потоках завершается успешно и даёт непустое изображение")
    void multithreadedRenderProducesNonEmptyImage(int threads) {
        RenderConfig config = createConfig(20_003);

        BufferedImage image = renderer.render(config, 5, threads, false);

        assertNotNull(image);
        assertEquals(config.width(), image.getWidth());
        assertEquals(config.height(), image.getHeight());
        assertTrue(hasColoredPixels(image), "Image must contain colored pixels");
    }

    @Test
    @DisplayName("Многопоточный рендер не приводит к исключениям конкурентного доступа")
    void noConcurrencyExceptions() throws InterruptedException, ExecutionException {
        RenderConfig config = createConfig(20_003);

        List<Callable<BufferedImage>> tasks = List.of(
                () -> renderer.render(config, 5, 4, false),
                () -> renderer.render(config, 6, 4, false),
                () -> renderer.render(config, 7, 4, false));

        try (var executor = Executors.newFixedThreadPool(3)) {
            for (var future : executor.invokeAll(tasks)) {
                BufferedImage image = future.get();

                assertNotNull(image);
                assertEquals(config.width(), image.getWidth());
                assertEquals(config.height(), image.getHeight());
                assertTrue(hasColoredPixels(image), "Image must contain colored pixels");
            }
        }
    }

    @Test
    @DisplayName("Одинаковые конфиг, seed и число потоков дают одинаковый результат")
    void resultIsReproducibleForFixedThreadCount() {
        RenderConfig config = createConfig(20_003);

        for (int threads : new int[] {1, 2, 4, 8}) {
            int[] expected = pixelsOf(renderer.render(config, 5, threads, false));

            for (int repetition = 0; repetition < 3; repetition++) {
                BufferedImage actual = renderer.render(config, 5, threads, false);

                assertArrayEquals(expected, pixelsOf(actual), "Result must be reproducible for threads=" + threads);
            }
        }
    }

    @Test
    @DisplayName("Benchmark-отчёт содержит строки для 1, 2, 4 и 8 потоков со временем и speedup")
    void benchmarkReportHasAllThreadCounts() throws IOException {
        Path configPath = tempDir.resolve("config.json");
        Path reportPath = tempDir.resolve("benchmark.md");

        Files.writeString(configPath, """
                {
                  "width": 96,
                  "height": 64,
                  "iterations": 20000,
                  "seed": 17,
                  "preset": "party"
                }
                """);

        BenchmarkService service = new BenchmarkService(
                new JsonConfigLoader(new ObjectMapper()),
                new ConfigResolver(),
                renderer,
                new PngWriter(),
                new BenchmarkReportWriter());

        CommandLine command = new CommandLine(new BenchmarkCommand(service));
        StringWriter capturedOutput = new StringWriter();

        try (PrintWriter output = new PrintWriter(capturedOutput)) {
            command.setOut(output);
            command.setErr(output);

            int exitCode = command.execute(
                    "--config", configPath.toString(),
                    "--threads", "1,2,4,8",
                    "--output", reportPath.toString());

            assertEquals(0, exitCode, capturedOutput.toString());
        }

        assertTrue(Files.isRegularFile(reportPath));
        assertTrue(Files.size(reportPath) > 0);

        String report = Files.readString(reportPath);

        assertTrue(report.contains("- Width: 96"));
        assertTrue(report.contains("- Height: 64"));
        assertTrue(report.contains("- Iterations (total): 20000"));
        assertTrue(report.contains("- Seed: 17"));
        assertTrue(report.contains("- Palette: rainbow"));
        assertTrue(report.contains("| Threads | Time ms | Speedup | PNG |"));

        List<String[]> rows = resultRows(report);
        int[] expectedThreads = {1, 2, 4, 8};

        assertEquals(expectedThreads.length, rows.size());

        for (int index = 0; index < expectedThreads.length; index++) {
            int threads = expectedThreads[index];
            String[] cells = rows.get(index);

            assertEquals(threads, Integer.parseInt(cells[1].strip()));

            double timeMillis = Double.parseDouble(cells[2].strip());
            double speedup = Double.parseDouble(cells[3].strip());

            assertTrue(Double.isFinite(timeMillis) && timeMillis > 0, "Reported duration must be finite and positive");
            assertTrue(Double.isFinite(speedup) && speedup >= 0, "Rounded speedup must be finite and non-negative");

            String pngName = "benchmark-" + threads + ".png";
            Path pngPath = tempDir.resolve(pngName);

            assertTrue(cells[4].contains(pngName));
            assertTrue(Files.isRegularFile(pngPath));

            BufferedImage image = ImageIO.read(pngPath.toFile());

            assertNotNull(image);
            assertEquals(96, image.getWidth());
            assertEquals(64, image.getHeight());
            assertTrue(hasColoredPixels(image));
        }

        double baselineSpeedup = Double.parseDouble(rows.getFirst()[3].strip());

        assertEquals(1.0, baselineSpeedup, 1e-9);
    }

    private ParallelFlameRenderer createRenderer() {
        ImageConverter converter = new ImageConverter();

        return new ParallelFlameRenderer(new FlameRenderer(converter), converter);
    }

    private RenderConfig createConfig(long iterations) {
        FlameTransform transform =
                new FlameTransform(new AffineTransform(0.5, 0, 0.2, 0, 0.5, 0.1), new JuliaVariation(), 0.5);

        return new RenderConfig(96, 64, iterations, List.of(transform), PaletteType.NEON.create());
    }

    private int[] pixelsOf(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private boolean hasColoredPixels(BufferedImage image) {
        return Arrays.stream(pixelsOf(image)).anyMatch(pixel -> (pixel & 0x00ffffff) != 0);
    }

    private List<String[]> resultRows(String report) {
        return report.lines()
                .map(line -> line.split("\\|", -1))
                .filter(cells -> cells.length == 6 && cells[1].strip().matches("\\d+"))
                .toList();
    }
}
