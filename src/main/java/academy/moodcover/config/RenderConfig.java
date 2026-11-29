package academy.moodcover.config;

import academy.moodcover.palette.Palette;
import academy.moodcover.transform.FlameTransform;
import java.util.List;

/**
 * Настройки рендеринга: размеры изображения, число основных итераций доступные преобразования и палитра. Прогрев
 * выполняется сверх iterationCount.
 */
public record RenderConfig(
        int width, int height, long iterationCount, List<FlameTransform> transforms, Palette palette) {
    public RenderConfig {
        if (width <= 0) {
            throw new IllegalArgumentException("Image width must be positive");
        }

        if (height <= 0) {
            throw new IllegalArgumentException("Image height must be positive");
        }

        if (iterationCount <= 0) {
            throw new IllegalArgumentException("Iteration count must be positive");
        }

        if (transforms == null || transforms.isEmpty()) {
            throw new IllegalArgumentException("Transforms must not be null or empty");
        }

        if (palette == null) {
            throw new IllegalArgumentException("Palette must not be null");
        }

        transforms = List.copyOf(transforms);
    }
}
