package com.example.Backend.services.ssh;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.example.Backend.config.SshProperties;

import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;

@Component
public class SshjRemoteExecutor implements SshRemoteExecutor {

    @Override
    public SshResult execute(String host, String remoteCommand, SshProperties ssh) throws IOException {
        try (SSHClient client = new SSHClient()) {
            if (!ssh.isStrictHostKeyChecking()) {
                client.addHostKeyVerifier(new PromiscuousVerifier());
            }
            int connectMs = ssh.getConnectTimeoutSec() * 1000;
            int commandMs = ssh.getCommandTimeoutSec() * 1000;
            probeTcpConnect(host, ssh.getPort(), connectMs);
            client.setTimeout(commandMs);
            client.connect(host, ssh.getPort());
            authenticate(client, ssh);

            try (Session session = client.startSession();
                 Session.Command cmd = session.exec(remoteCommand)) {
                cmd.join(ssh.getCommandTimeoutSec(), TimeUnit.SECONDS);
                byte[] stdout = cmd.getInputStream().readAllBytes();
                byte[] stderr = cmd.getErrorStream().readAllBytes();
                Integer exit = cmd.getExitStatus();
                if (exit == null) {
                    throw new IOException("SSH command timed out after " + ssh.getCommandTimeoutSec() + "s on " + host);
                }

                String out = new String(stdout, StandardCharsets.UTF_8);
                if (stderr.length > 0) {
                    String err = new String(stderr, StandardCharsets.UTF_8).trim();
                    if (!err.isBlank()) {
                        out = out.isBlank() ? err : out + System.lineSeparator() + err;
                    }
                }
                return new SshResult(exit, out.trim());
            }
        }
    }

    private static void probeTcpConnect(String host, int port, int connectMs) throws IOException {
        try (Socket probe = new Socket()) {
            probe.connect(new InetSocketAddress(host, port), connectMs);
        } catch (java.net.SocketTimeoutException e) {
            throw new IOException("Connection timed out: connect", e);
        }
    }

    private static void authenticate(SSHClient client, SshProperties ssh) throws IOException {
        String user = ssh.getUser().trim();
        String keyPath = ssh.getPrivateKeyPath();
        if (keyPath != null && !keyPath.isBlank()) {
            Path path = Path.of(keyPath.trim());
            if (!Files.isRegularFile(path)) {
                throw new IOException("SSH private key not found: " + path);
            }
            client.authPublickey(user, path.toString());
            return;
        }
        client.authPassword(user, ssh.getPassword());
    }
}
