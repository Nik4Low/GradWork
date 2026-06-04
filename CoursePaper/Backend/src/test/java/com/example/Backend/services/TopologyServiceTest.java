package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.domain.LevelKind;
import com.example.Backend.dto.GraphDataDto;
import com.example.Backend.dto.LevelDto;
import com.example.Backend.entities.Level;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.support.IntegrationTestBase;

@Transactional
class TopologyServiceTest extends IntegrationTestBase {

    @Autowired
    private TopologyService topologyService;

    @Autowired
    private LevelRepo levelRepo;

    @Test
    void exportGraph_returnsAllLevels() {
        levelRepo.save(new Level("region:kam", "Kamchatka", null, LevelKind.REGION));
        levelRepo.save(new Level("district:pk", "Petropavlovsk", null, LevelKind.DISTRICT));

        GraphDataDto graph = topologyService.exportGraph();

        assertTrue(graph.getLevels().containsKey("region:kam"));
        assertTrue(graph.getLevels().containsKey("district:pk"));
    }

    @Test
    void resetTopology_replacesExistingLevels() {
        levelRepo.save(new Level("old-level", "Old", null, LevelKind.LAYER));

        GraphDataDto payload = singleLevelPayload("new-level", "New");

        topologyService.resetTopology(payload);

        assertFalse(levelRepo.existsById("old-level"));
        assertTrue(levelRepo.existsById("new-level"));
    }

    @Test
    void upsertTopology_doesNotDeleteOthers() {
        levelRepo.save(new Level("keep-level", "Keep", null, LevelKind.LAYER));
        levelRepo.save(new Level("update-level", "Old Name", null, LevelKind.LAYER));

        GraphDataDto payload = singleLevelPayload("update-level", "New Name");

        topologyService.upsertTopology(payload, false);

        assertTrue(levelRepo.existsById("keep-level"));
        assertTrue(levelRepo.existsById("update-level"));
        assertEquals("New Name", levelRepo.findById("update-level").orElseThrow().getName());
    }

    @Test
    void deleteLevel_removesLevelOnly() {
        levelRepo.save(new Level("stay", "Stay", null, LevelKind.LAYER));
        levelRepo.save(new Level("go", "Go", null, LevelKind.LAYER));

        assertTrue(topologyService.deleteLevel("go"));

        assertFalse(levelRepo.existsById("go"));
        assertTrue(levelRepo.existsById("stay"));
    }

    private static GraphDataDto singleLevelPayload(String levelId, String name) {
        GraphDataDto payload = new GraphDataDto();
        Map<String, LevelDto> levels = new HashMap<>();
        LevelDto dto = new LevelDto();
        dto.setName(name);
        levels.put(levelId, dto);
        payload.setLevels(levels);
        payload.setLayouts(new HashMap<>());
        payload.setEdges(new HashMap<>());
        return payload;
    }
}
