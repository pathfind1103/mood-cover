package academy.moodcover;

import academy.moodcover.cli.BenchmarkCommand;
import academy.moodcover.cli.MoodCoverCommand;
import academy.moodcover.config.ConfigResolver;
import academy.moodcover.config.JsonConfigLoader;
import academy.moodcover.exception.UserInputException;
import academy.moodcover.output.BenchmarkReportWriter;
import academy.moodcover.output.PngWriter;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.render.ImageConverter;
import academy.moodcover.render.ParallelFlameRenderer;
import academy.moodcover.service.BenchmarkService;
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
        CommandLine commandLine = createCommandLine();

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

    private static CommandLine createCommandLine() {
        JsonConfigLoader configLoader = new JsonConfigLoader(new ObjectMapper());
        ConfigResolver configResolver = new ConfigResolver();

        ImageConverter imageConverter = new ImageConverter();
        FlameRenderer singleThreadRenderer = new FlameRenderer(imageConverter);

        ParallelFlameRenderer renderer = new ParallelFlameRenderer(singleThreadRenderer, imageConverter);

        PngWriter pngWriter = new PngWriter();
        BenchmarkReportWriter reportWriter = new BenchmarkReportWriter();

        MoodCoverApplicationService applicationService =
                new MoodCoverApplicationService(configLoader, configResolver, renderer, pngWriter);

        BenchmarkService benchmarkService =
                new BenchmarkService(configLoader, configResolver, renderer, pngWriter, reportWriter);

        CommandLine commandLine = new CommandLine(new MoodCoverCommand(applicationService));

        commandLine.addSubcommand("benchmark", new BenchmarkCommand(benchmarkService));

        return commandLine;
    }
}
