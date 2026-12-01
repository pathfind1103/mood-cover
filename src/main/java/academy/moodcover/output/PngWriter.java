package academy.moodcover.output;

import academy.moodcover.exception.UserInputException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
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

        Path target = outputPath.toAbsolutePath().normalize();
        validateOutputPath(target);

        try (OutputStream output = Files.newOutputStream(target)) {
            boolean written = ImageIO.write(image, "png", output);

            if (!written) {
                throw new IOException("No PNG image writer is available");
            }
        } catch (NoSuchFileException | NotDirectoryException | AccessDeniedException exception) {
            throw new UserInputException(
                    "Cannot access output file '%s': check the path and write permissions".formatted(target),
                    exception);
        } catch (IOException exception) {
            throw new IOException("Failed to write PNG file: %s".formatted(target), exception);
        }
    }

    private void validateOutputPath(Path outputPath) {
        Path fileName = outputPath.getFileName();

        if (fileName == null || !fileName.toString().endsWith(".png")) {
            throw new UserInputException("Output file must have a .png extension: %s".formatted(outputPath));
        }

        if (Files.isDirectory(outputPath)) {
            throw new UserInputException("Output path points to a directory: %s".formatted(outputPath));
        }

        Path parent = outputPath.getParent();

        if (parent == null || !Files.isDirectory(parent)) {
            throw new UserInputException("Output directory does not exist or is inaccessible: %s".formatted(parent));
        }
    }
}
