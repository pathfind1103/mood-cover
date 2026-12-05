package academy.moodcover.cli;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.service.MoodCoverApplicationService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;

/** Получает параметры CLI и передаёт их сервису генерации изображения. */
@CommandLine.Command(name = "mood-cover", mixinStandardHelpOptions = true, version = "mood-cover 1.0.0")
public class MoodCoverCommand implements Callable<Integer> {
    @CommandLine.Mixin
    private RenderArguments arguments = new RenderArguments();

    @Nullable
    @CommandLine.Option(names = "--output", description = "Путь к PNG-файлу")
    private Path outputPath;

    @Nullable
    @CommandLine.Option(names = "--threads", description = "Число потоков рендеринга")
    private Integer threads;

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
        ConfigOverrides overrides = arguments.createOverrides(outputPath, threads);

        Path savedPath = applicationService.run(overrides, arguments.getConfigPath());

        var output = commandSpec.commandLine().getOut();
        output.println("PNG saved to " + savedPath.toAbsolutePath());
        output.flush();

        return CommandLine.ExitCode.OK;
    }
}
