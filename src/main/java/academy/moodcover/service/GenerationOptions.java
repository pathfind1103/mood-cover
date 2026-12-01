package academy.moodcover.service;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.exception.UserInputException;
import java.nio.file.Path;

/**
 * Итоговые настройки запуска после объединения CLI, JSON и пресета. Содержит настройки рендеринга, seed, число потоков
 * и путь результата.
 */
public record GenerationOptions(RenderConfig renderConfig, long seed, int threads, Path outputPath) {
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
    }
}
