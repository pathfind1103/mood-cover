package academy.moodcover.cli;

import academy.moodcover.exception.UserInputException;
import academy.moodcover.transform.AffineTransform;
import java.util.Arrays;
import java.util.Iterator;
import picocli.CommandLine;

/** Преобразует запись a,b,c,d,e,f в аффинное преобразование. */
public class AffineTransformConverter implements CommandLine.ITypeConverter<AffineTransform> {

    private static final int COEFFICIENT_COUNT = 6;

    @Override
    public AffineTransform convert(String value) {
        if (value == null || value.isBlank()) {
            throw new UserInputException("Affine transform must have format a,b,c,d,e,f");
        }

        String[] parts = value.split(",", -1);

        if (parts.length != COEFFICIENT_COUNT) {
            throw new UserInputException(
                    "Affine transform must contain %d coefficients: %s".formatted(COEFFICIENT_COUNT, value));
        }

        Iterator<String> coefficients = Arrays.asList(parts).iterator();

        try {
            return new AffineTransform(
                    nextCoefficient(coefficients),
                    nextCoefficient(coefficients),
                    nextCoefficient(coefficients),
                    nextCoefficient(coefficients),
                    nextCoefficient(coefficients),
                    nextCoefficient(coefficients));
        } catch (IllegalArgumentException exception) {
            throw new UserInputException(
                    "Invalid affine transform '%s': coefficients must be finite numbers".formatted(value), exception);
        }
    }

    private double nextCoefficient(Iterator<String> coefficients) {
        return Double.parseDouble(coefficients.next().strip());
    }
}
