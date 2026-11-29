package academy.moodcover.output;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Сохраняет готовое изображение в PNG-файл. */
public class PngWriter {

    public void write(BufferedImage image, Path outputPath) throws IOException {
        if (image == null) {
            throw new IllegalArgumentException("Image must not be null");
        }

        if (outputPath == null) {
            throw new IllegalArgumentException("Output path must not be null");
        }

        Path fileName = outputPath.getFileName();

        if (fileName == null || !fileName.toString().endsWith(".png")) {
            throw new IllegalArgumentException("Output file must have a .png extension");
        }

        boolean written = ImageIO.write(image, "png", outputPath.toFile());

        if (!written) {
            throw new IOException("No PNG image writer is available");
        }
    }
}
