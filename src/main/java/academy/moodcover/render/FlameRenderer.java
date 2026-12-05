package academy.moodcover.render;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.model.Point;
import academy.moodcover.palette.Palette;
import academy.moodcover.transform.FlameTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.LongConsumer;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Рассчитывает одну траекторию fractal flame с фиксированным бюджетом попыток. */
public class FlameRenderer {
    private static final Logger LOG = LoggerFactory.getLogger(FlameRenderer.class);

    private static final int PROGRESS_STEP = 10;
    private static final int FULL_PROGRESS = 100;

    private static final int WARMUP_STEPS = 20;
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

    /** Использует весь бюджет из конфига и выводит прогресс однопоточного расчёта. */
    public PixelBuffer renderBuffer(RenderConfig config, RandomGenerator random) {
        validateArguments(config, random);

        long iterationCount = config.iterationCount();

        return renderBuffer(config, random, iterationCount, createProgressLogger(iterationCount));
    }

    /**
     * Рассчитывает отдельную траекторию с указанным бюджетом основных попыток. Первые 20 попыток выполняются
     * дополнительно. После них повторный прогрев и некорректные шаги расходуют основной бюджет.
     *
     * <p>Обработчик прогресса получает число выполненных основных попыток с момента предыдущего уведомления.
     * Уведомления выполняются в потоке расчёта.
     */
    public PixelBuffer renderBuffer(
            RenderConfig config, RandomGenerator random, long iterationCount, LongConsumer onProgress) {
        validateArguments(config, random);

        if (iterationCount <= 0) {
            throw new IllegalArgumentException("Iteration count must be positive");
        }

        if (onProgress == null) {
            throw new IllegalArgumentException("Progress handler must not be null");
        }

        PixelBuffer buffer = new PixelBuffer(config.width(), config.height());
        Viewport viewport = new Viewport(config.width(), config.height());
        List<FlameTransform> transforms = config.transforms();

        Point point = randomPoint(random);
        double colorPosition = random.nextDouble();
        int warmupRemaining = WARMUP_STEPS;
        boolean encounteredInvalidPoint = false;

        long progressInterval = Math.max(1, iterationCount / FULL_PROGRESS);
        long reported = 0;

        for (long step = -WARMUP_STEPS; step < iterationCount; step++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException("Rendering was interrupted");
            }

            if (step >= 0 && step - reported >= progressInterval) {
                onProgress.accept(step - reported);
                reported = step;
            }

            FlameTransform transform = transforms.get(random.nextInt(transforms.size()));

            point = transform.apply(point, random);
            colorPosition = (colorPosition + transform.colorPosition()) * COLOR_BLEND;

            if (!isFinite(point)) {
                encounteredInvalidPoint = true;
                point = randomPoint(random);
                colorPosition = random.nextDouble();
                warmupRemaining = WARMUP_STEPS;
                continue;
            }

            if (warmupRemaining > 0) {
                warmupRemaining--;
                continue;
            }

            plot(point, colorPosition, config.palette(), viewport, buffer);
        }

        onProgress.accept(iterationCount - reported);

        if (encounteredInvalidPoint) {
            LOG.warn("Non-finite coordinates encountered; trajectories were restarted. "
                    + "Some rendering attempts produced no samples.");
        }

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

    private LongConsumer createProgressLogger(long total) {
        return new LongConsumer() {
            private long completed;
            private int nextProgress = PROGRESS_STEP;

            @Override
            public void accept(long increment) {
                completed += increment;
                nextProgress = logProgress(completed, total, nextProgress);
            }
        };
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
