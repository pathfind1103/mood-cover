package academy.moodcover.config;

import academy.moodcover.transform.AffineTransform;
import java.nio.file.Path;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Явно заданные параметры из CLI или JSON. Отсутствующие значения остаются null до объединения настроек. */
public record ConfigOverrides(
        @Nullable Integer width,
        @Nullable Integer height,
        @Nullable Long iterations,
        @Nullable Path output,
        @Nullable Integer threads,
        @Nullable Long seed,
        @Nullable String preset,
        @Nullable String palette,
        @Nullable List<FunctionSpec> functions,
        @Nullable List<AffineTransform> affineParams) {
    public ConfigOverrides {
        if (functions != null) {
            functions = List.copyOf(functions);
        }

        if (affineParams != null) {
            affineParams = List.copyOf(affineParams);
        }
    }
}
