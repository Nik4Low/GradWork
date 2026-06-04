package com.example.Backend.services;



import java.util.ArrayList;

import java.util.LinkedHashSet;

import java.util.List;

import java.util.Set;



import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import com.example.Backend.entities.Floor;

import com.example.Backend.entities.Level;

import com.example.Backend.entities.Node;

import com.example.Backend.repos.EdgeRepo;

import com.example.Backend.repos.FloorRepo;

import com.example.Backend.repos.FloorSlotRepo;

import com.example.Backend.repos.LevelRepo;

import com.example.Backend.repos.NodeRepo;



@Service

public class TopologyCleanupService {



    private static final Logger log = LoggerFactory.getLogger(TopologyCleanupService.class);



    /** Legacy flat import root — replaced by {@code region:kam} seed branch. */

    public static final String LEGACY_MAIN_LEVEL_ID = "main";



    /** Duplicate workstation node id (hostname used as node_id in old ingest). */

    public static final String LEGACY_DUPLICATE_WS_NODE_ID = "ws01.lab.local";



    private final LevelRepo levelRepo;

    private final FloorRepo floorRepo;

    private final FloorSlotRepo floorSlotRepo;

    private final NodeRepo nodeRepo;

    private final EdgeRepo edgeRepo;



    public TopologyCleanupService(LevelRepo levelRepo,

                                  FloorRepo floorRepo,

                                  FloorSlotRepo floorSlotRepo,

                                  NodeRepo nodeRepo,

                                  EdgeRepo edgeRepo) {

        this.levelRepo = levelRepo;

        this.floorRepo = floorRepo;

        this.floorSlotRepo = floorSlotRepo;

        this.nodeRepo = nodeRepo;

        this.edgeRepo = edgeRepo;

    }



    @Transactional

    public CleanupResult cleanupLegacyTopology() {

        List<String> removedLevels = new ArrayList<>();

        List<String> removedNodes = new ArrayList<>();



        if (levelRepo.existsById(LEGACY_MAIN_LEVEL_ID)) {

            deleteLevelSubtree(LEGACY_MAIN_LEVEL_ID);

            removedLevels.add(LEGACY_MAIN_LEVEL_ID);

            log.info("Removed legacy level subtree: {}", LEGACY_MAIN_LEVEL_ID);

        }



        if (nodeRepo.existsById(LEGACY_DUPLICATE_WS_NODE_ID)) {

            deleteNodeWithEdges(LEGACY_DUPLICATE_WS_NODE_ID);

            removedNodes.add(LEGACY_DUPLICATE_WS_NODE_ID);

            log.info("Removed duplicate node: {}", LEGACY_DUPLICATE_WS_NODE_ID);

        }



        return new CleanupResult(removedLevels, removedNodes);

    }



    /** Deletes a level and all descendants, including NAV nodes that point into the subtree. */

    public void deleteLevelSubtree(String rootLevelId) {

        if (!levelRepo.existsById(rootLevelId)) {

            return;

        }



        List<String> levelIds = collectSubtreeLevelIdsPostOrder(rootLevelId);

        Set<String> deletedNodes = new LinkedHashSet<>();



        for (String levelId : levelIds) {

            for (Node node : nodeRepo.findByTargetLevel_LevelId(levelId)) {

                if (deletedNodes.add(node.getNodeId())) {

                    deleteNodeWithEdges(node.getNodeId());

                }

            }

        }

        for (String levelId : levelIds) {

            for (Node node : nodeRepo.findByLevel_LevelId(levelId)) {

                if (deletedNodes.add(node.getNodeId())) {

                    deleteNodeWithEdges(node.getNodeId());

                }

            }

            for (Floor floor : floorRepo.findByLevel_LevelId(levelId)) {

                for (Node node : nodeRepo.findByFloor_FloorId(floor.getFloorId())) {

                    if (deletedNodes.add(node.getNodeId())) {

                        deleteNodeWithEdges(node.getNodeId());

                    }

                }

            }

        }



        for (String levelId : levelIds) {

            edgeRepo.findByLevel_LevelId(levelId).forEach(edgeRepo::delete);

            for (Floor floor : floorRepo.findByLevel_LevelId(levelId)) {

                cascadeDeleteFloor(floor.getFloorId());

            }

            levelRepo.deleteById(levelId);

        }

    }



    private List<String> collectSubtreeLevelIdsPostOrder(String rootLevelId) {

        List<String> ids = new ArrayList<>();

        collectSubtreePostOrder(rootLevelId, ids);

        return ids;

    }



    private void collectSubtreePostOrder(String levelId, List<String> ids) {

        for (Level child : levelRepo.findByParent_LevelIdOrderByNameAsc(levelId)) {

            collectSubtreePostOrder(child.getLevelId(), ids);

        }

        ids.add(levelId);

    }



    private void cascadeDeleteFloor(String floorId) {

        edgeRepo.findByFloor_FloorId(floorId).forEach(edgeRepo::delete);

        for (Node node : nodeRepo.findByFloor_FloorId(floorId)) {

            deleteNodeWithEdges(node.getNodeId());

        }

        floorSlotRepo.findByFloor_FloorIdOrderBySlotNumberAsc(floorId)

                .forEach(slot -> floorSlotRepo.deleteById(slot.getSlotId()));

        floorRepo.deleteById(floorId);

    }



    private void deleteNodeWithEdges(String nodeId) {

        edgeRepo.findBySourceNodeIdOrTargetNodeId(nodeId, nodeId).forEach(edgeRepo::delete);

        nodeRepo.deleteById(nodeId);

    }



    public record CleanupResult(List<String> removedLevels, List<String> removedNodes) {

        public CleanupResult {
            removedLevels = List.copyOf(removedLevels);
            removedNodes = List.copyOf(removedNodes);
        }

        public boolean changed() {
            return !removedLevels.isEmpty() || !removedNodes.isEmpty();
        }
    }

}

