package com.example.Backend.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Extracts JSON metric payloads from mixed PowerShell/SSH stdout.
 */
public final class MetricsJsonParser {

    private static final Logger log = LoggerFactory.getLogger(MetricsJsonParser.class);

    private MetricsJsonParser() {}

    public static JsonNode parseJsonOutput(ObjectMapper objectMapper, String output, String logPrefix) {
        if (output == null || output.isBlank()) {
            return null;
        }
        String json = extractJsonLine(output);
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.warn("{} failed to parse JSON: {}", logPrefix, truncate(output));
            return null;
        }
    }

    /** PowerShell/SSH may prefix warnings; take last line that looks like JSON. */
    public static String extractJsonLine(String output) {
        String[] lines = output.split("\\R");
        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") && line.endsWith("}")) {
                return line;
            }
        }
        return output.trim();
    }

    public static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 500 ? value : value.substring(0, 500) + "...";
    }
}
