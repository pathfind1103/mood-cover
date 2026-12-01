package academy.moodcover.preset;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.FunctionSpec;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.palette.PaletteType;
import academy.moodcover.transform.AffineTransform;
import java.util.List;
import java.util.Locale;

/** Пресеты настроения с заготовками параметров генерации. Значения могут быть переопределены через JSON и CLI. */
public enum MoodPreset {
    CHILL("chill"),
    ENERGY("energy"),
    FOCUS("focus"),
    PARTY("party");

    private static final int DEFAULT_WIDTH = 1920;
    private static final int DEFAULT_HEIGHT = 1080;

    private static final ConfigOverrides CHILL_DEFAULTS = defaults(
            "chill",
            2500L,
            PaletteType.WARM,
            List.of(
                    new FunctionSpec("spherical", 0.5),
                    new FunctionSpec("swirl", 0.3),
                    new FunctionSpec("disc", 0.2),
                    new FunctionSpec("julia", 0.4)),
            List.of(
                    new AffineTransform(0.5, 0, 0, 0, 0.5, 0),
                    new AffineTransform(-0.4, 0.3, 0.2, 0.3, 0.4, -0.1),
                    new AffineTransform(0.3, -0.5, -0.2, 0.5, 0.3, 0.1)));

    private static final ConfigOverrides ENERGY_DEFAULTS = defaults(
            "energy",
            2500L,
            PaletteType.NEON,
            List.of(
                    new FunctionSpec("spherical", 0.15),
                    new FunctionSpec("swirl", 1.0),
                    new FunctionSpec("disc", 0.1),
                    new FunctionSpec("julia", 0.45)),
            List.of(
                    new AffineTransform(0.45, -0.25, 0.15, 0.25, 0.45, -0.1),
                    new AffineTransform(-0.35, 0.35, -0.2, 0.35, 0.35, 0.15),
                    new AffineTransform(0.3, 0.4, 0.1, -0.4, 0.3, 0.2)));

    private static final ConfigOverrides FOCUS_DEFAULTS = defaults(
            "focus",
            2500L,
            PaletteType.COLD,
            List.of(
                    new FunctionSpec("spherical", 0.15),
                    new FunctionSpec("swirl", 0.15),
                    new FunctionSpec("disc", 0.5),
                    new FunctionSpec("julia", 0.2)),
            List.of(
                    new AffineTransform(0.45, 0, -0.15, 0, 0.45, 0),
                    new AffineTransform(0.4, -0.15, 0.2, 0.15, 0.4, 0.1),
                    new AffineTransform(-0.35, 0.2, 0.1, 0.2, 0.35, -0.15)));

    private static final ConfigOverrides PARTY_DEFAULTS = defaults(
            "party",
            2500L,
            PaletteType.RAINBOW,
            List.of(
                    new FunctionSpec("spherical", 0.35),
                    new FunctionSpec("swirl", 0.45),
                    new FunctionSpec("disc", 0.7),
                    new FunctionSpec("julia", 0.55)),
            List.of(
                    new AffineTransform(0.45, 0, 0.55, 0, 0.45, 0),
                    new AffineTransform(0.225, -0.39, 0.275, 0.39, 0.225, 0.475),
                    new AffineTransform(-0.225, -0.39, -0.275, 0.39, -0.225, 0.475),
                    new AffineTransform(-0.45, 0, -0.55, 0, -0.45, 0),
                    new AffineTransform(-0.225, 0.39, -0.275, -0.39, -0.225, -0.475),
                    new AffineTransform(0.225, 0.39, 0.275, -0.39, 0.225, -0.475)));

    private final String name;

    MoodPreset(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Возвращает заготовку настроек для последующего объединения с JSON и CLI. */
    public ConfigOverrides getDefaults() {
        return switch (this) {
            case CHILL -> CHILL_DEFAULTS;
            case ENERGY -> ENERGY_DEFAULTS;
            case FOCUS -> FOCUS_DEFAULTS;
            case PARTY -> PARTY_DEFAULTS;
        };
    }

    /** Находит пресет по имени без учёта регистра. */
    public static MoodPreset fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new UserInputException("Preset name must not be null or blank");
        }

        String normalizedName = name.strip().toLowerCase(Locale.ROOT);

        for (MoodPreset preset : values()) {
            if (preset.name.equals(normalizedName)) {
                return preset;
            }
        }

        throw new UserInputException("Unknown preset: %s".formatted(name));
    }

    private static ConfigOverrides defaults(
            String preset,
            long iterations,
            PaletteType palette,
            List<FunctionSpec> functions,
            List<AffineTransform> affineParams) {
        return new ConfigOverrides(
                DEFAULT_WIDTH,
                DEFAULT_HEIGHT,
                iterations,
                null,
                null,
                null,
                preset,
                palette.getName(),
                functions,
                affineParams);
    }
}
