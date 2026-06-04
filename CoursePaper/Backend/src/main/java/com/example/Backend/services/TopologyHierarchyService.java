package com.example.Backend.services;



import java.util.ArrayList;

import java.util.Collections;

import java.util.HashMap;

import java.util.List;

import java.util.Map;

import java.util.stream.StreamSupport;



import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import com.example.Backend.domain.LevelKind;

import com.example.Backend.domain.NodeRole;

import com.example.Backend.dto.BreadcrumbItemDto;

import com.example.Backend.dto.FloorSlotDto;

import com.example.Backend.dto.FloorDetailDto;
import com.example.Backend.dto.FloorSummaryDto;

import com.example.Backend.dto.LevelDetailDto;
import com.example.Backend.dto.LevelSummaryDto;
import com.example.Backend.dto.NodeDto;

import com.example.Backend.dto.TopologyTreeNodeDto;

import com.example.Backend.entities.Edge;

import com.example.Backend.entities.Floor;

import com.example.Backend.entities.FloorSlot;

import com.example.Backend.entities.Level;

import com.example.Backend.entities.Node;

import com.example.Backend.repos.EdgeRepo;

import com.example.Backend.repos.FloorRepo;

import com.example.Backend.repos.FloorSlotRepo;

import com.example.Backend.repos.LevelRepo;

import com.example.Backend.repos.NodeRepo;



@Service

public class TopologyHierarchyService {



    private final LevelRepo levelRepo;

    private final FloorRepo floorRepo;

    private final FloorSlotRepo floorSlotRepo;

    private final NodeRepo nodeRepo;

    private final EdgeRepo edgeRepo;

    private final NodeMapper nodeMapper;



    public TopologyHierarchyService(LevelRepo levelRepo,

                                    FloorRepo floorRepo,

                                    FloorSlotRepo floorSlotRepo,

                                    NodeRepo nodeRepo,

                                    EdgeRepo edgeRepo,

                                    NodeMapper nodeMapper) {

        this.levelRepo = levelRepo;

        this.floorRepo = floorRepo;

        this.floorSlotRepo = floorSlotRepo;

        this.nodeRepo = nodeRepo;

        this.edgeRepo = edgeRepo;

        this.nodeMapper = nodeMapper;

    }



    public List<LevelSummaryDto> listLevels() {
        return listLevels(null, null);
    }

