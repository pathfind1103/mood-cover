package academy.moodcover.cli;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.config.FunctionSpec;
import academy.moodcover.service.MoodCoverApplicationService;
import academy.moodcover.transform.AffineTransform;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;

/** Получает параметры CLI и передаёт их сервису запуска. */
@CommandLine.Command(
    name = "mood-cover",
    mixinStandardHelpOptions = true,
    version = "mood-cover 1.0.0"
)
public class MoodCoverCommand implements Callable<Integer> {
    @Nullable
    @CommandLine.Option(names = "--width")
    private Integer width;

    @Nullable
    @CommandLine.Option(names = "--height")
    private Integer height;

    @Nullable
    @CommandLine.Option(names = "--iterations")
    private Long iterations;

    @Nullable
    @CommandLine.Option(names = "--output")
    private Path outputPath;

    @Nullable
    @CommandLine.Option(names = "--threads")
    private Integer threads;

    @Nullable
    @CommandLine.Option(names = "--seed")
    private Long seed;

    @Nullable
    @CommandLine.Option(names = "--preset")
    private String preset;

    @Nullable
    @CommandLine.Option(names = "--palette")
    private String palette;

    @Nullable
    @CommandLine.Option(names = "--functions", arity = "1", split = ",", converter = FunctionSpecConverter.class)
    private List<FunctionSpec> functions;

    @Nullable
    @CommandLine.Option(names = "--affine-params", arity = "1", split = ";", converter = AffineTransformConverter.class)
    private List<AffineTransform> affineParams;

    @Nullable
    @CommandLine.Option(names = "--config")
    private Path configPath;

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec commandSpec = CommandLine.Model.CommandSpec.create();

    private final MoodCoverApplicationService applicationService;

    public MoodCoverCommand(MoodCoverApplicationService applicationService) {
        if (applicationService == null) {
            throw new IllegalArgumentException("MoodCover application service must not be null");
        }

        this.applicationService = applicationService;
    }

    @Override
    public Integer call() throws IOException {
        ConfigOverrides overrides = createOverrides();
        Path outputPath = applicationService.run(overrides, configPath);

        var output = commandSpec.commandLine().getOut();
        output.println("PNG saved to " + outputPath.toAbsolutePath());
        output.flush();

        return CommandLine.ExitCode.OK;
    }

    private ConfigOverrides createOverrides() {
        return new ConfigOverrides(
                width, height, iterations, outputPath, threads, seed, preset, palette, functions, affineParams);
    }
}
