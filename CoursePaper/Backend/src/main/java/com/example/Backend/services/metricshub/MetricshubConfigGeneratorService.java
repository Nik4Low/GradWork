package com.example.Backend.services.metricshub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import com.example.Backend.services.monitoring.MonitoringTargetFilter;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@Service
@ConditionalOnProperty(name = "monitoring.transport", havingValue = "metricshub")
public class MetricshubConfigGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(MetricshubConfigGeneratorService.class);

    private final StationTargetRepo stationTargetRepo;
    private final MetricshubProperties metricshubProperties;
    private final AtomicReference<String> lastResourceHash = new AtomicReference<>("");
    private volatile Instant lastReloadAt = Instant.EPOCH;

    public MetricshubConfigGeneratorService(StationTargetRepo stationTargetRepo,
                                            MetricshubProperties metricshubProperties) {
        this.stationTargetRepo = stationTargetRepo;
        this.metricshubProperties = metricshubProperties;
    }

    public boolean syncIfChanged() {
        List<StationTarget> targets = stationTargetRepo.findAllByEnabledTrue().stream()
                .filter(MonitoringTargetFilter::isMonitorableTarget)
                .sorted(Comparator.comparing(StationTarget::getId))
                .collect(Collectors.toList());
        String resourceBlock = buildResourcesYaml(targets);
        String hash = Integer.toHexString(resourceBlock.hashCode());
        if (hash.equals(lastResourceHash.get())) {
            return false;
        }
        try {
            String yaml = buildFullYaml(resourceBlock);
            Path output = Path.of(metricshubProperties.getConfigOutputPath());
            Files.createDirectories(output.getParent());
            Files.writeString(output, yaml, StandardCharsets.UTF_8);
            lastResourceHash.set(hash);
            log.info("MetricsHub config updated: {} enabled targets -> {}", targets.size(), output);
            maybeReloadAgent();
            return true;
        } catch (IOException e) {
            log.warn("Failed to write MetricsHub config: {}", e.getMessage());
            return false;
        }
    }

    String buildResourcesYaml(List<StationTarget> targets) {
        StringBuilder sb = new StringBuilder();
        for (StationTarget target : targets) {
            String id = target.getId();
            if (id == null || id.isBlank()) {
                continue;
            }
            String sshHost = connectionSshHost(target);
            String hostLabel = id.toUpperCase(Locale.ROOT);
            sb.append("      ").append(id).append(":\n");
            sb.append("        attributes:\n");
            sb.append("          host.name: ").append(hostLabel).append("\n");
            sb.append("          host.type: win\n");
            sb.append("        protocols:\n");
            sb.append("          ssh:\n");
            sb.append("            hostname: ").append(sshHost).append("\n");
            sb.append("            port: 22\n");
            sb.append("            timeout: 60\n");
            sb.append("            username: ${MONITORING_SSH_USER}\n");
            sb.append("            password: ${MONITORING_SSH_PASSWORD}\n");
            sb.append("        connectors: [ '+MchsWindowsSsh', '+DiskPart', '!Windows', '!#system' ]\n");
            sb.append("\n");
        }
        return sb.toString();
    }

    String buildFullYaml(String resourcesBlock) throws IOException {
        Path templatePath = resolveTemplatePath();
        String template = Files.readString(templatePath, StandardCharsets.UTF_8);
        String yaml = template.contains("${GENERATED_RESOURCES}")
                ? template.replace("${GENERATED_RESOURCES}", resourcesBlock.stripTrailing())
                : template + "\n" + resourcesBlock;
        return substituteCredentials(yaml);
    }

    static String substituteCredentials(String yaml) {
        String user = firstNonBlank(
                System.getenv("MONITORING_SSH_USER"), System.getenv("WINRM_USER"));
        String pass = firstNonBlank(
                System.getenv("MONITORING_SSH_PASSWORD"), System.getenv("WINRM_PASSWORD"));
        if (user != null) {
            String quoted = escapeYamlSingleQuoted(user);
            yaml = yaml.replace("${MONITORING_SSH_USER}", quoted);
            yaml = yaml.replace("${WINRM_USER}", quoted);
        }
        if (pass != null) {
            String quoted = escapeYamlSingleQuoted(pass);
            yaml = yaml.replace("${MONITORING_SSH_PASSWORD}", quoted);
            yaml = yaml.replace("${WINRM_PASSWORD}", quoted);
        }
        return yaml;
    }

    static String escapeYamlSingleQuoted(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    static String connectionFqdn(StationTarget target) {
        String hostname = target.getHostname();
        if (hostname != null && hostname.contains(".")) {
            return hostname.trim().toLowerCase(Locale.ROOT);
        }
        if (hostname != null && !hostname.isBlank()) {
            return hostname.trim().toLowerCase(Locale.ROOT) + ".lab.local";
        }
        return target.getId();
    }

    /** SSH target: prefer stable IP from discovery; FQDN kept in station_targets.hostname for UI. */
    static String connectionSshHost(StationTarget target) {
        if (target.getIpOverride() != null && !target.getIpOverride().isBlank()) {
            return target.getIpOverride().trim();
        }
        return connectionFqdn(target);
    }

    private Path resolveTemplatePath() throws IOException {
        String configured = metricshubProperties.getConfigTemplatePath();
        List<Path> candidates = List.of(
                Path.of(configured),
                Path.of("config", "metricshub-lab.yaml.example"),
                Path.of("CoursePaper", "Backend", "config", "metricshub-lab.yaml.example"));
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new IOException("MetricsHub template not found: " + configured);
    }

    private void maybeReloadAgent() {
        if (!metricshubProperties.isReloadAgentOnChange()) {
            return;
        }
        Instant now = Instant.now();
        long minIntervalMs = metricshubProperties.getReloadMinIntervalMs();
        if (lastReloadAt.plusMillis(minIntervalMs).isAfter(now)) {
            log.debug("MetricsHub reload skipped (debounce {} ms)", minIntervalMs);
            return;
        }
        String script = metricshubProperties.getReloadScriptPath();
        if (script == null || script.isBlank()) {
            return;
        }
        Path scriptPath = Path.of(script);
        if (!Files.isRegularFile(scriptPath)) {
            log.warn("MetricsHub reload script not found: {}", scriptPath);
            return;
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-ExecutionPolicy", "Bypass",
                    "-File", scriptPath.toString());
            pb.inheritIO();
            Process process = pb.start();
            int exit = process.waitFor();
            if (exit == 0) {
                lastReloadAt = now;
                log.info("MetricsHub agent reloaded");
            } else {
                log.warn("MetricsHub reload script exit code {}", exit);
            }
        } catch (Exception e) {
            log.warn("MetricsHub reload failed: {}", e.getMessage());
        }
    }
}
