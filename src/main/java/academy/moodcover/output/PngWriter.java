package academy.moodcover.output;

import academy.moodcover.exception.UserInputException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import javax.imageio.ImageIO;

/** Записывает PNG во временный файл и заменяет целевой после успешного кодирования. */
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

        try {
            Path directory = Objects.requireNonNull(target.getParent());
            Path temporary = Files.createTempFile(directory, ".moodcover-", ".tmp");

            try {
                writeImage(image, temporary);

                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (NoSuchFileException | NotDirectoryException | AccessDeniedException exception) {
            throw new UserInputException(
                    "Cannot access output file '%s': check the path and write permissions".formatted(target),
                    exception);
        } catch (AtomicMoveNotSupportedException exception) {
            throw new IOException("Atomic PNG replacement is not supported: %s".formatted(target), exception);
        } catch (IOException exception) {
            throw new IOException("Failed to write PNG file: %s".formatted(target), exception);
        }
    }

    private void writeImage(BufferedImage image, Path temporary) throws IOException {
        try (OutputStream output = Files.newOutputStream(temporary)) {
            boolean written = ImageIO.write(image, "png", output);

            if (!written) {
                throw new IOException("No PNG image writer is available");
            }
        }
    }

    public void validateOutputPath(Path outputPath) {
        if (outputPath == null) {
            throw new IllegalArgumentException("Output path must not be null");
        }

        Path target = outputPath.toAbsolutePath().normalize();
        Path fileName = target.getFileName();

        if (fileName == null || !fileName.toString().endsWith(".png")) {
            throw new UserInputException("Output file must have a .png extension: %s".formatted(target));
        }

        if (Files.isDirectory(target)) {
            throw new UserInputException("Output path points to a directory: %s".formatted(target));
        }

        Path parent = target.getParent();

        if (parent == null || !Files.isDirectory(parent)) {
            throw new UserInputException("Output directory does not exist or is inaccessible: %s".formatted(parent));
        }
    }
}
