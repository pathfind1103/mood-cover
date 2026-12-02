package academy.moodcover.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.model.Point;
import academy.moodcover.model.RgbColor;
import academy.moodcover.output.PngWriter;
import academy.moodcover.palette.GradientPalette;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.render.ImageConverter;
import academy.moodcover.transform.AffineTransform;
import academy.moodcover.transform.FlameTransform;
import academy.moodcover.transform.variation.DiscVariation;
import academy.moodcover.transform.variation.JuliaVariation;
import academy.moodcover.transform.variation.SphericalVariation;
import academy.moodcover.transform.variation.SwirlVariation;
import academy.moodcover.transform.variation.WeightedVariation;
import academy.moodcover.transform.variation.WeightedVariationSum;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: однопоточный рендерер. */
@DisplayName("MR1. Рендерер")
class RendererTest {

    @Test
    @DisplayName("Аффинное преобразование считается по формуле на известных числах")
    void affineTransformMatchesFormula() {
        AffineTransform transform = new AffineTransform(2, 3, 4, 5, 6, 7);

        Point original = new Point(2, 3);
        Point result = transform.apply(original);

        assertEquals(17.0, result.x(), 1e-9);
        assertEquals(35.0, result.y(), 1e-9);
    }

    @Test
    @DisplayName("Каждая нелинейная трансформация даёт посчитанный вручную результат")
    void everyVariationMatchesExpectedPoint() {
        Point point = new Point(1, 0);
        RandomGenerator random = randomWithBranch(false);
        double delta = 1e-9;

        Point spherical = new SphericalVariation().apply(point, random);

        assertEquals(0.9999999999, spherical.x(), delta);
        assertEquals(0.0, spherical.y(), delta);

        Point swirl = new SwirlVariation().apply(point, random);

        assertEquals(0.8414709848078965, swirl.x(), delta);
        assertEquals(0.5403023058681398, swirl.y(), delta);

        Point disc = new DiscVariation().apply(point, random);

        assertEquals(0.0, disc.x(), delta);
        assertEquals(-0.5, disc.y(), delta);

        JuliaVariation julia = new JuliaVariation();

        Point firstBranch = julia.apply(point, randomWithBranch(false));

        assertEquals(0.7071067811865476, firstBranch.x(), delta);
        assertEquals(0.7071067811865476, firstBranch.y(), delta);

        Point secondBranch = julia.apply(point, randomWithBranch(true));

        assertEquals(-0.7071067811865476, secondBranch.x(), delta);
        assertEquals(-0.7071067811865476, secondBranch.y(), delta);
    }

    @Test
    @DisplayName("PNG создаётся, не пуст и совпадает по размеру с конфигом")
    void pngIsCreatedWithConfiguredSize(@TempDir Path tempDir) throws IOException {
        RenderConfig config = createConfig();
        FlameRenderer renderer = new FlameRenderer(new ImageConverter());

        BufferedImage image = renderer.render(config, new Random(5));

        Path outputPath = tempDir.resolve("flame.png");
        new PngWriter().write(image, outputPath);

        assertTrue(Files.isRegularFile(outputPath));
        assertTrue(Files.size(outputPath) > 0);

        byte[] expectedSignature = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};

        try (var input = Files.newInputStream(outputPath)) {
            assertArrayEquals(
                    expectedSignature, input.readNBytes(expectedSignature.length), "File must have a PNG signature");
        }

        BufferedImage savedImage = ImageIO.read(outputPath.toFile());

        assertNotNull(savedImage);
        assertEquals(config.width(), savedImage.getWidth());
        assertEquals(config.height(), savedImage.getHeight());
    }

    @Test
    @DisplayName("Одинаковый конфиг, seed и число потоков дают одинаковый результат")
    void sameInputsProduceSameImage() {
        RenderConfig config = createConfig();
        FlameRenderer renderer = new FlameRenderer(new ImageConverter());

        BufferedImage firstImage = renderer.render(config, new Random(5));
        BufferedImage secondImage = renderer.render(config, new Random(5));

        assertArrayEquals(pixelsOf(firstImage), pixelsOf(secondImage));
    }

    @Test
    @DisplayName("Разный seed даёт разный результат")
    void differentSeedProducesDifferentImage() {
        RenderConfig config = createConfig();
        FlameRenderer renderer = new FlameRenderer(new ImageConverter());

        BufferedImage firstImage = renderer.render(config, new Random(5));
        BufferedImage secondImage = renderer.render(config, new Random(6));

        assertFalse(Arrays.equals(pixelsOf(firstImage), pixelsOf(secondImage)));
    }

    private RandomGenerator randomWithBranch(boolean secondBranch) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0L;
            }

            @Override
            public boolean nextBoolean() {
                return secondBranch;
            }
        };
    }

    private RenderConfig createConfig() {
        WeightedVariationSum variation = new WeightedVariationSum(List.of(
                new WeightedVariation(new SphericalVariation(), 0.5),
                new WeightedVariation(new SwirlVariation(), 0.3),
                new WeightedVariation(new DiscVariation(), 0.2),
                new WeightedVariation(new JuliaVariation(), 0.4)));

        FlameTransform transform = new FlameTransform(new AffineTransform(0.5, 0, 0.2, 0, 0.5, 0.1), variation, 0.5);

        GradientPalette palette =
                new GradientPalette(List.of(new RgbColor(0.9, 0.15, 0.1), new RgbColor(1, 0.85, 0.3)));

        return new RenderConfig(128, 96, 10_000, List.of(transform), palette);
    }

    private int[] pixelsOf(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