    public List<LevelSummaryDto> listLevels(Boolean hasDevices, String levelKind) {
        List<LevelSummaryDto> out = new ArrayList<>();
        for (Level level : StreamSupport.stream(levelRepo.findAll().spliterator(), false).toList()) {
            LevelSummaryDto dto = toSummary(level);
            if (hasDevices != null && hasDevices != dto.isHasDevices()) {
                continue;
            }
            if (levelKind != null && !levelKind.isBlank()) {
                String kind = level.getLevelKind() != null ? level.getLevelKind().name() : LevelKind.LAYER.name();
                if (!kind.equalsIgnoreCase(levelKind.trim())) {
                    continue;
                }
            }
            out.add(dto);
        }
        out.sort((a, b) -> String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName())));
        return out;
    }

    public List<TopologyTreeNodeDto> getTree(boolean buildingsWithDevicesOnly) {
        List<TopologyTreeNodeDto> tree = getTree();
        if (!buildingsWithDevicesOnly) {
            return tree;
        }
        return filterTreeForBuildingsWithDevices(tree);
    }

    public List<TopologyTreeNodeDto> getTree() {

        Map<String, List<Level>> byParent = new HashMap<>();

        for (Level level : StreamSupport.stream(levelRepo.findAll().spliterator(), false).toList()) {

            String parentId = level.getParent() != null ? level.getParent().getLevelId() : "";

            byParent.computeIfAbsent(parentId, k -> new ArrayList<>()).add(level);

        }

        return buildTreeNodes(byParent, "");

    }



    public LevelDetailDto getLevelDetail(String levelId) {

        Level level = levelRepo.findById(levelId)

                .orElseThrow(() -> new IllegalArgumentException("Level not found: " + levelId));



        LevelDetailDto detail = new LevelDetailDto();

        detail.setId(level.getLevelId());

        detail.setName(level.getName());

        detail.setBackground(level.getBackground());

        detail.setLevelKind(level.getLevelKind() != null ? level.getLevelKind().name() : LevelKind.LAYER.name());

        detail.setLevelType(detail.getLevelKind().toLowerCase());

        detail.setParentId(level.getParent() != null ? level.getParent().getLevelId() : null);

        detail.setDeviceCount(countDevicesForLevel(level));

        detail.setHasDevices(detail.getDeviceCount() > 0);



        Map<String, NodeDto> nodes = new HashMap<>();

        for (Node node : nodeRepo.findByLevel_LevelId(levelId)) {

            nodes.put(node.getNodeId(), nodeMapper.toNodeDto(node));

        }

        detail.setNodes(nodes);

        detail.setEdges(toEdgeDtoMap(edgeRepo.findByLevel_LevelId(levelId)));



        if (level.getLevelKind() == LevelKind.BUILDING) {

            detail.setFloorSummaries(listFloorSummaries(levelId));

        }



        detail.setBreadcrumbs(buildBreadcrumbs(level));

        return detail;

    }



    public List<FloorSummaryDto> listFloorSummaries(String buildingLevelId) {

        List<FloorSummaryDto> summaries = new ArrayList<>();

        for (Floor floor : floorRepo.findByLevel_LevelIdOrderBySortOrderAsc(buildingLevelId)) {

            FloorSummaryDto dto = new FloorSummaryDto();

            dto.setFloorId(floor.getFloorId());

            dto.setName(floor.getName());

            dto.setSortOrder(floor.getSortOrder());

            dto.setBackground(floor.getBackground());

            dto.setDeviceCount((int) nodeRepo.countByFloor_FloorIdAndNodeRole(floor.getFloorId(), NodeRole.DEVICE));
            dto.setHasDevices(dto.getDeviceCount() > 0);
            summaries.add(dto);

        }

        return summaries;

    }

    public FloorDetailDto getFloorDetail(String floorId) {
        Floor floor = floorRepo.findById(floorId)
                .orElseThrow(() -> new IllegalArgumentException("Floor not found: " + floorId));
        Level building = floor.getLevel();
        if (building == null) {
            throw new IllegalArgumentException("Floor has no building level: " + floorId);
        }

        FloorDetailDto detail = new FloorDetailDto();
        detail.setFloorId(floor.getFloorId());
        detail.setName(floor.getName());
        detail.setBackground(floor.getBackground());
        detail.setSortOrder(floor.getSortOrder());
        detail.setBuildingId(building.getLevelId());
        detail.setBuildingName(building.getName());

        Map<String, NodeDto> nodes = new HashMap<>();
        for (Node node : nodeRepo.findByFloor_FloorId(floorId)) {
            nodes.put(node.getNodeId(), nodeMapper.toNodeDto(node));
        }
        detail.setNodes(nodes);
        detail.setDeviceCount((int) nodeRepo.countByFloor_FloorIdAndNodeRole(floorId, NodeRole.DEVICE));
        detail.setHasDevices(detail.getDeviceCount() > 0);
        detail.setEdges(toEdgeDtoMap(edgeRepo.findByFloor_FloorId(floorId)));
        detail.setSlots(getFloorSlots(floorId));

        List<BreadcrumbItemDto> crumbs = buildBreadcrumbs(building);
        crumbs.add(new BreadcrumbItemDto(floor.getFloorId(), floor.getName(), "floor"));
        detail.setBreadcrumbs(crumbs);
        return detail;
    }



    public List<BreadcrumbItemDto> getBreadcrumbs(String levelId) {

        Level level = levelRepo.findById(levelId)

                .orElseThrow(() -> new IllegalArgumentException("Level not found: " + levelId));

        return buildBreadcrumbs(level);

    }



    public List<FloorSlotDto> getFloorSlots(String floorId) {

        if (floorRepo.findById(floorId).isEmpty()) {

            throw new IllegalArgumentException("Floor not found: " + floorId);

        }

        List<FloorSlotDto> out = new ArrayList<>();

        for (FloorSlot slot : floorSlotRepo.findByFloor_FloorIdOrderBySlotNumberAsc(floorId)) {

            out.add(toSlotDto(slot));

        }

        return out;

    }



    @Transactional

    public FloorSlotDto assignNodeToSlot(String floorId, String slotId, String nodeId) {

        Floor floor = floorRepo.findById(floorId)

                .orElseThrow(() -> new IllegalArgumentException("Floor not found: " + floorId));

        FloorSlot slot = floorSlotRepo.findById(slotId)

                .orElseThrow(() -> new IllegalArgumentException("Slot not found: " + slotId));

        if (!slot.getFloor().getFloorId().equals(floor.getFloorId())) {

            throw new IllegalArgumentException("Slot does not belong to floor: " + floorId);

        }



        nodeRepo.findBySlot_SlotId(slotId).ifPresent(occupant -> {

            occupant.setSlot(null);

            nodeRepo.save(occupant);

        });



        if (nodeId == null || nodeId.isBlank()) {

            return toSlotDto(slot);

        }



        Node node = nodeRepo.findById(nodeId)

                .orElseThrow(() -> new IllegalArgumentException("Node not found: " + nodeId));

        node.setFloor(floor);

        node.setSlot(slot);

        node.setLevel(null);

        nodeRepo.save(node);

        return toSlotDto(slot);

    }



    private List<TopologyTreeNodeDto> buildTreeNodes(Map<String, List<Level>> byParent, String parentKey) {

        List<TopologyTreeNodeDto> nodes = new ArrayList<>();

        for (Level level : byParent.getOrDefault(parentKey, List.of())) {

            TopologyTreeNodeDto dto = new TopologyTreeNodeDto();

            dto.setId(level.getLevelId());

            dto.setName(level.getName());

            dto.setLevelKind(level.getLevelKind() != null ? level.getLevelKind().name() : LevelKind.LAYER.name());

            dto.setParentId(parentKey.isEmpty() ? null : parentKey);

            dto.setBackground(level.getBackground());

            dto.setDeviceCount(countDevicesForLevel(level));

            dto.setHasDevices(dto.getDeviceCount() > 0);

            dto.setChildren(buildTreeNodes(byParent, level.getLevelId()));

            nodes.add(dto);

        }

        nodes.sort((a, b) -> String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName())));

        return nodes;

    }

    private List<TopologyTreeNodeDto> filterTreeForBuildingsWithDevices(List<TopologyTreeNodeDto> nodes) {
        List<TopologyTreeNodeDto> kept = new ArrayList<>();
        for (TopologyTreeNodeDto node : nodes) {
            List<TopologyTreeNodeDto> filteredChildren = filterTreeForBuildingsWithDevices(node.getChildren());
            node.setChildren(filteredChildren);
            if (LevelKind.BUILDING.name().equals(node.getLevelKind())) {
                if (node.isHasDevices()) {
                    kept.add(node);
                }
            } else if (!filteredChildren.isEmpty()) {
                kept.add(node);
            }
        }
        return kept;
    }



    private int countDevicesForLevel(Level level) {

        int count = (int) nodeRepo.countByLevel_LevelIdAndNodeRole(level.getLevelId(), NodeRole.DEVICE);

        if (level.getLevelKind() == LevelKind.BUILDING) {

            for (Floor floor : floorRepo.findByLevel_LevelId(level.getLevelId())) {

                count += (int) nodeRepo.countByFloor_FloorIdAndNodeRole(floor.getFloorId(), NodeRole.DEVICE);

            }

        }

        return count;

    }



    private List<BreadcrumbItemDto> buildBreadcrumbs(Level level) {

        List<BreadcrumbItemDto> chain = new ArrayList<>();

        Level current = level;

        while (current != null) {

            String kind = current.getLevelKind() != null ? current.getLevelKind().name().toLowerCase() : "layer";

            chain.add(new BreadcrumbItemDto(current.getLevelId(), current.getName(), kind));

            current = current.getParent();

        }

        Collections.reverse(chain);

        return chain;

    }



    private LevelSummaryDto toSummary(Level level) {

        LevelSummaryDto dto = new LevelSummaryDto(

                level.getLevelId(),

                level.getName(),

                level.getLevelKind() != null ? level.getLevelKind().name().toLowerCase() : "layer",

                level.getParent() != null ? level.getParent().getLevelId() : null,

                level.getBackground());

        dto.setLevelKind(level.getLevelKind() != null ? level.getLevelKind().name() : LevelKind.LAYER.name());

        dto.setDeviceCount(countDevicesForLevel(level));

        dto.setHasDevices(dto.getDeviceCount() > 0);

        return dto;

    }



    private FloorSlotDto toSlotDto(FloorSlot slot) {

        FloorSlotDto dto = new FloorSlotDto();

        dto.setSlotId(slot.getSlotId());

        dto.setSlotNumber(slot.getSlotNumber());

        dto.setX(slot.getX());

        dto.setY(slot.getY());

        dto.setLabel(slot.getLabel());

        dto.setRoomLabel(slot.getRoomLabel());

        nodeRepo.findBySlot_SlotId(slot.getSlotId()).ifPresent(node -> {

            dto.setNodeId(node.getNodeId());

            dto.setNodeName(node.getName());

            dto.setNodeStatus(node.getStatus());

        });

        return dto;

    }



    private Map<String, Object> toEdgeDtoMap(List<Edge> edges) {

        Map<String, Object> map = new HashMap<>();

        for (Edge edge : edges) {

            Map<String, Object> edgeData = new HashMap<>();

            edgeData.put("source", edge.getSourceNodeId());

            edgeData.put("target", edge.getTargetNodeId());

            if (edge.getColor() != null) edgeData.put("color", edge.getColor());

            if (edge.getLabel() != null) edgeData.put("label", edge.getLabel());

            map.put(edge.getEdgeId(), edgeData);

        }

        return map;

    }

}

