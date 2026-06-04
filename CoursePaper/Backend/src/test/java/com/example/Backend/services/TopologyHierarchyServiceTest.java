package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.domain.LevelKind;
import com.example.Backend.entities.Floor;
import com.example.Backend.entities.Level;
import com.example.Backend.repos.FloorRepo;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.support.IntegrationTestBase;

@Transactional
class TopologyHierarchyServiceTest extends IntegrationTestBase {

    @Autowired private TopologyHierarchyService hierarchyService;
    @Autowired private TopologySeedService seedService;
    @Autowired private LevelRepo levelRepo;
    @Autowired private FloorRepo floorRepo;

    @Test
    void breadcrumbs_walkParentChain() {
        Level root = levelRepo.save(new Level("t-root", "Root", null, LevelKind.REGION));
        Level child = new Level("t-child", "Child", null, LevelKind.DISTRICT);
        child.setParent(root);
        levelRepo.save(child);
        Level leaf = new Level("t-leaf", "Leaf", null, LevelKind.SETTLEMENT);
        leaf.setParent(child);
        levelRepo.save(leaf);

        var crumbs = hierarchyService.getBreadcrumbs("t-leaf");
        assertEquals(3, crumbs.size());
        assertEquals("t-root", crumbs.get(0).getId());
        assertEquals("t-child", crumbs.get(1).getId());
        assertEquals("t-leaf", crumbs.get(2).getId());
        assertEquals("Root", crumbs.get(0).getName());
    }

    @Test
    void getLevelDetail_throwsWhenMissing() {
        assertThrows(IllegalArgumentException.class, () -> {
            hierarchyService.getLevelDetail("missing-level-id");
        });
    }

    @Test
    void getFloorDetail_returnsFloorWithDevicesAndBreadcrumbs() {
        seedService.seedIfEmpty();

        var detail = hierarchyService.getFloorDetail(TopologySeedService.FLOOR2_ID);
        assertEquals(TopologySeedService.FLOOR2_ID, detail.getFloorId());
        assertEquals(TopologySeedService.BUILDING_ID, detail.getBuildingId());
        assertEquals(3, detail.getDeviceCount());
        assertTrue(detail.isHasDevices());
        assertTrue(detail.getNodes().size() >= 4);
        assertFalse(detail.getBreadcrumbs().isEmpty());
        assertEquals("floor", detail.getBreadcrumbs().get(detail.getBreadcrumbs().size() - 1).getLevelType());
    }

    @Test
    void getFloorDetail_throwsWhenMissing() {
        assertThrows(IllegalArgumentException.class, () -> {
            hierarchyService.getFloorDetail("missing-floor");
        });
    }

    @Test
    void getTree_buildingsWithDevicesOnly_keepsBranchWithDevices() {
        seedService.seedIfEmpty();
        Level emptySite = levelRepo.save(new Level("site:empty", "Empty site", null, LevelKind.SITE));
        Level emptyBuilding = levelRepo.save(new Level("building:empty", "Empty building", null, LevelKind.BUILDING));
        emptyBuilding.setParent(emptySite);
        levelRepo.save(emptyBuilding);
        floorRepo.save(new Floor("building:empty_f1", "1 этаж", 1));

        var filtered = hierarchyService.getTree(true);
        assertTrue(filtered.stream().anyMatch(n -> TopologySeedService.REGION_ID.equals(n.getId())));
        assertFalse(containsNode(filtered, "building:empty"));
        assertTrue(containsNode(filtered, TopologySeedService.BUILDING_ID));
    }

    @Test
    void listLevels_filtersByHasDevicesAndLevelKind() {
        seedService.seedIfEmpty();
        levelRepo.save(new Level("building:empty2", "Empty building", null, LevelKind.BUILDING));

        var withDevices = hierarchyService.listLevels(true, null);
        assertTrue(withDevices.stream().allMatch(l -> l.isHasDevices()));
        assertTrue(withDevices.stream().anyMatch(l -> TopologySeedService.BUILDING_ID.equals(l.getId())));

        var buildings = hierarchyService.listLevels(null, "BUILDING");
        assertTrue(buildings.stream().allMatch(l -> "BUILDING".equals(l.getLevelKind())));
        assertTrue(buildings.size() >= 2);
    }

    private boolean containsNode(java.util.List<com.example.Backend.dto.TopologyTreeNodeDto> nodes, String id) {
        for (var node : nodes) {
            if (id.equals(node.getId())) {
                return true;
            }
            if (containsNode(node.getChildren(), id)) {
                return true;
            }
        }
        return false;
    }
}
