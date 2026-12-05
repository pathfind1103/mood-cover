package academy.moodcover.cli;

import academy.moodcover.config.ConfigOverrides;
import academy.moodcover.service.BenchmarkService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import picocli.CommandLine;

/** Получает параметры benchmark и запускает сравнение времени рендеринга. */
@CommandLine.Command(
        name = "benchmark",
        description = "Сравнение времени рендеринга для разных чисел потоков",
        mixinStandardHelpOptions = true,
        version = "mood-cover 1.0.0")
public class BenchmarkCommand implements Callable<Integer> {
    @CommandLine.Mixin
    private RenderArguments arguments = new RenderArguments();

    @CommandLine.Option(
            names = "--threads",
            arity = "1",
            split = ",",
            defaultValue = "1,2,4,8",
            description = "Числа потоков через запятую, по умолчанию: ${DEFAULT-VALUE}")
    private List<Integer> threadCounts = new ArrayList<>();

    @CommandLine.Option(
            names = "--output",
            defaultValue = "benchmark.md",
            description = "Путь к Markdown-отчёту, по умолчанию: ${DEFAULT-VALUE}")
    private Path outputPath = Path.of("benchmark.md");

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec commandSpec = CommandLine.Model.CommandSpec.create();

    private final BenchmarkService benchmarkService;

    public BenchmarkCommand(BenchmarkService benchmarkService) {
        if (benchmarkService == null) {
            throw new IllegalArgumentException("Benchmark service must not be null");
        }

        this.benchmarkService = benchmarkService;
    }

    @Override
    public Integer call() throws IOException {
        ConfigOverrides overrides = arguments.createOverrides(null, null);

        Path reportPath = benchmarkService.run(overrides, arguments.getConfigPath(), threadCounts, outputPath);

        var output = commandSpec.commandLine().getOut();
        output.println("Benchmark report saved to " + reportPath);
        output.flush();

        return CommandLine.ExitCode.OK;
    }
}
