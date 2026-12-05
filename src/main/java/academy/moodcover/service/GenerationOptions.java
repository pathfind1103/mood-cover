package academy.moodcover.service;

import academy.moodcover.config.FunctionSpec;
import academy.moodcover.config.RenderConfig;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.palette.PaletteType;
import java.nio.file.Path;
import java.util.List;

/**
 * Итоговые настройки запуска после объединения CLI, JSON и пресета. Названия функций, их веса и тип палитры сохраняются
 * для отчёта.
 */
public record GenerationOptions(
        RenderConfig renderConfig,
        long seed,
        int threads,
        Path outputPath,
        List<FunctionSpec> functions,
        PaletteType paletteType) {
    public GenerationOptions {
        if (renderConfig == null) {
            throw new IllegalArgumentException("Render config must not be null");
        }

        if (threads <= 0) {
            throw new UserInputException("Thread count must be positive");
        }

        if (outputPath == null) {
            throw new IllegalArgumentException("Output path must not be null");
        }

        Path fileName = outputPath.getFileName();

        if (fileName == null || !fileName.toString().endsWith(".png")) {
            throw new UserInputException("Output file must have a .png extension");
        }

        if (functions == null || functions.isEmpty()) {
            throw new IllegalArgumentException("Functions must not be null or empty");
        }

        if (paletteType == null) {
            throw new IllegalArgumentException("Palette type must not be null");
        }

        functions = List.copyOf(functions);
    }
}
