package com.example.Backend.services;



import java.util.HashMap;

import java.util.HashSet;

import java.util.List;

import java.util.Map;

import java.util.Objects;

import java.util.Set;

import java.util.regex.Matcher;

import java.util.regex.Pattern;

import java.util.stream.Collectors;

import java.util.stream.StreamSupport;



import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import com.example.Backend.domain.LevelKind;

import com.example.Backend.dto.FloorDto;

import com.example.Backend.dto.GraphDataDto;

import com.example.Backend.dto.LevelDto;

import com.example.Backend.dto.NodeDto;

import com.example.Backend.dto.PositionDto;

import com.example.Backend.entities.Edge;

import com.example.Backend.entities.Floor;

import com.example.Backend.entities.Level;

import com.example.Backend.entities.Node;
import com.example.Backend.util.NumberCoercion;

import com.example.Backend.repos.EdgeRepo;

import com.example.Backend.repos.FloorRepo;

import com.example.Backend.repos.FloorSlotRepo;

import com.example.Backend.repos.LevelRepo;

import com.example.Backend.repos.NodeRepo;



@Service

public class TopologyService {

    private static final Logger log = LoggerFactory.getLogger(TopologyService.class);



    private final LevelRepo levelRepo;

    private final NodeRepo nodeRepo;

    private final EdgeRepo edgeRepo;

    private final FloorRepo floorRepo;

    private final FloorSlotRepo floorSlotRepo;

    private final NodeMapper nodeMapper;



    private static final Pattern FLOOR_PATTERN = Pattern.compile(".*_(floor\\d+)$");



    public TopologyService(LevelRepo levelRepo,

                           NodeRepo nodeRepo,

                           EdgeRepo edgeRepo,

                           FloorRepo floorRepo,

                           FloorSlotRepo floorSlotRepo,

                           NodeMapper nodeMapper) {

        this.levelRepo = levelRepo;

        this.nodeRepo = nodeRepo;

        this.edgeRepo = edgeRepo;

        this.floorRepo = floorRepo;

        this.floorSlotRepo = floorSlotRepo;

        this.nodeMapper = nodeMapper;

    }



    /** Legacy adapter for transitional clients — positions come from node.pos_x/y. */

    public GraphDataDto exportGraph() {

        GraphDataDto graph = new GraphDataDto();

        Map<String, LevelDto> levelDtos = new HashMap<>();

        Map<String, Map<String, PositionDto>> layoutMap = new HashMap<>();



        for (Level level : iterableToList(levelRepo.findAll())) {

            LevelDto levelDto = new LevelDto();

            levelDto.setName(level.getName());

            levelDto.setBackground(level.getBackground());

            levelDto.setEdges(toEdgeMap(edgeRepo.findByLevel_LevelId(level.getLevelId())));



            if (level.getLevelKind() == LevelKind.BUILDING) {

                Map<String, FloorDto> floorsDto = new HashMap<>();

                for (Floor floor : floorRepo.findByLevel_LevelIdOrderBySortOrderAsc(level.getLevelId())) {

                    FloorDto floorDto = new FloorDto();

                    floorDto.setFloorId(floor.getFloorId());

                    floorDto.setName(floor.getName());

                    floorDto.setBackground(floor.getBackground());

                    floorDto.setSortOrder(floor.getSortOrder());

                    floorDto.setEdges(toEdgeMap(edgeRepo.findByFloor_FloorId(floor.getFloorId())));



                    Map<String, NodeDto> floorNodes = new HashMap<>();

                    for (Node floorNode : nodeRepo.findByFloor_FloorId(floor.getFloorId())) {

                        floorNodes.put(floorNode.getNodeId(), nodeMapper.toNodeDto(floorNode));

                    }

                    floorDto.setNodes(floorNodes);

                    floorsDto.put(extractFloorKey(level.getLevelId(), floor.getFloorId()), floorDto);



                    Map<String, PositionDto> positions = positionsForNodes(floorNodes);

                    if (!positions.isEmpty()) {

                        layoutMap.put(floor.getFloorId(), positions);

                    }

                }

                levelDto.setFloors(floorsDto);

            } else {

                Map<String, NodeDto> nodeDtos = new HashMap<>();

                for (Node node : nodeRepo.findByLevel_LevelId(level.getLevelId())) {

                    nodeDtos.put(node.getNodeId(), nodeMapper.toNodeDto(node));

                }

                levelDto.setNodes(nodeDtos);

                Map<String, PositionDto> positions = positionsForNodes(nodeDtos);

                if (!positions.isEmpty()) {

                    layoutMap.put(level.getLevelId(), positions);

                }

            }

            levelDtos.put(level.getLevelId(), levelDto);

        }



        graph.setLevels(levelDtos);

        graph.setLayouts(layoutMap);

        graph.setEdges(new HashMap<>());

        return graph;

    }



