package academy.moodcover.render;

import academy.moodcover.config.RenderConfig;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.LongConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Распределяет общий бюджет попыток между независимыми траекториями. Каждая задача использует собственные генератор
 * случайных чисел и буфер. Результаты объединяются последовательно в порядке создания задач.
 */
public class ParallelFlameRenderer {
    private static final Logger LOG = LoggerFactory.getLogger(ParallelFlameRenderer.class);

    private static final int PROGRESS_STEP = 10;
    private static final int FULL_PROGRESS = 100;

    private final FlameRenderer renderer;
    private final ImageConverter imageConverter;

    public ParallelFlameRenderer(FlameRenderer renderer, ImageConverter imageConverter) {
        if (renderer == null) {
            throw new IllegalArgumentException("Flame renderer must not be null");
        }

        if (imageConverter == null) {
            throw new IllegalArgumentException("Image converter must not be null");
        }

        this.renderer = renderer;
        this.imageConverter = imageConverter;
    }

    /** Генерирует изображение с указанным числом потоков и выводом общего прогресса. */
    public BufferedImage render(RenderConfig config, long seed, int threads) {
        return render(config, seed, threads, true);
    }

    /**
     * Генерирует изображение, распределяя общий бюджет между рабочими задачами. Вывод прогресса можно отключить для
     * измерений benchmark.
     */
    public BufferedImage render(RenderConfig config, long seed, int threads, boolean reportProgress) {
        if (config == null) {
            throw new IllegalArgumentException("Render config must not be null");
        }

        if (threads <= 0) {
            throw new IllegalArgumentException("Thread count must be positive");
        }

        int workerCount = (int) Math.min((long) threads, config.iterationCount());
        LongConsumer onProgress = createProgressHandler(config.iterationCount(), reportProgress);

        if (reportProgress) {
            LOG.info("Rendering with {} worker(s)", workerCount);
        }

        PixelBuffer buffer;

        if (workerCount == 1) {
            buffer = renderer.renderBuffer(config, new Random(seed), config.iterationCount(), onProgress);
        } else {
            buffer = renderParallelBuffer(config, seed, workerCount, onProgress);
        }

        return imageConverter.toImage(buffer);
    }

    private PixelBuffer renderParallelBuffer(RenderConfig config, long seed, int workerCount, LongConsumer onProgress) {
        Deque<Future<PixelBuffer>> futures = new ArrayDeque<>(workerCount);

        try (ExecutorService executor = Executors.newFixedThreadPool(workerCount)) {
            try {
                submitTasks(executor, futures, config, seed, workerCount, onProgress);

                return mergeBuffers(futures);
            } finally {
                for (Future<PixelBuffer> future : futures) {
                    future.cancel(true);
                }

                executor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Parallel rendering was interrupted", exception);
        } catch (ExecutionException exception) {
            throw new IllegalStateException("Rendering task failed", exception.getCause());
        }
    }

    private void submitTasks(
            ExecutorService executor,
            Deque<Future<PixelBuffer>> futures,
            RenderConfig config,
            long seed,
            int workerCount,
            LongConsumer onProgress) {
        long iterationsPerWorker = config.iterationCount() / workerCount;
        long remainder = config.iterationCount() % workerCount;
        Random seedGenerator = new Random(seed);

        for (int index = 0; index < workerCount; index++) {
            long iterations = iterationsPerWorker + (index < remainder ? 1 : 0);
            long workerSeed = index == 0 ? seed : seedGenerator.nextLong();

            Future<PixelBuffer> future = executor.submit(
                    () -> renderer.renderBuffer(config, new Random(workerSeed), iterations, onProgress));

            futures.addLast(future);
        }
    }

    private PixelBuffer mergeBuffers(Deque<Future<PixelBuffer>> futures)
            throws InterruptedException, ExecutionException {
        PixelBuffer result = futures.removeFirst().get();

        while (!futures.isEmpty()) {
            PixelBuffer buffer = futures.removeFirst().get();
            result.merge(buffer);
        }

        return result;
    }

    private LongConsumer createProgressHandler(long total, boolean reportProgress) {
        if (!reportProgress) {
            return ignored -> {};
        }

        return new LongConsumer() {
            private long completed;
            private int nextProgress = PROGRESS_STEP;

            @Override
            public synchronized void accept(long increment) {
                completed += increment;

                int progress = (int) ((double) completed / (double) total * FULL_PROGRESS);

                if (progress < nextProgress) {
                    return;
                }

                LOG.info("Rendering progress: {}%", progress);

                nextProgress = (progress / PROGRESS_STEP + 1) * PROGRESS_STEP;
            }
        };
    }
}
