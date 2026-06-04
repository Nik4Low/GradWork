package com.example.Backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.Backend.dto.CreateNodeRequest;
import com.example.Backend.dto.PositionRequest;
import com.example.Backend.dto.StationDto;
import com.example.Backend.dto.UpdateNodeRequest;
import com.example.Backend.services.NodeService;

@RestController
@RequestMapping("/api/nodes")
public class NodeController {

    private final NodeService nodeService;

    public NodeController(NodeService nodeService) {
        this.nodeService = nodeService;
    }

    @PostMapping
    public ResponseEntity<StationDto> createNode(@RequestBody CreateNodeRequest request) {
        StationDto created = nodeService.createNode(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{nodeId}")
    public ResponseEntity<StationDto> updateNode(@PathVariable String nodeId,
                                                  @RequestBody UpdateNodeRequest request) {
        try {
            StationDto updated = nodeService.updateNode(nodeId, request);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{nodeId}/position")
    public ResponseEntity<StationDto> updatePosition(@PathVariable String nodeId,
                                                      @RequestBody PositionRequest request) {
        try {
            StationDto updated = nodeService.updatePosition(nodeId, request.getX(), request.getY());
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{nodeId}")
    public ResponseEntity<Void> deleteNode(@PathVariable String nodeId) {
        try {
            nodeService.deleteNode(nodeId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
