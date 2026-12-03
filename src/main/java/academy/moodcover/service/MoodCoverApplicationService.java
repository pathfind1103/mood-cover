package academy.moodcover.service;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.config.RenderConfig;
import academy.moodcover.output.PngWriter;
import academy.moodcover.render.FlameRenderer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Организует подготовку настроек, генерацию изображения и сохранение PNG. */
public class MoodCoverApplicationService {
    private static final Logger LOG = LoggerFactory.getLogger(MoodCoverApplicationService.class);

    private final JsonConfigLoader configLoader;
    private final ConfigResolver configResolver;
    private final FlameRenderer renderer;
    private final PngWriter pngWriter;

    public MoodCoverApplicationService(
            JsonConfigLoader configLoader, ConfigResolver configResolver, FlameRenderer renderer, PngWriter pngWriter) {
        if (configLoader == null) {
            throw new IllegalArgumentException("Config loader must not be null");
        }

        if (configResolver == null) {
            throw new IllegalArgumentException("Config resolver must not be null");
        }

        if (renderer == null) {
            throw new IllegalArgumentException("Flame renderer must not be null");
        }

        if (pngWriter == null) {
            throw new IllegalArgumentException("PNG writer must not be null");
        }

        this.configLoader = configLoader;
        this.configResolver = configResolver;
        this.renderer = renderer;
        this.pngWriter = pngWriter;
    }

    /** Подготавливает настройки и сохраняет изображение. Возвращает путь сохранённого файла. */
    public Path run(ConfigOverrides cliOverrides, @Nullable Path configPath) throws IOException {
        if (cliOverrides == null) {
            throw new IllegalArgumentException("CLI overrides must not be null");
        }

        @Nullable ConfigOverrides jsonOverrides = configPath == null ? null : configLoader.load(configPath);

        GenerationOptions options = configResolver.resolve(cliOverrides, jsonOverrides);

        pngWriter.validateOutputPath(options.outputPath());

        if (options.threads() > 1) {
            LOG.warn("Multithreading is not available yet; using 1 thread instead of {}", options.threads());
        }

        RenderConfig config = options.renderConfig();

        LOG.info(
                "Rendering {}x{} image with {} iterations and seed {}",
                config.width(),
                config.height(),
                config.iterationCount(),
                options.seed());

        BufferedImage image = renderer.render(config, new Random(options.seed()));

        pngWriter.write(image, options.outputPath());

        LOG.info("Image generation and saving completed");

        return options.outputPath();
    }
}
