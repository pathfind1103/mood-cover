package academy.moodcover;

import academy.moodcover.cli.MoodCoverCommand;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.output.PngWriter;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.render.ImageConverter;
import academy.moodcover.service.MoodCoverApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

/** Создаёт компоненты приложения и запускает обработку CLI. */
public final class Main {
    private static final Logger LOG = LoggerFactory.getLogger(Main.class);
    private static final int FAILURE_EXIT_CODE = 1;

    private Main() {}

    public static void main(String[] args) {
        JsonConfigLoader configLoader = new JsonConfigLoader(new ObjectMapper());

        ConfigResolver configResolver = new ConfigResolver();

        ImageConverter imageConverter = new ImageConverter();
        FlameRenderer renderer = new FlameRenderer(imageConverter);
        PngWriter pngWriter = new PngWriter();

        MoodCoverApplicationService applicationService =
                new MoodCoverApplicationService(configLoader, configResolver, renderer, pngWriter);

        MoodCoverCommand command = new MoodCoverCommand(applicationService);
        CommandLine commandLine = new CommandLine(command);

        commandLine.setExecutionExceptionHandler((exception, currentCommand, parseResult) -> {
            if (exception instanceof UserInputException) {
                var errorOutput = currentCommand.getErr();
                errorOutput.println("Error: " + exception.getMessage());
                errorOutput.flush();

                return CommandLine.ExitCode.USAGE;
            }

            LOG.error("Unexpected application error", exception);

            return FAILURE_EXIT_CODE;
        });

        int exitCode = commandLine.execute(args);
        System.exit(exitCode);
    }
}
