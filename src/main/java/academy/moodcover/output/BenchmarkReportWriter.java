package academy.moodcover.output;

import academy.moodcover.benchmark.BenchmarkReport;
import academy.moodcover.benchmark.BenchmarkResult;
import academy.moodcover.config.FunctionSpec;
import academy.moodcover.config.RenderConfig;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.service.GenerationOptions;
import academy.moodcover.transform.AffineTransform;
import academy.moodcover.transform.FlameTransform;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;

/** Формирует Markdown-отчёт benchmark и сохраняет его через временный файл. */
public class BenchmarkReportWriter {

    public void write(BenchmarkReport report, Path outputPath) throws IOException {
        if (report == null) {
            throw new IllegalArgumentException("Benchmark report must not be null");
        }

        validateOutputPath(outputPath);

        Path target = outputPath.toAbsolutePath().normalize();
        String content = formatReport(report);

        try {
            Path directory = Objects.requireNonNull(target.getParent());
            Path temporary = Files.createTempFile(directory, ".moodcover-report-", ".tmp");

            try {
                Files.writeString(temporary, content, StandardCharsets.UTF_8);

                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (NoSuchFileException | NotDirectoryException | AccessDeniedException exception) {
            throw new UserInputException(
                    "Cannot access report file '%s': check the path and write permissions".formatted(target),
                    exception);
        } catch (AtomicMoveNotSupportedException exception) {
            throw new IOException(
                    "Atomic benchmark report replacement is not supported: %s".formatted(target), exception);
        } catch (IOException exception) {
            throw new IOException("Failed to write benchmark report: %s".formatted(target), exception);
        }
    }

    /** Проверяет расширение, тип цели и наличие родительского каталога. */
    public void validateOutputPath(Path outputPath) {
        if (outputPath == null) {
            throw new IllegalArgumentException("Report path must not be null");
        }

        Path target = outputPath.toAbsolutePath().normalize();
        Path fileName = target.getFileName();

        if (fileName == null || !fileName.toString().endsWith(".md")) {
            throw new UserInputException("Benchmark report must have a .md extension: %s".formatted(target));
        }

        if (Files.isDirectory(target)) {
            throw new UserInputException("Report path points to a directory: %s".formatted(target));
        }

        Path parent = target.getParent();

        if (parent == null || !Files.isDirectory(parent)) {
            throw new UserInputException("Report directory does not exist or is inaccessible: %s".formatted(parent));
        }
    }

    private String formatReport(BenchmarkReport report) {
        StringBuilder text = new StringBuilder("# MoodCover benchmark\n\n");

        appendConfiguration(text, report.options());
        appendAffineTransforms(text, report.options().renderConfig());
        appendResults(text, report);

        text.append("\nВремя включает генерацию точек, запуск и завершение рабочих потоков, "
                + "слияние буферов и преобразование результата в изображение.\n\n");
        text.append("Чтение конфигурации и сохранение файлов в измерение не входят.\n\n");
        text.append("Speedup рассчитывается как время одного потока, делённое на время текущего запуска.\n");

        return text.toString();
    }

    private void appendConfiguration(StringBuilder text, GenerationOptions options) {
        RenderConfig config = options.renderConfig();
        StringJoiner functions = new StringJoiner(", ");

        for (FunctionSpec function : options.functions()) {
            functions.add(function.name().strip() + ":" + function.weight());
        }

        text.append("## Настройки\n\n");
        text.append("- Width: ").append(config.width()).append('\n');
        text.append("- Height: ").append(config.height()).append('\n');
        text.append("- Iterations (total): ").append(config.iterationCount()).append('\n');
        text.append("- Seed: ").append(options.seed()).append('\n');
        text.append("- Palette: ").append(options.paletteType().getName()).append('\n');
        text.append("- Functions: ").append(escapeCell(functions.toString())).append("\n\n");
    }

    private void appendAffineTransforms(StringBuilder text, RenderConfig config) {
        text.append("## Аффинные преобразования\n\n");
        text.append("| # | a | b | c | d | e | f | Color position |\n");
        text.append("|---|---|---|---|---|---|---|---|\n");

        int index = 1;

        for (FlameTransform transform : config.transforms()) {
            AffineTransform affine = transform.affine();

            text.append("| ")
                    .append(index++)
                    .append(" | ")
                    .append(affine.a())
                    .append(" | ")
                    .append(affine.b())
                    .append(" | ")
                    .append(affine.c())
                    .append(" | ")
                    .append(affine.d())
                    .append(" | ")
                    .append(affine.e())
                    .append(" | ")
                    .append(affine.f())
                    .append(" | ")
                    .append(transform.colorPosition())
                    .append(" |\n");
        }

        text.append('\n');
    }

    private void appendResults(StringBuilder text, BenchmarkReport report) {
        text.append("## Результаты\n\n");
        text.append("| Threads | Time ms | Speedup | PNG |\n");
        text.append("|---|---|---|---|\n");

        for (BenchmarkResult result : report.results()) {
            String pngPath = result.pngPath().toAbsolutePath().normalize().toString();

            text.append(String.format(
                    Locale.ROOT,
                    "| %d | %.3f | %.2f | %s |\n",
                    result.threads(),
                    result.durationMillis(),
                    result.speedup(),
                    escapeCell(pngPath)));
        }
    }

    private String escapeCell(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\\", "\\\\")
                .replace("|", "\\|")
                .replace("`", "\\`")
                .replace("*", "\\*")
                .replace("_", "\\_")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("\r", " ")
                .replace("\n", " ");
    }
}
