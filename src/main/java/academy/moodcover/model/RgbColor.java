package academy.moodcover.model;

/** RGB-цвет с конечными компонентами в диапазоне от 0 до 1. */
public record RgbColor(double red, double green, double blue) {
    public RgbColor {
        for (double component : new double[] {red, green, blue}) {
            if (!Double.isFinite(component) || component < 0 || component > 1) {
                throw new IllegalArgumentException("RGB components must be finite and between 0 and 1");
            }
        }
    }
}
