package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.random.RandomGenerator;

/** Сферическое преобразование. Epsilon защищает знаменатель от деления на ноль. */
public class SphericalVariation implements Variation {
    private static final double EPSILON = 1e-10;

    @Override
    public Point apply(Point point, RandomGenerator randomGenerator) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        double x = point.x();
        double y = point.y();

        double denominator = x * x + y * y + EPSILON;

        return new Point(x / denominator, y / denominator);
    }
}
