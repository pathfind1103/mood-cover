package academy.moodcover.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import academy.moodcover.model.RgbColor;
import academy.moodcover.render.ImageConverter;
import academy.moodcover.render.PixelBuffer;
import java.awt.Color;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImageConverterTest {

    @Test
    @DisplayName("Цвета усредняются, яркость зависит от числа попаданий")
    void averagesColorsAndAppliesLogarithmicBrightness() {
        PixelBuffer buffer = new PixelBuffer(2, 1);

        buffer.add(0, 0, new RgbColor(1.0, 0.0, 0.0));
        buffer.add(0, 0, new RgbColor(0.0, 0.0, 1.0));
        buffer.add(1, 0, new RgbColor(0.0, 1.0, 0.0));

        BufferedImage image = new ImageConverter().toImage(buffer);

        assertEquals(
                new Color(128, 0, 128),
                new Color(image.getRGB(0, 0)),
                "Red and blue samples must produce their average color");

        assertEquals(
                new Color(0, 161, 0),
                new Color(image.getRGB(1, 0)),
                "A pixel with fewer hits must have lower logarithmic brightness");
    }
}
