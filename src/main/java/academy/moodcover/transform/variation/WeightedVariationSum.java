package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Вычисляет взвешенную сумму результатов нелинейных преобразований. Все функции применяются к одной входной точке, веса
 * не нормализуются.
 */
public class WeightedVariationSum implements Variation {
    private final List<WeightedVariation> variations;

    public WeightedVariationSum(List<WeightedVariation> variations) {
        if (variations == null || variations.isEmpty()) {
            throw new IllegalArgumentException("Variations must not be null or empty");
        }

        this.variations = List.copyOf(variations);
    }

    @Override
    public Point apply(Point point, RandomGenerator random) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        if (random == null) {
            throw new IllegalArgumentException("Random generator must not be null");
        }

        double x = 0.0;
        double y = 0.0;

        for (WeightedVariation weightedVariation : variations) {
            Point transformed = weightedVariation.variation().apply(point, random);

            x += transformed.x() * weightedVariation.weight();
            y += transformed.y() * weightedVariation.weight();
        }

        return new Point(x, y);
    }
}
