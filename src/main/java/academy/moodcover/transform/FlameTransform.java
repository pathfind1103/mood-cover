package academy.moodcover.transform;

import academy.moodcover.model.Point;
import academy.moodcover.transform.variation.Variation;
import java.util.random.RandomGenerator;

/**
 * Объединяет аффинное и нелинейное преобразования. Цветовая позиция используется рендерером для обновления цвета точки.
 */
public record FlameTransform(AffineTransform affine, Variation variation, double colorPosition) {
    public FlameTransform {
        if (affine == null) {
            throw new IllegalArgumentException("Affine transform must not be null");
        }

        if (variation == null) {
            throw new IllegalArgumentException("Variation must not be null");
        }

        if (!Double.isFinite(colorPosition) || colorPosition < 0 || colorPosition > 1) {
            throw new IllegalArgumentException("Color position must be finite and between 0 and 1");
        }
    }

    /** Применяет аффинную часть, затем нелинейную к полученной точке. */
    public Point apply(Point point, RandomGenerator random) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        if (random == null) {
            throw new IllegalArgumentException("Random generator must not be null");
        }

        Point affinePoint = affine.apply(point);

        return variation.apply(affinePoint, random);
    }
}
