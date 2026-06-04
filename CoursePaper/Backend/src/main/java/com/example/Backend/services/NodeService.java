package com.example.Backend.services;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.domain.NodeRole;
import com.example.Backend.dto.CreateNodeRequest;
import com.example.Backend.dto.StationDto;
import com.example.Backend.dto.UpdateNodeRequest;
import com.example.Backend.entities.Edge;
import com.example.Backend.entities.Level;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.EdgeRepo;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.repos.NodeRepo;
import com.example.Backend.util.NumberCoercion;

@Service
public class NodeService {

    private final NodeRepo nodeRepo;
    private final LevelRepo levelRepo;
    private final EdgeRepo edgeRepo;
    private final NodeMapper nodeMapper;

    public NodeService(NodeRepo nodeRepo, LevelRepo levelRepo,
                       EdgeRepo edgeRepo, NodeMapper nodeMapper) {
        this.nodeRepo = nodeRepo;
        this.levelRepo = levelRepo;
        this.edgeRepo = edgeRepo;
        this.nodeMapper = nodeMapper;
    }

    @Transactional
    public StationDto createNode(CreateNodeRequest req) {
        String levelId = req.getLevelId() != null ? req.getLevelId() : "region:kam";
        Level level = levelRepo.findById(levelId)
                .orElseThrow(() -> new IllegalArgumentException("Level not found: " + levelId));

        boolean isNav = "NAV".equalsIgnoreCase(req.getNodeRole())
                || (req.getTargetLevelId() != null && !req.getTargetLevelId().isBlank()
                    && (req.getDeviceType() == null || req.getDeviceType().isBlank()));

        String nodeId = isNav ? generateNavNodeId(req) : generateNodeId(req);
        Node node = new Node();
        node.setNodeId(nodeId);
        node.setLevel(level);

        if (isNav) {
            node.setName(req.getName() != null ? req.getName() : "Навигация");
            node.setNodeRole(NodeRole.NAV);
            if (req.getTargetLevelId() != null && !req.getTargetLevelId().isBlank()) {
                Level target = levelRepo.findById(req.getTargetLevelId())
                        .orElseThrow(() -> new IllegalArgumentException("Target level not found: " + req.getTargetLevelId()));
                node.setTargetLevel(target);
            }
            applyNavStyle(node, req);
        } else {
            nodeMapper.applyCreateRequest(node, req);
        }

        node.setPosX(NumberCoercion.toDouble(req.getX(), 0.0));
        node.setPosY(NumberCoercion.toDouble(req.getY(), 0.0));
        nodeRepo.save(node);

        if (!isNav) {
            autoLinkByDomain(node, level);
        }
        return nodeMapper.toStationDto(node);
    }

    private static void applyNavStyle(Node node, CreateNodeRequest req) {
        var style = node.getRenderStyle() != null ? node.getRenderStyle() : new com.example.Backend.domain.RenderStyle();
        style.setShape(req.getShape() != null ? req.getShape() : "circle");
        style.setColor(req.getColor() != null ? req.getColor() : "#E85D04");
        style.setSize(NumberCoercion.toInt(req.getSize(), 6));
        style.setDraggable(true);
        style.setHideIcon(true);
        style.setFontSize(11);
        style.setLabelDirection("south");
        style.setLabelPosition("outside");
        style.setFontColor("#1B263B");
        node.setRenderStyle(style);
    }

    private String generateNavNodeId(CreateNodeRequest req) {
        String base = "nav:" + (req.getName() != null ? req.getName() : "node")
                .toLowerCase().replaceAll("[^a-z0-9]+", "-");
        if (base.length() > 40) {
            base = base.substring(0, 40);
        }
        String candidate = base;
        int n = 1;
        while (nodeRepo.findById(candidate).isPresent()) {
            candidate = base + "-" + n++;
        }
        return candidate;
    }

    @Transactional
    public StationDto updateNode(String nodeId, UpdateNodeRequest req) {
        Node node = nodeRepo.findById(nodeId)
                .orElseThrow(() -> new IllegalArgumentException("Node not found: " + nodeId));
        nodeMapper.applyUpdateRequest(node, req);
        nodeRepo.save(node);
        return nodeMapper.toStationDto(node);
    }

    @Transactional
    public StationDto updatePosition(String nodeId, double x, double y) {
        Node node = nodeRepo.findById(nodeId)
                .orElseThrow(() -> new IllegalArgumentException("Node not found: " + nodeId));
        node.setPosX(x);
        node.setPosY(y);
        nodeRepo.save(node);
        return nodeMapper.toStationDto(node);
    }

    @Transactional
    public void deleteNode(String nodeId) {
        List<Edge> relatedEdges = edgeRepo.findBySourceNodeIdOrTargetNodeId(nodeId, nodeId);
        edgeRepo.deleteAll(relatedEdges);
        nodeRepo.deleteById(nodeId);
    }

    private void autoLinkByDomain(Node newNode, Level level) {
        String domain = newNode.getDomainName();
        if (domain == null || domain.isBlank()) return;

        List<Node> allNodes = nodeRepo.findByLevel_LevelId(level.getLevelId());
        for (Node existing : allNodes) {
            if (existing.getNodeId().equals(newNode.getNodeId())) continue;
            if (!"switch".equals(existing.getDeviceType())) continue;
            String existingDomain = existing.getDomainName();
            if (domain.equalsIgnoreCase(existingDomain)) {
                Edge edge = new Edge();
                edge.setEdgeId("edge_" + UUID.randomUUID().toString().substring(0, 8));
                edge.setLevel(level);
                edge.setSourceNodeId(existing.getNodeId());
                edge.setTargetNodeId(newNode.getNodeId());
                edge.setColor("#90a4ae");
                edge.setLabel("100 Mbps");
                edgeRepo.save(edge);
                return;
            }
        }
    }

    private String generateNodeId(CreateNodeRequest req) {
        String prefix = req.getDeviceType() != null ? req.getDeviceType() : "node";
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return prefix + "_" + suffix;
    }
}
