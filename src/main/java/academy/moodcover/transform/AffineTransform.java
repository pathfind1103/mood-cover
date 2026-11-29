package academy.moodcover.transform;

import academy.moodcover.model.Point;

/** Аффинное преобразование: x' = a * x + b * y + c; y' = d * x + e * y + f. */
public record AffineTransform(double a, double b, double c, double d, double e, double f) {
    public AffineTransform {
        for (double coefficient : new double[] {a, b, c, d, e, f}) {
            if (!Double.isFinite(coefficient)) {
                throw new IllegalArgumentException("Affine coefficients must be finite");
            }
        }
    }

    /** Возвращает новую точку, вычисляя обе координаты из исходной точки. */
    public Point apply(Point point) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        double x = a * point.x() + b * point.y() + c;
        double y = d * point.x() + e * point.y() + f;

        return new Point(x, y);
    }
}
