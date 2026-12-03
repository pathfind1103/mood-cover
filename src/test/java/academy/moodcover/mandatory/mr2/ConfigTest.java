package academy.moodcover.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.service.GenerationOptions;
import academy.moodcover.support.CliRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты: конфигурация. */
@DisplayName("MR2. Конфигурация")
class ConfigTest {
    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(strings = {"--width", "--height", "--iterations", "--threads"})
    @DisplayName("Значение <= 0 для \"{0}\" отклоняется")
    void nonPositiveNumbersAreRejected(String option) {
        for (int value : new int[] {0, -1}) {
            var result = CliRunner.run(tempDir, null, option, Integer.toString(value));

            assertEquals(2, result.exitCode(), result.toString());
            assertTrue(result.stderr().contains("positive"), result.toString());
        }
    }

    @Test
    @DisplayName("Пустой список трансформаций отклоняется")
    void emptyFunctionListIsRejected() throws IOException {
        Path configPath = tempDir.resolve("empty-functions.json");

        Files.writeString(configPath, """
        {
          "functions": []
        }
        """);

        var result = CliRunner.run(tempDir, null, "--config", configPath.toString());

        assertEquals(2, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("--functions"), result.toString());
        assertTrue(result.stderr().contains("must not be empty"), result.toString());
    }

    @Test
    @DisplayName("Неизвестная трансформация отклоняется с понятным сообщением")
    void unknownFunctionIsRejected() {
        var result = CliRunner.run(tempDir, null, "--functions", "spiral:1.0");

        assertEquals(2, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("Unknown transformation: spiral"), result.toString());
    }

    @Test
    @DisplayName("Файл вывода без расширения .png отклоняется")
    void outputWithoutPngExtensionIsRejected() {
        var result = CliRunner.run(tempDir, null, "--output", "result.jpg");

        assertEquals(2, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("Output file must have a .png extension"), result.toString());
    }

    @Test
    @DisplayName("Параметры читаются из JSON-конфига")
    void parametersAreReadFromJson() throws IOException {
        Path configPath = tempDir.resolve("config.json");

        Files.writeString(configPath, """
        {
          "width": 320,
          "height": 180,
          "iterations": 5000,
          "seed": 42,
          "threads": 2,
          "output": "custom.png"
        }
        """);

        GenerationOptions options = loadOptions(configPath);
        var config = options.renderConfig();

        assertEquals(320, config.width());
        assertEquals(180, config.height());
        assertEquals(5000L, config.iterationCount());
        assertEquals(42L, options.seed());
        assertEquals(2, options.threads());
        assertEquals(Path.of("custom.png"), options.outputPath());
    }

    @Test
    @DisplayName("Невалидный JSON отклоняется")
    void invalidJsonIsRejected() throws IOException {
        Path configPath = tempDir.resolve("invalid.json");

        Files.writeString(configPath, """
        {
          "width":
        }
        """);

        var result = CliRunner.run(tempDir, null, "--config", configPath.toString());

        assertEquals(2, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("Invalid JSON config"), result.toString());
    }

    @Test
    @DisplayName("Пропущенные в конфиге поля заполняются значениями по умолчанию")
    void defaultsFillTheGaps() throws IOException {
        Path configPath = tempDir.resolve("empty.json");
        Files.writeString(configPath, "{}");

        GenerationOptions options = loadOptions(configPath);
        var config = options.renderConfig();

        assertEquals(1920, config.width());
        assertEquals(1080, config.height());
        assertEquals(2500L, config.iterationCount());
        assertEquals(5L, options.seed());
        assertEquals(1, options.threads());
        assertEquals(Path.of("result.png"), options.outputPath());
        assertTrue(!config.transforms().isEmpty(), "Default transformations must not be empty");
    }

    @Test
    @DisplayName("CLI важнее конфига: JSON threads=2 плюс --threads 4 дают 4")
    void cliOverridesJson() throws IOException {
        Path configPath = tempDir.resolve("config.json");

        Files.writeString(configPath, """
    {
      "width": 320,
      "threads": 2
    }
    """);

        JsonConfigLoader loader = new JsonConfigLoader(new ObjectMapper());
        ConfigOverrides json = loader.load(configPath);

        ConfigOverrides cli = new ConfigOverrides(null, null, null, null, 4, null, null, null, null, null);

        GenerationOptions options = new ConfigResolver().resolve(cli, json);

        assertEquals(4, options.threads());
        assertEquals(320, options.renderConfig().width());

        var result = CliRunner.run(
                tempDir,
                null,
                "--config",
                configPath.toString(),
                "--threads",
                "4",
                "--height",
                "48",
                "--iterations",
                "120",
                "--output",
                "priority.png");

        assertEquals(0, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("using 1 thread instead of 4"), result.toString());
    }

    private GenerationOptions loadOptions(Path configPath) throws IOException {
        JsonConfigLoader loader = new JsonConfigLoader(new ObjectMapper());
        ConfigOverrides json = loader.load(configPath);

        ConfigOverrides cli = new ConfigOverrides(null, null, null, null, null, null, null, null, null, null);

        return new ConfigResolver().resolve(cli, json);
    }
}
