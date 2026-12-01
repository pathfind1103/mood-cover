package academy.moodcover.config;

import academy.moodcover.exception.UserInputException;

/** Название нелинейной функции и её вес, полученные из CLI или JSON. */
public record FunctionSpec(String name, double weight) {
    public FunctionSpec {
        if (name == null || name.isBlank()) {
            throw new UserInputException("Transformation name must not be null or blank");
        }

        if (!Double.isFinite(weight) || weight <= 0) {
            throw new UserInputException("Weight for transformation '%s' must be finite and positive".formatted(name));
        }
    }
}
