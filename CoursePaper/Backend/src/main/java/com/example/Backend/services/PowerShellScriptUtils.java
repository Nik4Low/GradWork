package com.example.Backend.services;

/**
 * Shared helpers for building PowerShell scripts executed on Windows hosts via SSH.
 */
public final class PowerShellScriptUtils {

    private PowerShellScriptUtils() {}

    static String psQuote(String value) {
        if (value == null) {
            return "''";
        }
        return "'" + value.replace("'", "''") + "'";
    }
}
