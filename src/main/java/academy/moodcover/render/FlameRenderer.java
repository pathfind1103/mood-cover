package academy.moodcover.render;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.model.Point;
import academy.moodcover.palette.Palette;
import academy.moodcover.transform.FlameTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Однопоточный рендерер fractal flame. Прогрев выполняется отдельно от основных итераций. */
public class FlameRenderer {
    private static final Logger LOG = LoggerFactory.getLogger(FlameRenderer.class);

    private static final int PROGRESS_STEP = 10;
    private static final int FULL_PROGRESS = 100;

    private static final int WARMUP_STEPS = 20;
    private static final int MAX_WARMUP_ATTEMPTS = 1000;
    private static final double COLOR_BLEND = 0.5;

    private final ImageConverter imageConverter;

    public FlameRenderer(ImageConverter imageConverter) {
        if (imageConverter == null) {
            throw new IllegalArgumentException("Image converter must not be null");
        }

        this.imageConverter = imageConverter;
    }

    /** Накапливает попадания и преобразует их в готовое изображение. */
    public BufferedImage render(RenderConfig config, RandomGenerator random) {
        PixelBuffer buffer = renderBuffer(config, random);

        return imageConverter.toImage(buffer);
    }

    /**
     * Возвращает буфер попаданий без преобразования в изображение. Некорректный основной шаг расходует итерацию,
     * прогрев не расходует. Число попыток каждого прогрева ограничено.
     */
    public PixelBuffer renderBuffer(RenderConfig config, RandomGenerator random) {
        int nextProgress = PROGRESS_STEP;

        validateArguments(config, random);

        PixelBuffer buffer = new PixelBuffer(config.width(), config.height());
        Viewport viewport = new Viewport(config.width(), config.height());
        List<FlameTransform> transforms = config.transforms();

        Point point = randomPoint(random);
        double colorPosition = random.nextDouble();
        long iterations = 0;
        int warmupRemaining = WARMUP_STEPS;
        int warmupAttempts = 0;

        while (iterations < config.iterationCount()) {
            nextProgress = logProgress(iterations, config.iterationCount(), nextProgress);

            boolean warmingUp = warmupRemaining > 0;

            if (warmingUp) {
                if (warmupAttempts >= MAX_WARMUP_ATTEMPTS) {
                    throw new IllegalStateException(("Unable to complete trajectory warmup within %d attempts: "
                                    + "transformations repeatedly produce non-finite coordinates. "
                                    + "Check affine coefficients and variation weights.")
                            .formatted(MAX_WARMUP_ATTEMPTS));
                }

                warmupAttempts++;
            } else {
                iterations++;
            }

            FlameTransform transform = transforms.get(random.nextInt(transforms.size()));

            point = transform.apply(point, random);
            colorPosition = (colorPosition + transform.colorPosition()) * COLOR_BLEND;

            if (!isFinite(point)) {
                point = randomPoint(random);
                colorPosition = random.nextDouble();
                warmupRemaining = WARMUP_STEPS;
                continue;
            }

            if (warmingUp) {
                warmupRemaining--;

                if (warmupRemaining == 0) {
                    warmupAttempts = 0;
                }

                continue;
            }

            plot(point, colorPosition, config.palette(), viewport, buffer);
        }

        LOG.info("Rendering progress: {}%", FULL_PROGRESS);

        return buffer;
    }

    private void validateArguments(RenderConfig config, RandomGenerator random) {
        if (config == null) {
            throw new IllegalArgumentException("Render config must not be null");
        }

        if (random == null) {
            throw new IllegalArgumentException("Random generator must not be null");
        }
    }

    private Point randomPoint(RandomGenerator random) {
        return new Point(random.nextDouble(-1.0, 1.0), random.nextDouble(-1.0, 1.0));
    }

    private boolean isFinite(Point point) {
        return Double.isFinite(point.x()) && Double.isFinite(point.y());
    }

    private void plot(Point point, double colorPosition, Palette palette, Viewport viewport, PixelBuffer buffer) {
        if (!viewport.contains(point)) {
            return;
        }

        int x = viewport.toPixelX(point.x());
        int y = viewport.toPixelY(point.y());

        buffer.add(x, y, palette.colorAt(colorPosition));
    }

    private int logProgress(long completed, long total, int nextProgress) {
        int progress = (int) ((double) completed / (double) total * FULL_PROGRESS);

        if (progress < nextProgress) {
            return nextProgress;
        }

        LOG.info("Rendering progress: {}%", progress);

        return (progress / PROGRESS_STEP + 1) * PROGRESS_STEP;
    }
}
