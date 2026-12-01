package academy.moodcover.cli;

import academy.moodcover.config.FunctionSpec;
import academy.moodcover.exception.UserInputException;
import picocli.CommandLine;

/** Преобразует одну запись name:weight в описание нелинейной функции. */
public class FunctionSpecConverter implements CommandLine.ITypeConverter<FunctionSpec> {

    @Override
    public FunctionSpec convert(String value) {
        if (value == null || value.isBlank()) {
            throw new UserInputException("Transformation must have format name:weight");
        }

        String[] parts = value.split(":", -1);

        if (parts.length != 2) {
            throw new UserInputException("Transformation must have format name:weight: %s".formatted(value));
        }

        String name = parts[0].strip();

        try {
            double weight = Double.parseDouble(parts[1].strip());

            return new FunctionSpec(name, weight);
        } catch (NumberFormatException exception) {
            throw new UserInputException(
                    "Invalid weight for transformation '%s': %s".formatted(name, parts[1]), exception);
        }
    }
}
