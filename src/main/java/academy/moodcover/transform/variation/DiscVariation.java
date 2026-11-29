package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.random.RandomGenerator;

/** Преобразование диска. Угол отсчитывается относительно оси Y. */
public class DiscVariation implements Variation {
    @Override
    public Point apply(Point point, RandomGenerator randomGenerator) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        double x = point.x();
        double y = point.y();

        double radius = Math.hypot(x, y);
        double angle = Math.atan2(x, y);

        double angleFactor = angle / Math.PI;
        double scaledRadius = Math.PI * radius;

        return new Point(angleFactor * Math.sin(scaledRadius), angleFactor * Math.cos(scaledRadius));
    }
}
