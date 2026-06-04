package com.example.Backend.services.process;

import java.io.IOException;
import java.util.List;

public interface ProcessRunner {

    ProcessResult run(List<String> command, long timeoutSec) throws IOException, InterruptedException;

    record ProcessResult(int exitCode, String output) {}
}
