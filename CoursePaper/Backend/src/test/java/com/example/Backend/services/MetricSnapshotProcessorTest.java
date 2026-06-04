package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class MetricSnapshotProcessorTest {

    private final MetricSnapshotProcessor processor = new MetricSnapshotProcessor(
            null, null, null, null, new ObjectMapper());

    @Test
    void buildSnapshot_mapsCollectMetricsFields() throws Exception {
        String json = """
                {"hostname":"WS01","status":"online","cpu_percent":5.5,"ram_used_percent":33.3,\
                "network_in_bytes_sec":1024,"network_out_bytes_sec":2048,\
                "ip":"192.168.10.10","mac":"AA:BB:CC:DD:EE:FF","os":"Windows 11","domain":"lab.local"}\
                """;
        var node = new ObjectMapper().readTree(json);
        var snap = processor.buildSnapshot(node, LocalDateTime.now());

        assertEquals("WS01", snap.getHostname());
        assertEquals("online", snap.getStatus());
        assertEquals(5.5, snap.getCpuPercent());
        assertEquals(33.3, snap.getRamUsedPercent());
        assertEquals(1024L, snap.getNetworkInBytesPerSec());
        assertEquals("192.168.10.10", snap.getIpAddress());
        assertEquals("lab.local", snap.getDomain());
    }

    @Test
    void matchesNode_byFqdnHostname() {
        var node = new com.example.Backend.entities.Node();
        node.setNodeId("ws01");
        node.setName("WS01");
        node.setStationName("WS01");
        node.setNodeRole(com.example.Backend.domain.NodeRole.DEVICE);

        var snap = new com.example.Backend.entities.MetricSnapshot();
        snap.setHostname("WS01.LAB.LOCAL");
        assertTrue(processor.matchesNode(node, snap));
    }

    @Test
    void matchesNode_skipsNavNodes() {
        var node = new com.example.Backend.entities.Node();
        node.setNodeId("nav:city-gu");
        node.setName("ГУ МЧС");
        node.setNodeRole(com.example.Backend.domain.NodeRole.NAV);

        var snap = new com.example.Backend.entities.MetricSnapshot();
        snap.setHostname("GU");
        assertTrue(!processor.matchesNode(node, snap));
    }
}
