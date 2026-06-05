package com.example.Backend.services.discovery;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.example.Backend.config.MonitoringProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.xbill.DNS.Name;
import org.xbill.DNS.Record;
import org.xbill.DNS.Type;
import org.xbill.DNS.ZoneTransferException;
import org.xbill.DNS.ZoneTransferIn;

@Service
@ConditionalOnProperty(name = "monitoring.discovery.dns.enabled", havingValue = "true")
public class DnsZoneDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(DnsZoneDiscoveryService.class);

    private final MonitoringProperties monitoringProperties;
    private final ObjectMapper objectMapper;
    private volatile boolean lastDiscoveryFailed;

    public DnsZoneDiscoveryService(MonitoringProperties monitoringProperties, ObjectMapper objectMapper) {
        this.monitoringProperties = monitoringProperties;
        this.objectMapper = objectMapper;
    }

    public boolean isLastDiscoveryFailed() {
        return lastDiscoveryFailed;
    }

    public List<DiscoveredTarget> discover() {
        MonitoringProperties.Discovery.Dns dns = monitoringProperties.getDiscovery().getDns();
        lastDiscoveryFailed = false;
        List<DnsRecord> records = discoverViaPowerShell(dns);
        if (records.isEmpty() && lastDiscoveryFailed) {
            lastDiscoveryFailed = false;
            records = discoverViaZoneTransfer(dns);
        }
        if (records.isEmpty() && lastDiscoveryFailed) {
            log.warn("DNS zone discovery failed for zone {}", dns.getZone());
            return List.of();
        }
        return mapRecords(records, dns);
    }

    List<DiscoveredTarget> mapRecords(List<DnsRecord> records, MonitoringProperties.Discovery.Dns dns) {
        List<Pattern> excludes = compileExcludePatterns(dns.getExcludePatterns());
        String cidr = dns.getSubnetCidr();
        List<DiscoveredTarget> out = new ArrayList<>();
        for (DnsRecord record : records) {
            if (record.fqdn() == null || record.fqdn().isBlank() || record.ip() == null || record.ip().isBlank()) {
                continue;
            }
            if (!SubnetCidrMatcher.matches(record.ip(), cidr)) {
                continue;
            }
            if (matchesExclude(record.name(), record.fqdn(), excludes)) {
                continue;
            }
            String id = DiscoveryIdSanitizer.sanitizeId(record.name() != null ? record.name() : record.fqdn());
            out.add(new DiscoveredTarget(id, record.fqdn().trim().toLowerCase(Locale.ROOT), record.ip().trim(), "dns"));
        }
        return out;
    }

    List<DiscoveredTarget> parseJsonRecords(String json, MonitoringProperties.Discovery.Dns dns) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            List<DnsRecord> records = new ArrayList<>();
            if (root.isArray()) {
                for (JsonNode node : root) {
                    records.add(new DnsRecord(
                            text(node, "name"),
                            text(node, "fqdn"),
                            text(node, "ip")));
                }
            } else if (root.isObject()) {
                records.add(new DnsRecord(
                        text(root, "name"),
                        text(root, "fqdn"),
                        text(root, "ip")));
            }
            return mapRecords(records, dns);
        } catch (Exception e) {
            log.warn("Failed to parse DNS discovery JSON: {}", e.getMessage());
            return List.of();
        }
    }

    private List<DnsRecord> discoverViaPowerShell(MonitoringProperties.Discovery.Dns dns) {
        Path script = resolveScriptPath(dns);
        if (script == null) {
            return List.of();
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-ExecutionPolicy", "Bypass",
                    "-File", script.toString(),
                    "-Zone", dns.getZone(),
                    "-ComputerName", dns.getServerHost(),
                    "-SubnetCidr", dns.getSubnetCidr());
            pb.redirectErrorStream(true);
            Process process = pb.start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line);
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                log.warn("DNS PowerShell discovery failed (exit {}): {}", exit, output);
                lastDiscoveryFailed = true;
                return List.of();
            }
            return parseJsonToRecords(output.toString());
        } catch (Exception e) {
            log.warn("DNS PowerShell discovery error: {}", e.getMessage());
            lastDiscoveryFailed = true;
            return List.of();
        }
    }

    private List<DnsRecord> discoverViaZoneTransfer(MonitoringProperties.Discovery.Dns dns) {
        try {
            ZoneTransferIn xfr = ZoneTransferIn.newAXFR(Name.fromString(dns.getZone()), dns.getServer(), null);
            xfr.run();
            List<DnsRecord> records = new ArrayList<>();
            for (Record record : xfr.getAXFR()) {
                if (record.getType() != Type.A) {
                    continue;
                }
                org.xbill.DNS.ARecord a = (org.xbill.DNS.ARecord) record;
                String fqdn = a.getName().toString(true);
                String shortName = a.getName().toString();
                if (shortName.endsWith(".")) {
                    shortName = shortName.substring(0, shortName.length() - 1);
                }
                int dot = shortName.indexOf('.');
                if (dot > 0) {
                    shortName = shortName.substring(0, dot);
                }
                records.add(new DnsRecord(shortName, fqdn, a.getAddress().getHostAddress()));
            }
            log.info("DNS AXFR discovery: {} A-records from {}", records.size(), dns.getZone());
            return records;
        } catch (ZoneTransferException e) {
            log.warn("DNS AXFR not available for {}: {}", dns.getZone(), e.getMessage());
            lastDiscoveryFailed = true;
            return List.of();
        } catch (Exception e) {
            log.warn("DNS AXFR discovery failed: {}", e.getMessage());
            lastDiscoveryFailed = true;
            return List.of();
        }
    }

    private List<DnsRecord> parseJsonToRecords(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            List<DnsRecord> records = new ArrayList<>();
            if (root.isArray()) {
                for (JsonNode node : root) {
                    records.add(new DnsRecord(text(node, "name"), text(node, "fqdn"), text(node, "ip")));
                }
            } else if (root.isObject()) {
                records.add(new DnsRecord(text(root, "name"), text(root, "fqdn"), text(root, "ip")));
            }
            return records;
        } catch (Exception e) {
            log.warn("Failed to parse DNS JSON: {}", e.getMessage());
            return List.of();
        }
    }

    private Path resolveScriptPath(MonitoringProperties.Discovery.Dns dns) {
        String configured = dns.getScriptPath();
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured);
        }
        Path relative = Path.of("scripts", "discover-dns-zone.ps1");
        if (relative.toFile().exists()) {
            return relative.toAbsolutePath();
        }
        Path fromBackend = Path.of("CoursePaper", "Backend", "scripts", "discover-dns-zone.ps1");
        if (fromBackend.toFile().exists()) {
            return fromBackend.toAbsolutePath();
        }
        log.warn("discover-dns-zone.ps1 not found; skipping PowerShell DNS discovery");
        return null;
    }

    private static List<Pattern> compileExcludePatterns(String raw) {
        List<Pattern> patterns = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return patterns;
        }
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                patterns.add(Pattern.compile(trimmed, Pattern.CASE_INSENSITIVE));
            }
        }
        return patterns;
    }

    private static boolean matchesExclude(String name, String fqdn, List<Pattern> excludes) {
        String n = name != null ? name : "";
        String f = fqdn != null ? fqdn : "";
        for (Pattern pattern : excludes) {
            if (pattern.matcher(n).find() || pattern.matcher(f).find()) {
                return true;
            }
        }
        return false;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : null;
    }

    record DnsRecord(String name, String fqdn, String ip) {}
}
