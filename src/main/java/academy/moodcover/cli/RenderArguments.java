package academy.moodcover.cli;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.FunctionSpec;
import academy.moodcover.transform.AffineTransform;
import java.nio.file.Path;
import java.util.List;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;

/** Общие параметры генерации для обычного запуска и benchmark. */
public class RenderArguments {
    @Nullable
    @CommandLine.Option(names = "--width", description = "Ширина изображения")
    private Integer width;

    @Nullable
    @CommandLine.Option(names = "--height", description = "Высота изображения")
    private Integer height;

    @Nullable
    @CommandLine.Option(names = "--iterations", description = "Число основных попыток генерации")
    private Long iterations;

    @Nullable
    @CommandLine.Option(names = "--seed", description = "Seed генератора случайных чисел")
    private Long seed;

    @Nullable
    @CommandLine.Option(names = "--preset", description = "Пресет: chill, energy, focus, party")
    private String preset;

    @Nullable
    @CommandLine.Option(names = "--palette", description = "Палитра: warm, cold, neon, pastel, mono, rainbow")
    private String palette;

    @Nullable
    @CommandLine.Option(
            names = "--functions",
            arity = "1",
            split = ",",
            converter = FunctionSpecConverter.class,
            description = "Нелинейные функции в формате name:weight,...")
    private List<FunctionSpec> functions;

    @Nullable
    @CommandLine.Option(
            names = "--affine-params",
            arity = "1",
            split = ";",
            converter = AffineTransformConverter.class,
            description = "Аффинные преобразования в формате a,b,c,d,e,f;...")
    private List<AffineTransform> affineParams;

    @Nullable
    @CommandLine.Option(names = "--config", description = "Путь к JSON-конфигу")
    private Path configPath;

    public @Nullable Path getConfigPath() {
        return configPath;
    }

    /** Собирает явно заданные значения, добавляя параметры выбранного режима. */
    public ConfigOverrides createOverrides(@Nullable Path outputPath, @Nullable Integer threads) {
        return new ConfigOverrides(
                width, height, iterations, outputPath, threads, seed, preset, palette, functions, affineParams);
    }
}
