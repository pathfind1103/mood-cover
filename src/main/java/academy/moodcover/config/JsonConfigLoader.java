package academy.moodcover.config;

import academy.moodcover.exception.UserInputException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;

/** Читает параметры генерации из JSON-файла. Объединение с CLI и пресетом выполняется отдельно. */
public class JsonConfigLoader {
    private final ObjectReader reader;

    public JsonConfigLoader(ObjectMapper objectMapper) {
        if (objectMapper == null) {
            throw new IllegalArgumentException("Object mapper must not be null");
        }

        ObjectMapper configuredMapper = objectMapper.copy();

        configuredMapper
                .coercionConfigFor(LogicalType.Integer)
                .setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail);

        this.reader = configuredMapper
                .readerFor(ConfigOverrides.class)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .with(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }

    public ConfigOverrides load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Config path must not be null");
        }

        if (!Files.isRegularFile(path)) {
            throw new UserInputException("Config path must point to an existing regular file: %s".formatted(path));
        }

        try (InputStream input = Files.newInputStream(path)) {
            @Nullable ConfigOverrides config = reader.readValue(input);

            if (config == null) {
                throw new UserInputException("Config must be a JSON object: %s".formatted(path));
            }

            return config;
        } catch (JsonProcessingException exception) {
            throw new UserInputException(
                    "Invalid JSON config '%s': %s".formatted(path, describeError(exception)), exception);
        } catch (NoSuchFileException | AccessDeniedException exception) {
            throw new UserInputException("Cannot read config file: %s".formatted(path), exception);
        }
    }

    private String describeError(JsonProcessingException exception) {
        if (exception instanceof JsonMappingException mappingException) {
            for (JsonMappingException.Reference reference : mappingException.getPath()) {
                @Nullable String field = reference.getFieldName();

                if (field != null) {
                    return "Field '%s': %s".formatted(field, exception.getOriginalMessage());
                }
            }
        }

        return exception.getOriginalMessage();
    }
}
