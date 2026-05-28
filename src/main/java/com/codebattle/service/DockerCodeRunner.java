package com.codebattle.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class DockerCodeRunner {

    public record RunResult(
        String stdout,
        String stderr,
        int exitCode,
        boolean timedOut
    ) {
        public boolean isCompilationError() { return exitCode == 2; }
        public boolean isTimedOut()         { return timedOut || exitCode == 124; }
        public boolean isRuntimeError()     { return !isCompilationError() && !isTimedOut() && exitCode != 0; }
    }

    public RunResult run(String code, String input, int timeLimitSec, int memoryLimitMb)
            throws IOException, InterruptedException {

        String codeBase64 = Base64.getEncoder().encodeToString(code.getBytes(StandardCharsets.UTF_8));

        ProcessBuilder pb = new ProcessBuilder(
            "docker", "run", "--rm", "-i",
            "--network", "none",
            "--memory", memoryLimitMb + "m",
            "--memory-swap", memoryLimitMb + "m",
            "--cpus", "0.5",
            "--pids-limit", "50",
            "-e", "JAVA_CODE=" + codeBase64,
            "codebattle-runner:latest"
        );

        Process process = pb.start();

        Thread stdinWriter = new Thread(() -> {
            try (var out = process.getOutputStream()) {
                if (input != null && !input.isEmpty()) {
                    out.write(input.getBytes(StandardCharsets.UTF_8));
                }
            } catch (IOException ignored) {}
        });
        stdinWriter.start();

        String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);

        boolean finished = process.waitFor(timeLimitSec + 10L, TimeUnit.SECONDS);
        stdinWriter.join(500);

        if (!finished) {
            process.destroyForcibly();
            return new RunResult("", "Time limit exceeded", 124, true);
        }
        return new RunResult(stdout.trim(), stderr.trim(), process.exitValue(), false);
    }
}
