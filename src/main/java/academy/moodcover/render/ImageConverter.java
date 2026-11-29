package academy.moodcover.render;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Преобразует накопленные попадания в изображение. Использует средние цвета пикселей и логарифмическую яркость. */
public class ImageConverter {
    private static final int MAX_CHANNEL_VALUE = 255;

    public BufferedImage toImage(PixelBuffer buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("Pixel buffer must not be null");
        }

        int width = buffer.getWidth();
        int height = buffer.getHeight();
        int pixelCount = width * height;

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        long maxHits = findMaxHits(buffer, pixelCount);

        if (maxHits == 0) {
            return image;
        }

        double maxLogDensity = Math.log1p((double) maxHits);

        for (int index = 0; index < pixelCount; index++) {
            long hits = buffer.getHitCount(index);

            if (hits == 0) {
                continue;
            }

            double brightness = Math.log1p((double) hits) / maxLogDensity;

            int red = toChannel(buffer.getRedSum(index), hits, brightness);
            int green = toChannel(buffer.getGreenSum(index), hits, brightness);
            int blue = toChannel(buffer.getBlueSum(index), hits, brightness);

            int x = index % width;
            int y = index / width;

            image.setRGB(x, y, new Color(red, green, blue).getRGB());
        }

        return image;
    }

    private long findMaxHits(PixelBuffer buffer, int pixelCount) {
        long maxHits = 0;

        for (int index = 0; index < pixelCount; index++) {
            maxHits = Math.max(maxHits, buffer.getHitCount(index));
        }

        return maxHits;
    }

    private int toChannel(double sum, long hits, double brightness) {
        double average = sum / hits;
        int value = (int) Math.round(average * brightness * MAX_CHANNEL_VALUE);

        return Math.max(0, Math.min(MAX_CHANNEL_VALUE, value));
    }
}
