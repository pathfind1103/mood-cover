package academy.moodcover.palette;

import academy.moodcover.model.RgbColor;
import java.util.List;

/** Палитра с плавными переходами между равномерно расположенными опорными цветами. */
public class GradientPalette implements Palette {
    private static final int MIN_COLOR_COUNT = 2;

    private final List<RgbColor> colors;

    public GradientPalette(List<RgbColor> colors) {
        if (colors == null || colors.size() < MIN_COLOR_COUNT) {
            throw new IllegalArgumentException("Palette must contain at least two colors");
        }

        this.colors = List.copyOf(colors);
    }

    @Override
    public RgbColor colorAt(double position) {
        if (!Double.isFinite(position) || position < 0 || position > 1) {
            throw new IllegalArgumentException("Color position must be finite and between 0 and 1");
        }

        double scaledPosition = position * (colors.size() - 1);
        int leftIndex = (int) scaledPosition;

        if (leftIndex == colors.size() - 1) {
            return colors.get(leftIndex);
        }

        RgbColor left = colors.get(leftIndex);
        RgbColor right = colors.get(leftIndex + 1);

        double fraction = scaledPosition - leftIndex;

        return new RgbColor(
                interpolate(left.red(), right.red(), fraction),
                interpolate(left.green(), right.green(), fraction),
                interpolate(left.blue(), right.blue(), fraction));
    }

    private double interpolate(double from, double to, double fraction) {
        return from + (to - from) * fraction;
    }
}
