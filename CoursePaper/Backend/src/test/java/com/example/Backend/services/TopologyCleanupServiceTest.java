package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.domain.LevelKind;
import com.example.Backend.domain.NodeRole;
import com.example.Backend.entities.Level;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.repos.NodeRepo;
import com.example.Backend.services.TopologyCleanupService.CleanupResult;
import com.example.Backend.support.IntegrationTestBase;

@Transactional
class TopologyCleanupServiceTest extends IntegrationTestBase {

    @Autowired private TopologyCleanupService cleanupService;
    @Autowired private LevelRepo levelRepo;
    @Autowired private NodeRepo nodeRepo;

    @Test
    void cleanupLegacyTopology_removesMainAndDuplicateWsNode() {
        Level main = levelRepo.save(new Level(
                TopologyCleanupService.LEGACY_MAIN_LEVEL_ID, "Main Network", null, LevelKind.REGION));

        Node duplicate = new Node();
        duplicate.setNodeId(TopologyCleanupService.LEGACY_DUPLICATE_WS_NODE_ID);
        duplicate.setLevel(main);
        duplicate.setName("WS01.LAB.LOCAL");
        duplicate.setDeviceType("workstation");
        duplicate.setNodeRole(NodeRole.DEVICE);
        nodeRepo.save(duplicate);

        Node seedWs = new Node();
        seedWs.setNodeId("ws01");
        seedWs.setName("WS01");
        seedWs.setDeviceType("workstation");
        seedWs.setNodeRole(NodeRole.DEVICE);
        nodeRepo.save(seedWs);

        CleanupResult result = cleanupService.cleanupLegacyTopology();

        assertTrue(result.changed());
        assertFalse(levelRepo.existsById(TopologyCleanupService.LEGACY_MAIN_LEVEL_ID));
        assertFalse(nodeRepo.existsById(TopologyCleanupService.LEGACY_DUPLICATE_WS_NODE_ID));
        assertTrue(nodeRepo.existsById("ws01"));
        assertEquals(1, result.removedLevels().size());
    }

    @Test
    void cleanupLegacyTopology_removesOrphanDuplicateWsNode() {
        Node orphan = new Node();
        orphan.setNodeId(TopologyCleanupService.LEGACY_DUPLICATE_WS_NODE_ID);
        orphan.setName("WS01.LAB.LOCAL");
        orphan.setDeviceType("workstation");
        orphan.setNodeRole(NodeRole.DEVICE);
        nodeRepo.save(orphan);

        CleanupResult result = cleanupService.cleanupLegacyTopology();

        assertFalse(nodeRepo.existsById(TopologyCleanupService.LEGACY_DUPLICATE_WS_NODE_ID));
        assertEquals(1, result.removedNodes().size());
    }

    @Test
    void cleanupLegacyTopology_idempotentWhenAlreadyClean() {
        CleanupResult result = cleanupService.cleanupLegacyTopology();
        assertFalse(result.changed());
    }
}
