package academy.moodcover;

import academy.moodcover.config.RenderConfig;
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
import academy.moodcover.transform.variation.Variation;
import academy.moodcover.transform.variation.WeightedVariation;
import academy.moodcover.transform.variation.WeightedVariationSum;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Точка входа в MoodCover. */
public final class Main {
    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private static final int DEFAULT_WIDTH = 1920;
    private static final int DEFAULT_HEIGHT = 1080;
    private static final long DEFAULT_ITERATIONS = 1_000_000;
    private static final long DEFAULT_SEED = 5;
    private static final Path DEFAULT_OUTPUT = Path.of("result.png");

    private static final List<AffineTransform> DEFAULT_AFFINES = List.of(
            new AffineTransform(0.5, 0, 0, 0, 0.5, 0),
            new AffineTransform(-0.4, 0.3, 0.2, 0.3, 0.4, -0.1),
            new AffineTransform(0.3, -0.5, -0.2, 0.5, 0.3, 0.1));

    private static final List<WeightedVariation> DEFAULT_VARIATIONS = List.of(
            new WeightedVariation(new SphericalVariation(), 0.5),
            new WeightedVariation(new SwirlVariation(), 0.3),
            new WeightedVariation(new DiscVariation(), 0.2),
            new WeightedVariation(new JuliaVariation(), 0.4));

    private static final List<RgbColor> DEFAULT_COLORS =
            List.of(new RgbColor(0.15, 0.02, 0.12), new RgbColor(0.9, 0.15, 0.1), new RgbColor(1, 0.85, 0.3));

    private Main() {}

    public static void main(String[] args) throws IOException {
        LOG.debug("Launch arguments: {}", String.join(" ", args));

        RenderConfig config = createConfig();

        ImageConverter imageConverter = new ImageConverter();
        FlameRenderer renderer = new FlameRenderer(imageConverter);
        PngWriter writer = new PngWriter();

        LOG.info(
                "Rendering {}x{} image with {} iterations and seed {}",
                config.width(),
                config.height(),
                config.iterationCount(),
                DEFAULT_SEED);

        BufferedImage image = renderer.render(config, new Random(DEFAULT_SEED));

        writer.write(image, DEFAULT_OUTPUT);

        System.out.println("PNG saved to " + DEFAULT_OUTPUT.toAbsolutePath());
    }

    private static RenderConfig createConfig() {
        Variation variation = new WeightedVariationSum(DEFAULT_VARIATIONS);
        List<FlameTransform> transforms = new ArrayList<>();

        int colorIntervals = Math.max(1, DEFAULT_AFFINES.size() - 1);

        for (int index = 0; index < DEFAULT_AFFINES.size(); index++) {
            double colorPosition = (double) index / colorIntervals;

            transforms.add(new FlameTransform(DEFAULT_AFFINES.get(index), variation, colorPosition));
        }

        return new RenderConfig(
                DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_ITERATIONS, transforms, new GradientPalette(DEFAULT_COLORS));
    }
}
