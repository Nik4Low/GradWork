package com.example.Backend.services;



import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.junit.jupiter.api.Assertions.assertTrue;



import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.transaction.annotation.Transactional;



import com.example.Backend.domain.LevelKind;

import com.example.Backend.domain.NodeRole;

import com.example.Backend.entities.Node;

import com.example.Backend.repos.LevelRepo;

import com.example.Backend.repos.NodeRepo;

import com.example.Backend.repos.StationTargetRepo;

import com.example.Backend.support.IntegrationTestBase;



@Transactional

class TopologySeedServiceTest extends IntegrationTestBase {



    @Autowired private TopologySeedService seedService;

    @Autowired private LevelRepo levelRepo;

    @Autowired private NodeRepo nodeRepo;

    @Autowired private StationTargetRepo stationTargetRepo;

    @Autowired private TopologyHierarchyService hierarchyService;



    @Test

    void seedLabBranch_createsFullTopologyFromDataJson() {

        seedService.seedIfEmpty();



        assertTrue(levelRepo.existsById(TopologySeedService.REGION_ID));

        assertEquals(LevelKind.BUILDING,

                levelRepo.findById(TopologySeedService.BUILDING_ID).orElseThrow().getLevelKind());



        assertEquals(DataJsonTopologySeedService.EXPECTED_DISTRICT_NAV_COUNT,

                nodeRepo.countByLevel_LevelIdAndNodeRole(TopologySeedService.REGION_ID, NodeRole.NAV));



        var elizNav = nodeRepo.findById("nav:main:district_10").orElseThrow();

        assertNotNull(elizNav.getTargetLevel());

        assertEquals("district:elizovsky", elizNav.getTargetLevel().getLevelId());



        var building = hierarchyService.getLevelDetail(TopologySeedService.BUILDING_ID);

        assertTrue(building.getFloorSummaries().size() >= 2);

        assertTrue(building.getFloorSummaries().stream()

                .anyMatch(f -> TopologySeedService.FLOOR2_ID.equals(f.getFloorId()) && f.getDeviceCount() == 3));



        assertEquals(3, nodeRepo.countByFloor_FloorIdAndNodeRole(

                TopologySeedService.FLOOR2_ID, NodeRole.DEVICE));

        assertTrue(stationTargetRepo.existsById("lab-dc"));

        assertTrue(stationTargetRepo.existsById("ws01"));

        assertTrue(stationTargetRepo.existsById("lab-dev"));

        assertEquals("192.168.10.1",
                stationTargetRepo.findById("lab-dc").orElseThrow().getIpOverride());
        assertEquals("192.168.10.10",
                stationTargetRepo.findById("ws01").orElseThrow().getIpOverride());
        assertEquals("192.168.10.20",
                stationTargetRepo.findById("lab-dev").orElseThrow().getIpOverride());



        var tree = hierarchyService.getTree();

        assertTrue(tree.stream().anyMatch(n -> TopologySeedService.REGION_ID.equals(n.getId())));

        var regionNode = tree.stream()

                .filter(n -> TopologySeedService.REGION_ID.equals(n.getId()))

                .findFirst()

                .orElseThrow();

        assertTrue(regionNode.getChildren().size() >= 1);

    }

    @Test
    void ensureLabDevices_preservesUserMovedPositions() {
        seedService.seedIfEmpty();
        Node node = nodeRepo.findById("ws01").orElseThrow();
        node.setPosX(501.0);
        node.setPosY(402.0);
        nodeRepo.save(node);

        seedService.ensureLabDevices();

        node = nodeRepo.findById("ws01").orElseThrow();
        assertEquals(501.0, node.getPosX());
        assertEquals(402.0, node.getPosY());
    }

}

