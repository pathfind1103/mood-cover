package academy.moodcover.transform.variation;

import academy.moodcover.exception.UserInputException;
import java.util.Locale;

/** Поддерживаемые нелинейные функции. Связывает имена из настроек с реализациями преобразований. */
public enum VariationType {
    SPHERICAL("spherical"),
    SWIRL("swirl"),
    DISC("disc"),
    JULIA("julia");

    private final String name;

    VariationType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Создаёт реализацию выбранной функции. */
    public Variation create() {
        return switch (this) {
            case SPHERICAL -> new SphericalVariation();
            case SWIRL -> new SwirlVariation();
            case DISC -> new DiscVariation();
            case JULIA -> new JuliaVariation();
        };
    }

    /** Находит функцию по имени без учёта регистра. Название disk также принимается для disc. */
    public static VariationType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new UserInputException("Transformation name must not be null or blank");
        }

        String normalizedName = name.strip().toLowerCase(Locale.ROOT);

        if ("disk".equals(normalizedName)) {
            normalizedName = "disc";
        }

        for (VariationType type : values()) {
            if (type.name.equals(normalizedName)) {
                return type;
            }
        }

        throw new UserInputException("Unknown transformation: %s".formatted(name));
    }
}
