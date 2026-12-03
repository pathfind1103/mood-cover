package academy.moodcover.config;

/** Название нелинейной функции и её вес из CLI или JSON. Значения проверяются после выбора списка в ConfigResolver. */
public record FunctionSpec(String name, double weight) {}
