package academy.moodcover.render;

import academy.moodcover.model.RgbColor;

/**
 * Накапливает число попаданий и суммы RGB-компонентов для каждого пикселя. Координаты передаются в пикселях, а не в
 * математических единицах.
 */
public class PixelBuffer {
    private final int width;
    private final int height;

    private final long[] hitCounts;
    private final double[] redSums;
    private final double[] greenSums;
    private final double[] blueSums;

    public PixelBuffer(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image dimensions must be positive");
        }

        int pixelCount;

        try {
            pixelCount = Math.multiplyExact(width, height);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Image dimensions are too large", exception);
        }

        this.width = width;
        this.height = height;

        this.hitCounts = new long[pixelCount];
        this.redSums = new double[pixelCount];
        this.greenSums = new double[pixelCount];
        this.blueSums = new double[pixelCount];
    }

    /** Добавляет одно попадание и его цвет в указанный пиксель. */
    public void add(int x, int y, RgbColor color) {
        if (color == null) {
            throw new IllegalArgumentException("Color must not be null");
        }

        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("Pixel coordinates are outside the image: (%d, %d)".formatted(x, y));
        }

        int index = y * width + x;

        hitCounts[index]++;
        redSums[index] += color.red();
        greenSums[index] += color.green();
        blueSums[index] += color.blue();
    }

    int getWidth() {
        return width;
    }

    int getHeight() {
        return height;
    }

    long getHitCount(int index) {
        return hitCounts[index];
    }

    double getRedSum(int index) {
        return redSums[index];
    }

    double getGreenSum(int index) {
        return greenSums[index];
    }

    double getBlueSum(int index) {
        return blueSums[index];
    }
}
