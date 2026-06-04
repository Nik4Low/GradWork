package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.domain.NodeRole;
import com.example.Backend.dto.StationDto;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.NodeRepo;

@ExtendWith(MockitoExtension.class)
class NodeServiceTest {

    @Mock private NodeRepo nodeRepo;
    @Mock private NodeMapper nodeMapper;
    @InjectMocks private NodeService nodeService;

    @Test
    void updatePosition_persistsCoordinatesInDatabase() {
        Node node = new Node();
        node.setNodeId("nav:main:district_10");
        node.setNodeRole(NodeRole.NAV);
        when(nodeRepo.findById("nav:main:district_10")).thenReturn(Optional.of(node));
        when(nodeMapper.toStationDto(node)).thenReturn(new StationDto());

        nodeService.updatePosition("nav:main:district_10", 412.5, 287.0);

        assertEquals(412.5, node.getPosX());
        assertEquals(287.0, node.getPosY());
        verify(nodeRepo).save(node);
    }

    @Test
    void updatePosition_unknownNode_throws() {
        when(nodeRepo.findById("missing:id")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            nodeService.updatePosition("missing:id", 1, 2);
        });
    }
}
