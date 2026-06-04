package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.repos.LevelRepo;
import com.example.Backend.repos.NodeRepo;
import com.example.Backend.support.IntegrationTestBase;

@Transactional
class DataJsonTopologySeedServiceTest extends IntegrationTestBase {

    @Autowired private DataJsonTopologySeedService dataJsonSeedService;
    @Autowired private TopologySeedService topologySeedService;
    @Autowired private NodeRepo nodeRepo;
    @Autowired private LevelRepo levelRepo;

    @Test
    void relinkNavTargets_repairsMissingTargetLevelId() {
        topologySeedService.seedIfEmpty();

        var nav = nodeRepo.findById("nav:main:district_10").orElseThrow();
        nav.setTargetLevel(null);
        nodeRepo.save(nav);

        int fixed = dataJsonSeedService.relinkNavTargetsFromDataJson();

        assertTrue(fixed >= 1);
        var repaired = nodeRepo.findById("nav:main:district_10").orElseThrow();
        assertNotNull(repaired.getTargetLevel());
        assertEquals("district:elizovsky", repaired.getTargetLevel().getLevelId());
        assertTrue(levelRepo.existsById("district:elizovsky"));
    }
}
