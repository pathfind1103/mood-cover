package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.random.RandomGenerator;

/** Вихревое преобразование. */
public class SwirlVariation implements Variation {

    @Override
    public Point apply(Point point, RandomGenerator randomGenerator) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        double x = point.x();
        double y = point.y();

        double radiusSquared = x * x + y * y;
        double sin = Math.sin(radiusSquared);
        double cos = Math.cos(radiusSquared);

        return new Point(x * sin - y * cos, x * cos + y * sin);
    }
}
