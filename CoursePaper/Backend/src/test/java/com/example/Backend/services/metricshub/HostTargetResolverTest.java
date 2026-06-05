package com.example.Backend.services.metricshub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@ExtendWith(MockitoExtension.class)
class HostTargetResolverTest {

    @Mock private StationTargetRepo stationTargetRepo;

    @InjectMocks
    private HostTargetResolver resolver;

    @Test
    void resolveNodeId_matchesLabDcLabel() {
        StationTarget dc = new StationTarget();
        dc.setId("lab-dc");
        dc.setHostname("lab-dc.lab.local");
        dc.setEnabled(true);
        when(stationTargetRepo.findAllByEnabledTrue()).thenReturn(List.of(dc));

        Optional<String> id = resolver.resolveNodeId("LAB-DC");
        assertTrue(id.isPresent());
        assertEquals("lab-dc", id.get());
    }

    @Test
    void shortHostname_stripsDomain() {
        assertEquals("ws01", HostTargetResolver.shortHostname("ws01.lab.local"));
    }

    @Test
    void resolveNodeId_unknownHost_returnsEmpty() {
        when(stationTargetRepo.findAllByEnabledTrue()).thenReturn(List.of());

        Optional<String> id = resolver.resolveNodeId("domaindnszones.lab.local");
        assertTrue(id.isEmpty());
    }
}