    @Transactional

    public GraphDataDto resetTopology(GraphDataDto graphData) {

        Objects.requireNonNull(graphData, "graphData is required");

        log.warn("Topology reset: wiping all topology tables");

        wipeTopologyTables();

        importGraphPayload(graphData);

        log.info("Topology reset complete: {} levels", graphData.getLevels().size());

        return exportGraph();

    }



    private void wipeTopologyTables() {

        edgeRepo.deleteAll();

        nodeRepo.deleteAll();

        floorSlotRepo.deleteAll();

        floorRepo.deleteAll();

        for (Level level : iterableToList(levelRepo.findAll())) {

            level.setParent(null);

            levelRepo.save(level);

        }

        levelRepo.deleteAll();

    }



    @Transactional

    public GraphDataDto upsertTopology(GraphDataDto graphData, boolean prune) {

        Objects.requireNonNull(graphData, "graphData is required");

        if (graphData.getLevels() == null || graphData.getLevels().isEmpty()) {

            return exportGraph();

        }

        Map<String, Level> levelMap = loadLevelMap();

        importGraphPayload(graphData, levelMap, prune);

        if (prune) {

            Set<String> payloadLevelIds = graphData.getLevels().keySet();

            for (Level existing : iterableToList(levelRepo.findAll())) {

                if (!payloadLevelIds.contains(existing.getLevelId())) {

                    cascadeDeleteLevel(existing.getLevelId());

                }

            }

        }

        return exportGraph();

    }



    @Transactional

    public GraphDataDto upsertLevel(String levelId, LevelDto dto, boolean prune) {

        Map<String, Level> levelMap = loadLevelMap();

        GraphDataDto partial = new GraphDataDto();

        partial.setLevels(Map.of(levelId, dto));

        partial.setLayouts(new HashMap<>());

        importGraphPayload(partial, levelMap, prune);

        return exportGraph();

    }



    @Transactional

    public GraphDataDto upsertLevelNodes(String levelId, Map<String, NodeDto> nodes) {

        Level level = levelRepo.findById(levelId)

                .orElseThrow(() -> new IllegalArgumentException("Level not found: " + levelId));

        Map<String, Level> levelMap = loadLevelMap();

        if (nodes != null) {

            for (Map.Entry<String, NodeDto> nodeEntry : nodes.entrySet()) {

                upsertNode(nodeEntry.getKey(), level, nodeEntry.getValue(), levelMap);

            }

        }

        return exportGraph();

    }



    @Transactional

    public boolean deleteLevel(String levelId) {

        if (levelRepo.findById(levelId).isEmpty()) {

            return false;

        }

        cascadeDeleteLevel(levelId);

        return true;

    }



    private void importGraphPayload(GraphDataDto graphData) {

        importGraphPayload(graphData, new HashMap<>(), false);

    }



    private void importGraphPayload(GraphDataDto graphData, Map<String, Level> levelMap, boolean prune) {

        if (graphData.getLevels() == null) {

            return;

        }

        if (levelMap.isEmpty()) {

            levelMap.putAll(loadLevelMap());

        }

        for (Map.Entry<String, LevelDto> entry : graphData.getLevels().entrySet()) {

            upsertLevelEntity(entry.getKey(), entry.getValue(), levelMap);

        }

        applyLayoutPositions(graphData.getLayouts());

        upsertLevelNodesAndEdges(graphData, levelMap, prune);

        upsertFloors(graphData, levelMap, prune);

    }



    private void upsertLevelEntity(String levelId, LevelDto dto, Map<String, Level> levelMap) {

        Level level = levelRepo.findById(levelId).orElseGet(() -> {

            Level created = new Level();

            created.setLevelId(levelId);

            return created;

        });

        level.setName(dto.getName());

        level.setBackground(dto.getBackground());

        level.setLevelKind(inferLevelKindFromDto(levelId, dto));

        levelRepo.save(level);

        levelMap.put(levelId, level);

    }



    private void applyLayoutPositions(Map<String, Map<String, PositionDto>> layouts) {

        if (layouts == null) {

            return;

        }

        for (Map<String, PositionDto> positions : layouts.values()) {

            for (Map.Entry<String, PositionDto> entry : positions.entrySet()) {

                nodeRepo.findById(entry.getKey()).ifPresent(node -> {

                    node.setPosX(entry.getValue().getX());

                    node.setPosY(entry.getValue().getY());

                    nodeRepo.save(node);

                });

            }

        }

    }



