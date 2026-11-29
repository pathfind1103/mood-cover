package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.random.RandomGenerator;

/** Преобразование Жюлиа со случайным выбором одной из двух ветвей. Угол отсчитывается относительно оси Y. */
public class JuliaVariation implements Variation {

    @Override
    public Point apply(Point point, RandomGenerator random) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        if (random == null) {
            throw new IllegalArgumentException("Random generator must not be null");
        }

        double x = point.x();
        double y = point.y();

        double radius = Math.hypot(x, y);
        double angle = Math.atan2(x, y) / 2.0;

        if (random.nextBoolean()) {
            angle += Math.PI;
        }

        double radiusFactor = Math.sqrt(radius);

        return new Point(radiusFactor * Math.cos(angle), radiusFactor * Math.sin(angle));
    }
}
