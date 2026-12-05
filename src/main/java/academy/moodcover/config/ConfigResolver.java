package academy.moodcover.config;

import academy.moodcover.exception.UserInputException;
import academy.moodcover.palette.Palette;
import academy.moodcover.palette.PaletteType;
import academy.moodcover.preset.MoodPreset;
import academy.moodcover.service.GenerationOptions;
import academy.moodcover.transform.AffineTransform;
import academy.moodcover.transform.FlameTransform;
import academy.moodcover.transform.variation.Variation;
import academy.moodcover.transform.variation.VariationType;
import academy.moodcover.transform.variation.WeightedVariation;
import academy.moodcover.transform.variation.WeightedVariationSum;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Объединяет параметры CLI, JSON и выбранного пресета. Явные значения CLI имеют приоритет над значениями JSON. */
public class ConfigResolver {
    private static final long DEFAULT_SEED = 5;
    private static final int DEFAULT_THREADS = 1;
    private static final Path DEFAULT_OUTPUT = Path.of("result.png");

    private static final ConfigOverrides EMPTY_OVERRIDES =
            new ConfigOverrides(null, null, null, null, null, null, null, null, null, null);

    public GenerationOptions resolve(ConfigOverrides cli, @Nullable ConfigOverrides json) {
        if (cli == null) {
            throw new IllegalArgumentException("CLI overrides must not be null");
        }

        ConfigOverrides file = json == null ? EMPTY_OVERRIDES : json;

        String presetName = choose(cli.preset(), file.preset(), MoodPreset.CHILL.getName());

        ConfigOverrides preset = MoodPreset.fromName(presetName).getDefaults();

        int width = choose(cli.width(), file.width(), preset.width());
        int height = choose(cli.height(), file.height(), preset.height());
        long iterations = choose(cli.iterations(), file.iterations(), preset.iterations());

        String paletteName = choose(cli.palette(), file.palette(), preset.palette());

        List<FunctionSpec> functions = choose(cli.functions(), file.functions(), preset.functions());

        List<AffineTransform> affineParams = choose(cli.affineParams(), file.affineParams(), preset.affineParams());

        validateRenderValues(width, height, iterations, functions, affineParams);

        Variation variation = createVariation(functions);
        List<FlameTransform> transforms = createTransforms(affineParams, variation);
        PaletteType paletteType = PaletteType.fromName(paletteName);
        Palette palette = paletteType.create();

        RenderConfig renderConfig = new RenderConfig(width, height, iterations, transforms, palette);

        return new GenerationOptions(
                renderConfig,
                choose(cli.seed(), file.seed(), DEFAULT_SEED),
                choose(cli.threads(), file.threads(), DEFAULT_THREADS),
                choose(cli.output(), file.output(), DEFAULT_OUTPUT),
                functions,
                paletteType);
    }

    private void validateRenderValues(
            int width, int height, long iterations, List<FunctionSpec> functions, List<AffineTransform> affineParams) {
        requirePositive(width, "width");
        requirePositive(height, "height");
        requirePositive(iterations, "iterations");

        if ((long) width * height > Integer.MAX_VALUE) {
            throw new UserInputException("Image dimensions %dx%d are too large: pixel count must not exceed %d"
                    .formatted(width, height, Integer.MAX_VALUE));
        }

        if (functions.isEmpty()) {
            throw new UserInputException("Parameter '--functions' must not be empty");
        }

        if (affineParams.isEmpty()) {
            throw new UserInputException("Parameter '--affine-params' must not be empty");
        }
    }

    private void requirePositive(long value, String name) {
        if (value <= 0) {
            throw new UserInputException("Parameter '--%s' must be positive".formatted(name));
        }
    }

    private Variation createVariation(List<FunctionSpec> functions) {
        List<WeightedVariation> variations = new ArrayList<>();

        for (FunctionSpec spec : functions) {
            VariationType type = VariationType.fromName(spec.name());
            double weight = spec.weight();

            if (!Double.isFinite(weight) || weight <= 0) {
                throw new UserInputException(
                        "Weight for transformation '%s' must be finite and positive".formatted(spec.name()));
            }

            variations.add(new WeightedVariation(type.create(), weight));
        }

        return new WeightedVariationSum(variations);
    }

    private List<FlameTransform> createTransforms(List<AffineTransform> affineParams, Variation variation) {
        List<FlameTransform> transforms = new ArrayList<>();
        int colorIntervals = Math.max(1, affineParams.size() - 1);

        for (int index = 0; index < affineParams.size(); index++) {
            double colorPosition = (double) index / colorIntervals;

            transforms.add(new FlameTransform(affineParams.get(index), variation, colorPosition));
        }

        return transforms;
    }

    /** Выбирает первое указанное значение, проверяя именно null. */
    private <T> T choose(@Nullable T cliValue, @Nullable T jsonValue, @Nullable T defaultValue) {
        if (cliValue != null) {
            return cliValue;
        }

        if (jsonValue != null) {
            return jsonValue;
        }

        if (defaultValue != null) {
            return defaultValue;
        }

        throw new IllegalStateException("Required default configuration value is missing");
    }
}
