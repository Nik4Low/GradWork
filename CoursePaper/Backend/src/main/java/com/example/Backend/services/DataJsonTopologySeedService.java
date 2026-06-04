package com.example.Backend.services;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.domain.LevelKind;
import com.example.Backend.domain.NodeRole;
import com.example.Backend.domain.RenderStyle;
import com.example.Backend.entities.Floor;
import com.example.Backend.entities.Level;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.FloorRepo;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.repos.NodeRepo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class DataJsonTopologySeedService {

    private static final Logger log = LoggerFactory.getLogger(DataJsonTopologySeedService.class);

    static final String REGION_ID = "region:kam";
    static final String BUILDING_GLAV_ID = "building:glav";
    static final String FLOOR2_GLAV_ID = "building:glav_f2";
    static final int EXPECTED_DISTRICT_NAV_COUNT = 11;

    private final LevelRepo levelRepo;
    private final FloorRepo floorRepo;
    private final NodeRepo nodeRepo;
    private final TopologyCleanupService cleanupService;
    private final ObjectMapper objectMapper;

    public DataJsonTopologySeedService(LevelRepo levelRepo,
                                       FloorRepo floorRepo,
                                       NodeRepo nodeRepo,
                                       TopologyCleanupService cleanupService,
                                       ObjectMapper objectMapper) {
        this.levelRepo = levelRepo;
        this.floorRepo = floorRepo;
        this.nodeRepo = nodeRepo;
        this.cleanupService = cleanupService;
        this.objectMapper = objectMapper;
    }

    public boolean isFullySeeded() {
        if (!levelRepo.existsById(REGION_ID)) {
            return false;
        }
        long districtNav = nodeRepo.countByLevel_LevelIdAndNodeRole(REGION_ID, NodeRole.NAV);
        return districtNav >= EXPECTED_DISTRICT_NAV_COUNT;
    }

    @Transactional
    public void importAll() {
        if (isFullySeeded()) {
            log.debug("Topology already imported from data.json");
            return;
        }

        JsonNode root = loadDataJson();
        JsonNode levels = root.get("levels");
        JsonNode layouts = root.has("layouts") ? root.get("layouts") : null;
        if (levels == null || !levels.isObject()) {
            throw new IllegalStateException("topology/data.json: missing levels object");
        }

        if (levelRepo.existsById(REGION_ID)) {
            log.info("Replacing partial topology with full data.json import");
            cleanupService.deleteLevelSubtree(REGION_ID);
        }

        Map<String, String> childToParent = buildChildToParent(levels);
        Map<String, Level> created = new HashMap<>();
        List<String> importOrder = new ArrayList<>();
        Queue<String> queue = new ArrayDeque<>();
        queue.add("main");

        while (!queue.isEmpty()) {
            String jsonKey = queue.poll();
            if (created.containsKey(jsonKey)) {
                continue;
            }
            Level level = createLevel(jsonKey, levels.get(jsonKey), childToParent, created);
            created.put(jsonKey, level);
            importOrder.add(jsonKey);

            Iterator<String> childKeys = childToParent.entrySet().stream()
                    .filter(e -> jsonKey.equals(e.getValue()))
                    .map(Map.Entry::getKey)
                    .iterator();
            while (childKeys.hasNext()) {
                queue.add(childKeys.next());
            }
        }

        for (String jsonKey : importOrder) {
            Level level = created.get(jsonKey);
            JsonNode levelNode = levels.get(jsonKey);
            if (levelNode.has("nodes")) {
                importNavNodes(jsonKey, level, levelNode.get("nodes"), layouts);
            }
            if (levelNode.has("floors")) {
                importFloors(jsonKey, level, levelNode.get("floors"), layouts);
            }
        }

        log.info("Imported topology from data.json: {} levels", created.size());
    }

    /**
     * Repairs NAV nodes whose target_level_id was missing after a partial import.
     * Idempotent; does not overwrite saved positions.
     */
    @Transactional
    public int relinkNavTargetsFromDataJson() {
        JsonNode root = loadDataJson();
        JsonNode levels = root.get("levels");
        if (levels == null || !levels.isObject()) {
            return 0;
        }
        int[] fixed = {0};
        for (Map.Entry<String, JsonNode> levelEntry : levels.properties()) {
            String jsonKey = levelEntry.getKey();
            JsonNode levelNode = levelEntry.getValue();
            if (!levelNode.has("nodes")) {
                continue;
            }
            for (Map.Entry<String, JsonNode> nodeEntry : levelNode.get("nodes").properties()) {
                JsonNode nodeData = nodeEntry.getValue();
                if (!nodeData.has("childLayer")) {
                    continue;
                }
                String nodeKey = nodeEntry.getKey();
                String nodeId = "nav:" + jsonKey + ":" + nodeKey;
                String targetId = toLevelId(nodeData.get("childLayer").asText());
                nodeRepo.findById(nodeId).ifPresent(node ->
                        levelRepo.findById(targetId).ifPresentOrElse(target -> {
                            if (node.getTargetLevel() == null
                                    || !target.getLevelId().equals(node.getTargetLevel().getLevelId())) {
                                node.setTargetLevel(target);
                                nodeRepo.save(node);
                                fixed[0]++;
                            }
                        }, () -> log.warn("NAV {} target level missing: {}", nodeId, targetId)));
            }
        }
        if (fixed[0] > 0) {
            log.info("Relinked {} NAV target levels from data.json", fixed[0]);
        }
        return fixed[0];
    }

    private JsonNode loadDataJson() {
        try (InputStream in = new ClassPathResource("topology/data.json").getInputStream()) {
            return objectMapper.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read topology/data.json", e);
        }
    }

    private Map<String, String> buildChildToParent(JsonNode levels) {
        Map<String, String> childToParent = new HashMap<>();
        for (Map.Entry<String, JsonNode> entry : levels.properties()) {
            String parentKey = entry.getKey();
            JsonNode level = entry.getValue();
            collectChildLayers(level.get("nodes"), parentKey, childToParent);
            if (level.has("floors")) {
                for (Map.Entry<String, JsonNode> floorEntry : level.get("floors").properties()) {
                    collectChildLayers(floorEntry.getValue().get("nodes"), parentKey, childToParent);
                }
            }
        }
        return childToParent;
    }

    private void collectChildLayers(JsonNode nodes, String parentKey, Map<String, String> childToParent) {
        if (nodes == null || !nodes.isObject()) {
            return;
        }
        for (Map.Entry<String, JsonNode> nodeEntry : nodes.properties()) {
            JsonNode node = nodeEntry.getValue();
            if (node.has("childLayer")) {
                childToParent.put(node.get("childLayer").asText(), parentKey);
            }
        }
    }

    private Level createLevel(String jsonKey,
                              JsonNode data,
                              Map<String, String> childToParent,
                              Map<String, Level> created) {
        String levelId = toLevelId(jsonKey);
        LevelKind kind = resolveKind(jsonKey, childToParent);
        String name = data.has("name") ? data.get("name").asText() : jsonKey;
        String background = normalizeBackground(data.has("background") ? data.get("background").asText() : null);

        Level level = new Level(levelId, name, background, kind);
        String parentKey = childToParent.get(jsonKey);
        if (parentKey != null) {
            Level parent = created.get(parentKey);
            if (parent == null && !"main".equals(parentKey)) {
                parent = levelRepo.findById(toLevelId(parentKey)).orElse(null);
            }
            level.setParent(parent);
        }
        return levelRepo.save(level);
    }

    static String toLevelId(String jsonKey) {
        if ("main".equals(jsonKey)) {
            return REGION_ID;
        }
        if (jsonKey.startsWith("building_")) {
            return "building:" + jsonKey.substring("building_".length());
        }
        if (jsonKey.endsWith("_mchs")) {
            return "site:" + jsonKey;
        }
        return "district:" + jsonKey;
    }

    private LevelKind resolveKind(String jsonKey, Map<String, String> childToParent) {
        if ("main".equals(jsonKey)) {
            return LevelKind.REGION;
        }
        if (jsonKey.startsWith("building_")) {
            return LevelKind.BUILDING;
        }
        if (jsonKey.endsWith("_mchs")) {
            return LevelKind.SITE;
        }
        if ("main".equals(childToParent.get(jsonKey))) {
            return LevelKind.DISTRICT;
        }
        return LevelKind.SETTLEMENT;
    }

    static String normalizeBackground(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String p = path.replace('\\', '/');
        if (p.contains("main_layer1")) {
            p = p.replace("main_layer1", "main_layer");
        }
        if (p.startsWith("js/layers/")) {
            p = p.substring(3);
        }
        return p;
    }

    private void importNavNodes(String jsonKey, Level level, JsonNode nodes, JsonNode layouts) {
        JsonNode layout = layouts != null ? layouts.get(jsonKey) : null;
        for (Map.Entry<String, JsonNode> entry : nodes.properties()) {
            String nodeKey = entry.getKey();
            JsonNode nodeData = entry.getValue();
            String nodeId = "nav:" + jsonKey + ":" + nodeKey;

            Node node = new Node();
            node.setNodeId(nodeId);
            node.setLevel(level);
            node.setName(nodeData.has("name") ? nodeData.get("name").asText() : nodeKey);
            node.setNodeRole(NodeRole.NAV);

            if (nodeData.has("childLayer")) {
                String targetId = toLevelId(nodeData.get("childLayer").asText());
                levelRepo.findById(targetId).ifPresent(node::setTargetLevel);
            }

            double x = 400;
            double y = 300;
            if (layout != null && layout.has(nodeKey)) {
                JsonNode pos = layout.get(nodeKey);
                if (pos.has("x")) x = pos.get("x").asDouble();
                if (pos.has("y")) y = pos.get("y").asDouble();
            }
            node.setPosX(x);
            node.setPosY(y);
            applyNavStyle(node, nodeData);
            nodeRepo.save(node);
        }
    }

    private void importFloors(String buildingKey, Level building, JsonNode floors, JsonNode layouts) {
        int order = 0;
        for (Map.Entry<String, JsonNode> entry : floors.properties()) {
            order++;
            String floorKey = entry.getKey();
            JsonNode floorData = entry.getValue();
            int floorNum = extractFloorNumber(floorKey, order);
            String floorId = building.getLevelId() + "_f" + floorNum;

            Floor floor = new Floor(floorId, floorName(floorData, floorNum), floorNum);
            floor.setLevel(building);
            floor.setSortOrder(floorNum);
            floor.setBackground(floorBackground(buildingKey, floorNum));
            floorRepo.save(floor);

            JsonNode floorNodes = floorData.get("nodes");
            if (floorNodes == null || !floorNodes.isObject()) {
                continue;
            }
            String layoutKey = buildingKey + "_" + floorKey;
            JsonNode layout = layouts != null ? layouts.get(layoutKey) : null;

            for (Map.Entry<String, JsonNode> nodeEntry : floorNodes.properties()) {
                String roomKey = nodeEntry.getKey();
                JsonNode roomData = nodeEntry.getValue();
                Node room = new Node();
                room.setNodeId("room:" + floorId + ":" + roomKey);
                room.setFloor(floor);
                room.setName(roomData.has("name") ? roomData.get("name").asText() : roomKey);
                room.setNodeRole(NodeRole.ROOM);

                double x = 300;
                double y = 200;
                if (layout != null && layout.has(roomKey)) {
                    JsonNode pos = layout.get(roomKey);
                    if (pos.has("x")) x = pos.get("x").asDouble();
                    if (pos.has("y")) y = pos.get("y").asDouble();
                }
                room.setPosX(x);
                room.setPosY(y);
                applyRoomStyle(room, roomData);
                nodeRepo.save(room);
            }
        }
    }

    private static int extractFloorNumber(String floorKey, int fallback) {
        String digits = floorKey.replaceAll("\\D+", "");
        if (!digits.isEmpty()) {
            try {
                return Integer.parseInt(digits);
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private static String floorName(JsonNode floorData, int floorNum) {
        if (floorData.has("name")) {
            return floorData.get("name").asText();
        }
        return floorNum + " этаж";
    }

    private static String floorBackground(String buildingKey, int floorNum) {
        if ("building_glav".equals(buildingKey)) {
            return floorNum == 1 ? "layers/floor_layers/GU_1F.svg" : "layers/floor_layers/GU_2F.svg";
        }
        return null;
    }

    static void applyNavStyle(Node node, JsonNode nodeData) {
        RenderStyle style = new RenderStyle();
        String shape = nodeData.has("shape") ? nodeData.get("shape").asText() : "circle";
        style.setShape(shape);
        style.setColor(nodeData.has("color") ? nodeData.get("color").asText() : defaultNavColor(shape));
        style.setSize(nodeData.has("size") ? nodeData.get("size").asInt() : ("rect".equals(shape) ? 10 : 6));
        style.setDraggable(true);
        style.setHideIcon(true);
        style.setFontSize(11);
        style.setLabelDirection("south");
        style.setLabelPosition("outside");
        style.setFontColor("#1B263B");
        node.setRenderStyle(style);
    }

    private static String defaultNavColor(String shape) {
        return "rect".equals(shape) ? "#D00000" : "#E85D04";
    }

    private static void applyRoomStyle(Node node, JsonNode nodeData) {
        RenderStyle style = new RenderStyle();
        style.setShape(nodeData.has("shape") ? nodeData.get("shape").asText() : "rect");
        style.setColor(nodeData.has("color") ? nodeData.get("color").asText() : "#FFA726");
        style.setSize(nodeData.has("size") ? nodeData.get("size").asInt() : 5);
        style.setDraggable(false);
        node.setRenderStyle(style);
    }
}
