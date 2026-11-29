package academy.moodcover.render;

import academy.moodcover.model.Point;

/**
 * Видимая область с центром в начале координат и шириной 4. Переводит математические координаты в пиксельные, сохраняя
 * пропорции изображения.
 */
public class Viewport {
    private static final double WORLD_WIDTH = 4.0;
    private static final double HALF = 0.5;

    private final int width;
    private final int height;

    private final double minX;
    private final double maxX;
    private final double minY;
    private final double maxY;

    public Viewport(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image dimensions must be positive");
        }

        this.width = width;
        this.height = height;

        double worldHeight = WORLD_WIDTH * height / width;

        this.minX = -WORLD_WIDTH * HALF;
        this.maxX = WORLD_WIDTH * HALF;
        this.minY = -worldHeight * HALF;
        this.maxY = worldHeight * HALF;
    }

    /**
     * Проверяет попадание в область. Нижние границы включены, верхние исключены. Неконечные координаты находятся вне
     * области.
     */
    public boolean contains(Point point) {
        if (point == null) {
            throw new IllegalArgumentException("Point must not be null");
        }

        return point.x() >= minX && point.x() < maxX && point.y() >= minY && point.y() < maxY;
    }

    /** Переводит координату внутри области в номер столбца изображения. */
    public int toPixelX(double x) {
        if (!Double.isFinite(x) || x < minX || x >= maxX) {
            throw new IllegalArgumentException("X coordinate must be finite and inside the viewport");
        }

        double normalized = (x - minX) / (maxX - minX);
        int pixelX = (int) (normalized * width);

        return Math.min(width - 1, pixelX);
    }

    /**
     * Переводит координату внутри области в номер строки изображения. Учитывает направление экранной оси Y сверху вниз.
     */
    public int toPixelY(double y) {
        if (!Double.isFinite(y) || y < minY || y >= maxY) {
            throw new IllegalArgumentException("Y coordinate must be finite and inside the viewport");
        }

        double normalized = (y - minY) / (maxY - minY);
        int rowFromBottom = (int) (normalized * height);

        return height - 1 - Math.min(height - 1, rowFromBottom);
    }
}
