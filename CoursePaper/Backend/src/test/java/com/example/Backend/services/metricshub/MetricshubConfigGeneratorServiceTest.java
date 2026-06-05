package com.example.Backend.services.metricshub;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.monitoring.MonitoringTargetFilter;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetricshubConfigGeneratorServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void buildFullYaml_preservesFirstResourceIndentation() throws Exception {
        Path template = tempDir.resolve("template.yaml");
        Files.writeString(template, "resources:\n${GENERATED_RESOURCES}\n");

        StationTarget a = new StationTarget();
        a.setId("lab-dc");
        a.setHostname("lab-dc.lab.local");
        StationTarget b = new StationTarget();
        b.setId("lab-dev");
        b.setHostname("lab-dev.lab.local");

        MetricshubProperties props = new MetricshubProperties();
        props.setConfigTemplatePath(template.toString());
        MetricshubConfigGeneratorService service = new MetricshubConfigGeneratorService(mock(StationTargetRepo.class), props);

        String yaml = service.buildFullYaml(service.buildResourcesYaml(List.of(a, b)));
        org.junit.jupiter.api.Assertions.assertTrue(yaml.contains("      lab-dc:"),
                "first resource must keep 6-space indent; got:\n" + yaml);
    }

    @Test
    void buildResourcesYaml_usesBareCredentialPlaceholders() {
        StationTarget target = new StationTarget();
        target.setId("lab-dc");
        target.setHostname("lab-dc.lab.local");
        MetricshubConfigGeneratorService service =
                new MetricshubConfigGeneratorService(mock(StationTargetRepo.class), new MetricshubProperties());
        String yaml = service.buildResourcesYaml(List.of(target));
        org.junit.jupiter.api.Assertions.assertTrue(yaml.contains("username: ${MONITORING_SSH_USER}"));
        org.junit.jupiter.api.Assertions.assertTrue(yaml.contains("+MchsWindowsSsh"));
    }

    @Test
    void escapeYamlSingleQuoted_wrapsDomainUserOnce() {
        org.junit.jupiter.api.Assertions.assertEquals(
                "'LAB\\monitor'",
                MetricshubConfigGeneratorService.escapeYamlSingleQuoted("LAB\\monitor"));
    }

    @Test
    void isMonitorableTarget_rejectsAdDnsZoneStubs() {
        StationTarget junk = new StationTarget();
        junk.setId("domaindnszones");
        junk.setHostname("domaindnszones.lab.local");
        junk.setEnabled(true);
        org.junit.jupiter.api.Assertions.assertFalse(MonitoringTargetFilter.isMonitorableTarget(junk));
        StationTarget ok = new StationTarget();
        ok.setId("ws01");
        ok.setHostname("ws01.lab.local");
        ok.setEnabled(true);
        org.junit.jupiter.api.Assertions.assertTrue(MonitoringTargetFilter.isMonitorableTarget(ok));
    }

    @Test
    void connectionSshHost_prefersIpOverride() {
        StationTarget target = new StationTarget();
        target.setId("lab-dc");
        target.setHostname("lab-dc.lab.local");
        target.setIpOverride("192.168.10.1");
        org.junit.jupiter.api.Assertions.assertEquals("192.168.10.1",
                MetricshubConfigGeneratorService.connectionSshHost(target));
    }

    @Test
    void buildResourcesYaml_usesIpForSshHostname() throws Exception {
        Path template = tempDir.resolve("template.yaml");
        Files.writeString(template, """
                collectPeriod: 25s
                resourceGroups:
                  mchs-lab:
                    resources:
                ${GENERATED_RESOURCES}
                """);

        StationTarget target = new StationTarget();
        target.setId("ws01");
        target.setHostname("ws01.lab.local");
        target.setIpOverride("192.168.10.10");
        target.setEnabled(true);

        StationTargetRepo repo = mock(StationTargetRepo.class);
        when(repo.findAllByEnabledTrue()).thenReturn(List.of(target));

        MetricshubProperties props = new MetricshubProperties();
        props.setConfigTemplatePath(template.toString());
        props.setConfigOutputPath(tempDir.resolve("metricshub.yaml").toString());
        props.setReloadAgentOnChange(false);

        MetricshubConfigGeneratorService service = new MetricshubConfigGeneratorService(repo, props);
        String yaml = service.buildResourcesYaml(List.of(target));

        assertTrue(yaml.contains("hostname: 192.168.10.10"));
        assertTrue(yaml.contains("host.name: WS01"));
        assertTrue(service.syncIfChanged());
        assertTrue(Files.readString(tempDir.resolve("metricshub.yaml")).contains("192.168.10.10"));
    }
}
