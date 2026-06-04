package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class WindowsMetricsScriptBuilderTest {

    @Test
    void buildLocalEncodedScript_collectsCimLocallyWithoutWinRm() {
        String encoded = WindowsMetricsScriptBuilder.buildLocalEncodedScript("ws01.lab.local");
        byte[] raw = Base64.getDecoder().decode(encoded);
        String script = new String(raw, StandardCharsets.UTF_16LE);

        assertTrue(script.contains("Get-CimInstance Win32_Processor"));
        assertFalse(script.contains("Invoke-Command"),
                "SSH path must run metrics locally on the target");
        assertFalse(script.contains("Test-Connection"));
    }

    @Test
    void buildRemotePowerShellCommand_usesEncodedCommand() {
        String cmd = WindowsMetricsScriptBuilder.buildRemotePowerShellCommand("lab-dc.lab.local");
        assertTrue(cmd.startsWith("powershell.exe -NoProfile -NonInteractive -EncodedCommand "));
    }
}
