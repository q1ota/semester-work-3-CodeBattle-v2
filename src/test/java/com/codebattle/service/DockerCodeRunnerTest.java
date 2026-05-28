package com.codebattle.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class DockerCodeRunnerTest {

    @Test
    void runResult_exitCode0_notAnError() {
        var result = new DockerCodeRunner.RunResult("hello", "", 0, false);

        assertThat(result.isCompilationError()).isFalse();
        assertThat(result.isTimedOut()).isFalse();
        assertThat(result.isRuntimeError()).isFalse();
        assertThat(result.stdout()).isEqualTo("hello");
    }

    @Test
    void runResult_exitCode2_isCompilationError() {
        var result = new DockerCodeRunner.RunResult("", "error: ';' expected", 2, false);

        assertThat(result.isCompilationError()).isTrue();
        assertThat(result.isTimedOut()).isFalse();
        assertThat(result.isRuntimeError()).isFalse();
    }

    @Test
    void runResult_timedOut_isTimedOut() {
        var result = new DockerCodeRunner.RunResult("", "", 124, true);

        assertThat(result.isTimedOut()).isTrue();
        assertThat(result.isCompilationError()).isFalse();
        assertThat(result.isRuntimeError()).isFalse();
    }

    @Test
    void runResult_exitCode124WithoutFlag_isTimedOut() {
        // exit code 124 from `timeout` command even if timedOut flag wasn't set
        var result = new DockerCodeRunner.RunResult("", "", 124, false);

        assertThat(result.isTimedOut()).isTrue();
    }

    @Test
    void runResult_exitCode1_isRuntimeError() {
        var result = new DockerCodeRunner.RunResult("", "NullPointerException", 1, false);

        assertThat(result.isRuntimeError()).isTrue();
        assertThat(result.isCompilationError()).isFalse();
        assertThat(result.isTimedOut()).isFalse();
    }

    @Test
    void runResult_nonZeroNon2_isRuntimeError() {
        var result = new DockerCodeRunner.RunResult("", "SIGSEGV", 139, false);

        assertThat(result.isRuntimeError()).isTrue();
    }
}
