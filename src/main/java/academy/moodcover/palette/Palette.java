package academy.moodcover.palette;

import academy.moodcover.model.RgbColor;

/** Преобразует позицию от 0 до 1 в RGB-цвет. */
public interface Palette {
    RgbColor colorAt(double position);
}
