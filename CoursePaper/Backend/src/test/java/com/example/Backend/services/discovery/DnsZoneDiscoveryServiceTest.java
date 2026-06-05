package com.example.Backend.services.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.Backend.config.MonitoringProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

class DnsZoneDiscoveryServiceTest {

    private DnsZoneDiscoveryService service;
    private MonitoringProperties.Discovery.Dns dns;

    @BeforeEach
    void setUp() {
        MonitoringProperties props = new MonitoringProperties();
        dns = props.getDiscovery().getDns();
        dns.setSubnetCidr("192.168.10.0/24");
        service = new DnsZoneDiscoveryService(props, new ObjectMapper());
    }

    @Test
    void parseJsonRecords_mapsFqdnAndIp() {
        String json = """
                [
                  {"name":"ws01","fqdn":"ws01.lab.local","ip":"192.168.10.10"},
                  {"name":"lab-dc","fqdn":"lab-dc.lab.local","ip":"192.168.10.1"}
                ]
                """;
        List<DiscoveredTarget> targets = service.parseJsonRecords(json, dns);
        assertEquals(2, targets.size());
        assertEquals("ws01", targets.get(0).id());
        assertEquals("ws01.lab.local", targets.get(0).hostname());
        assertEquals("192.168.10.10", targets.get(0).ipOverride());
        assertEquals("dns", targets.get(0).source());
    }

    @Test
    void parseJsonRecords_filtersOutsideSubnet() {
        String json = "[{\"name\":\"ext\",\"fqdn\":\"ext.lab.local\",\"ip\":\"10.0.0.5\"}]";
        List<DiscoveredTarget> targets = service.parseJsonRecords(json, dns);
        assertTrue(targets.isEmpty());
    }
}
