package academy.moodcover.palette;

import academy.moodcover.exception.UserInputException;
import academy.moodcover.model.RgbColor;
import java.util.List;
import java.util.Locale;

/** Именованные наборы опорных цветов. Все палитры используют плавное смешивание через GradientPalette. */
public enum PaletteType {
    WARM("warm"),
    COLD("cold"),
    NEON("neon"),
    PASTEL("pastel"),
    MONO("mono"),
    RAINBOW("rainbow");

    private static final List<RgbColor> WARM_COLORS =
            List.of(new RgbColor(0.15, 0.02, 0.12), new RgbColor(0.9, 0.15, 0.1), new RgbColor(1, 0.85, 0.3));

    private static final List<RgbColor> COLD_COLORS = List.of(
            new RgbColor(0.01, 0.07, 0.12),
            new RgbColor(0.02, 0.45, 0.5),
            new RgbColor(0.15, 0.85, 0.65),
            new RgbColor(0.7, 1, 0.9),
            new RgbColor(1, 1, 1));

    private static final List<RgbColor> NEON_COLORS =
            List.of(new RgbColor(0.95, 0.05, 0.65), new RgbColor(0.4, 0.05, 1), new RgbColor(0.05, 1, 0.85));

    private static final List<RgbColor> PASTEL_COLORS =
            List.of(new RgbColor(0.95, 0.7, 0.75), new RgbColor(0.75, 0.7, 0.95), new RgbColor(0.7, 0.9, 0.85));

    private static final List<RgbColor> MONO_COLORS = List.of(new RgbColor(0, 0, 0), new RgbColor(1, 1, 1));

    private static final List<RgbColor> RAINBOW_COLORS = List.of(
            new RgbColor(1, 0.05, 0.05),
            new RgbColor(1, 0.45, 0.02),
            new RgbColor(1, 0.95, 0.05),
            new RgbColor(0.05, 1, 0.15),
            new RgbColor(0.05, 0.9, 1),
            new RgbColor(0.1, 0.2, 1),
            new RgbColor(0.7, 0.05, 1));

    private final String name;

    PaletteType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Создаёт градиентную палитру с выбранным набором цветов. */
    public Palette create() {
        List<RgbColor> colors =
                switch (this) {
                    case WARM -> WARM_COLORS;
                    case COLD -> COLD_COLORS;
                    case NEON -> NEON_COLORS;
                    case PASTEL -> PASTEL_COLORS;
                    case MONO -> MONO_COLORS;
                    case RAINBOW -> RAINBOW_COLORS;
                };

        return new GradientPalette(colors);
    }

    /** Находит палитру по имени без учёта регистра. */
    public static PaletteType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new UserInputException("Palette name must not be null or blank");
        }

        String normalizedName = name.strip().toLowerCase(Locale.ROOT);

        for (PaletteType type : values()) {
            if (type.name.equals(normalizedName)) {
                return type;
            }
        }

        throw new UserInputException("Unknown palette: %s".formatted(name));
    }
}
