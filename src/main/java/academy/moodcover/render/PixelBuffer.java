package academy.moodcover.render;

import academy.moodcover.model.RgbColor;

/**
 * Накапливает число попаданий и суммы RGB-компонентов для каждого пикселя. Координаты передаются в пикселях, а не в
 * математических единицах.
 *
 * <p>Каждая рабочая задача изменяет собственный буфер. Объединение выполняется последовательно после завершения
 * расчётов.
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

    /**
     * Добавляет накопленные данные другого буфера в текущий. Размеры буферов должны совпадать. Исходный буфер не
     * изменяется.
     *
     * <p>Во время объединения другие потоки не должны изменять эти буферы.
     */
    public void merge(PixelBuffer other) {
        if (other == null) {
            throw new IllegalArgumentException("Pixel buffer must not be null");
        }

        if (other == this) {
            throw new IllegalArgumentException("Cannot merge a pixel buffer with itself");
        }

        if (width != other.width || height != other.height) {
            throw new IllegalArgumentException("Pixel buffer dimensions must match");
        }

        for (int index = 0; index < hitCounts.length; index++) {
            long hits = other.hitCounts[index];

            if (hits == 0) {
                continue;
            }

            hitCounts[index] += hits;
            redSums[index] += other.redSums[index];
            greenSums[index] += other.greenSums[index];
            blueSums[index] += other.blueSums[index];
        }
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
