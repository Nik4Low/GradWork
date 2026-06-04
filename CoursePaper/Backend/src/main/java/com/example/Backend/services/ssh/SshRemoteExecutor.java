package com.example.Backend.services.ssh;

import java.io.IOException;

import com.example.Backend.config.SshProperties;

public interface SshRemoteExecutor {

    record SshResult(int exitCode, String output) {}

    SshResult execute(String host, String remoteCommand, SshProperties ssh) throws IOException;
}