    private void upsertLevelNodesAndEdges(GraphDataDto graphData, Map<String, Level> levelMap, boolean prune) {

        for (Map.Entry<String, LevelDto> entry : graphData.getLevels().entrySet()) {

            String levelId = entry.getKey();

            LevelDto dto = entry.getValue();

            Level level = levelMap.get(levelId);

            if (level == null) {

                continue;

            }

            if (dto.getNodes() != null) {

                Set<String> payloadNodeIds = new HashSet<>();

                for (Map.Entry<String, NodeDto> nodeEntry : dto.getNodes().entrySet()) {

                    payloadNodeIds.add(nodeEntry.getKey());

                    upsertNode(nodeEntry.getKey(), level, nodeEntry.getValue(), levelMap);

                }

                if (prune) {

                    for (Node existing : nodeRepo.findByLevel_LevelId(levelId)) {

                        if (!payloadNodeIds.contains(existing.getNodeId())) {

                            deleteNode(existing.getNodeId());

                        }

                    }

                }

            }

            if (dto.getEdges() != null) {

                syncEdgesForLevel(level, null, dto.getEdges());

            }

        }

    }



    private void upsertNode(String nodeId, Level level, NodeDto dto, Map<String, Level> levelMap) {

        Node node = nodeRepo.findById(nodeId).orElseGet(() -> {

            Node created = new Node();

            created.setNodeId(nodeId);

            return created;

        });

        node.setLevel(level);

        node.setFloor(null);

        nodeMapper.applyNodeDto(node, dto, levelMap);

        nodeRepo.save(node);

    }



    private void upsertFloorNode(String nodeId, Floor floor, NodeDto dto, Map<String, Level> levelMap) {

        Node node = nodeRepo.findById(nodeId).orElseGet(() -> {

            Node created = new Node();

            created.setNodeId(nodeId);

            return created;

        });

        node.setFloor(floor);

        node.setLevel(null);

        nodeMapper.applyNodeDto(node, dto, levelMap);

        nodeRepo.save(node);

    }



    private void syncEdgesForLevel(Level level, Floor floor, Map<String, Object> edges) {

        List<Edge> existing = floor != null

                ? edgeRepo.findByFloor_FloorId(floor.getFloorId())

                : edgeRepo.findByLevel_LevelId(level.getLevelId());

        existing.forEach(edgeRepo::delete);



        for (Map.Entry<String, Object> edgeEntry : edges.entrySet()) {

            if (edgeEntry.getValue() instanceof Map<?, ?> edgeData) {

                Edge edge = new Edge();

                edge.setEdgeId(edgeEntry.getKey());

                edge.setLevel(level);

                edge.setFloor(floor);

                edge.setSourceNodeId((String) edgeData.get("source"));

                edge.setTargetNodeId((String) edgeData.get("target"));

                edge.setColor((String) edgeData.get("color"));

                edge.setLabel((String) edgeData.get("label"));

                edgeRepo.save(edge);

            }

        }

    }



    private void upsertFloors(GraphDataDto graphData, Map<String, Level> levelMap, boolean prune) {

        for (Map.Entry<String, LevelDto> entry : graphData.getLevels().entrySet()) {

            String levelId = entry.getKey();

            LevelDto dto = entry.getValue();

            Level level = levelMap.get(levelId);

            if (level == null || dto.getFloors() == null) {

                continue;

            }

            Set<String> payloadFloorIds = new HashSet<>();

            int floorNumber = 1;

            for (Map.Entry<String, FloorDto> floorEntry : dto.getFloors().entrySet()) {

                String floorKey = floorEntry.getKey();

                String floorId = floorEntry.getValue().getFloorId() != null

                        ? floorEntry.getValue().getFloorId()

                        : levelId + "_" + floorKey;

                payloadFloorIds.add(floorId);



                FloorDto floorDto = floorEntry.getValue();

                Floor floor = floorRepo.findById(floorId).orElseGet(() -> {

                    Floor created = new Floor();

                    created.setFloorId(floorId);

                    return created;

                });

                floor.setLevel(level);

                floor.setName(floorDto.getName());

                floor.setFloorNumber(floorNumber);

                floor.setSortOrder(NumberCoercion.toInt(floorDto.getSortOrder(), floorNumber));

                floor.setBackground(floorDto.getBackground());

                floorNumber++;

                floorRepo.save(floor);



                if (floorDto.getNodes() != null) {

                    Set<String> payloadFloorNodeIds = new HashSet<>();

                    for (Map.Entry<String, NodeDto> fnEntry : floorDto.getNodes().entrySet()) {

                        payloadFloorNodeIds.add(fnEntry.getKey());

                        upsertFloorNode(fnEntry.getKey(), floor, fnEntry.getValue(), levelMap);

                    }

                    if (prune) {

                        for (Node existing : nodeRepo.findByFloor_FloorId(floorId)) {

                            if (!payloadFloorNodeIds.contains(existing.getNodeId())) {

                                deleteNode(existing.getNodeId());

                            }

                        }

                    }

                }

                if (floorDto.getEdges() != null) {

                    syncEdgesForLevel(level, floor, floorDto.getEdges());

                }

            }

            if (prune) {

                for (Floor existing : floorRepo.findByLevel_LevelId(levelId)) {

                    if (!payloadFloorIds.contains(existing.getFloorId())) {

                        cascadeDeleteFloor(existing.getFloorId());

                    }

                }

            }

        }

    }



