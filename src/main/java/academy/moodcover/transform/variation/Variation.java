package academy.moodcover.transform.variation;

import academy.moodcover.model.Point;
import java.util.random.RandomGenerator;

/** Преобразует точку на нелинейном этапе генерации. Для случайных вычислений используется переданный генератор. */
public interface Variation {
    Point apply(Point point, RandomGenerator randomGenerator);
}
