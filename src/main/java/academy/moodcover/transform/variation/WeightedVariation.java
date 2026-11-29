package academy.moodcover.transform.variation;

/**
 * Нелинейное преобразование и его положительный конечный вес. Вес определяет вклад результата функции в общую сумму
 * преобразований.
 */
public record WeightedVariation(Variation variation, double weight) {
    public WeightedVariation {
        if (variation == null) {
            throw new IllegalArgumentException("Variation must not be null");
        }

        if (!Double.isFinite(weight) || weight <= 0) {
            throw new IllegalArgumentException("Variation weight must be finite and positive");
        }
    }
}