    private LevelKind inferLevelKindFromDto(String levelId, LevelDto dto) {

        if ("main".equals(levelId) || "region:kam".equals(levelId)) {

            return LevelKind.REGION;

        }

        if (dto.getFloors() != null && !dto.getFloors().isEmpty()) {

            return LevelKind.BUILDING;

        }

        String background = dto.getBackground();

        if (background != null) {

            String bg = background.toLowerCase();

            if (bg.contains("dist_layers") || bg.contains("kam_districts")) {

                return LevelKind.DISTRICT;

            }

            if (bg.contains("local_layers")) {

                return LevelKind.SETTLEMENT;

            }

        }

        if (levelId.startsWith("building:") || levelId.startsWith("building_")) {

            return LevelKind.BUILDING;

        }

        if (levelId.startsWith("site:")) {

            return LevelKind.SITE;

        }

        return LevelKind.LAYER;

    }



    private void cascadeDeleteLevel(String levelId) {

        for (Node node : nodeRepo.findByLevel_LevelId(levelId)) {

            deleteNode(node.getNodeId());

        }

        edgeRepo.findByLevel_LevelId(levelId).forEach(edgeRepo::delete);

        for (Floor floor : floorRepo.findByLevel_LevelId(levelId)) {

            cascadeDeleteFloor(floor.getFloorId());

        }

        levelRepo.deleteById(levelId);

    }



    private void cascadeDeleteFloor(String floorId) {

        edgeRepo.findByFloor_FloorId(floorId).forEach(edgeRepo::delete);

        for (Node node : nodeRepo.findByFloor_FloorId(floorId)) {

            deleteNode(node.getNodeId());

        }

        floorSlotRepo.findByFloor_FloorIdOrderBySlotNumberAsc(floorId)

                .forEach(slot -> floorSlotRepo.deleteById(slot.getSlotId()));

        floorRepo.deleteById(floorId);

    }



    private void deleteNode(String nodeId) {

        nodeRepo.deleteById(nodeId);

    }



    private Map<String, Level> loadLevelMap() {

        Map<String, Level> map = new HashMap<>();

        for (Level level : iterableToList(levelRepo.findAll())) {

            map.put(level.getLevelId(), level);

        }

        return map;

    }



    private Map<String, Object> toEdgeMap(List<Edge> edges) {

        Map<String, Object> edgesMap = new HashMap<>();

        for (Edge edge : edges) {

            Map<String, Object> edgeData = new HashMap<>();

            edgeData.put("source", edge.getSourceNodeId());

            edgeData.put("target", edge.getTargetNodeId());

            if (edge.getColor() != null) edgeData.put("color", edge.getColor());

            if (edge.getLabel() != null) edgeData.put("label", edge.getLabel());

            edgesMap.put(edge.getEdgeId(), edgeData);

        }

        return edgesMap;

    }



    private Map<String, PositionDto> positionsForNodes(Map<String, NodeDto> nodes) {

        Map<String, PositionDto> map = new HashMap<>();

        for (Map.Entry<String, NodeDto> entry : nodes.entrySet()) {

            NodeDto dto = entry.getValue();

            if (dto.getX() != null && dto.getY() != null) {

                map.put(entry.getKey(), new PositionDto(dto.getX(), dto.getY()));

            }

        }

        return map;

    }



    private String extractFloorKey(String levelId, String floorId) {

        if (floorId != null && floorId.startsWith(levelId + "_")) {

            return floorId.substring(levelId.length() + 1);

        }

        if (floorId != null && floorId.startsWith(levelId.replace(':', '_') + "_")) {

            return floorId.substring(levelId.length() + 1);

        }

        Matcher matcher = FLOOR_PATTERN.matcher(floorId != null ? floorId : "");

        if (matcher.matches()) {

            return matcher.group(1);

        }

        return floorId;

    }



    private <T> List<T> iterableToList(Iterable<T> iterable) {

        return StreamSupport.stream(iterable.spliterator(), false).collect(Collectors.toList());

    }

}

