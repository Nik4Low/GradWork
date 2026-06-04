package com.example.Backend.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.Backend.dto.BreadcrumbItemDto;
import com.example.Backend.dto.FloorSummaryDto;
import com.example.Backend.dto.GraphDataDto;
import com.example.Backend.dto.LevelDetailDto;
import com.example.Backend.dto.LevelDto;
import com.example.Backend.dto.LevelSummaryDto;
import com.example.Backend.dto.NodeDto;
import com.example.Backend.dto.TopologyTreeNodeDto;
import com.example.Backend.services.TopologyHierarchyService;
import com.example.Backend.services.TopologyService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TopologyController {
    private static final Logger log = LoggerFactory.getLogger(TopologyController.class);

    private final TopologyService topologyService;
    private final TopologyHierarchyService hierarchyService;

    public TopologyController(TopologyService topologyService,
                              TopologyHierarchyService hierarchyService) {
        this.topologyService = topologyService;
        this.hierarchyService = hierarchyService;
    }

    @GetMapping("/topology/tree")
    public List<TopologyTreeNodeDto> getTree(
            @RequestParam(defaultValue = "false") boolean buildingsWithDevicesOnly) {
        return hierarchyService.getTree(buildingsWithDevicesOnly);
    }

    @GetMapping("/topology/levels")
    public List<LevelSummaryDto> listLevels(
            @RequestParam(required = false) Boolean hasDevices,
            @RequestParam(required = false) String levelKind) {
        return hierarchyService.listLevels(hasDevices, levelKind);
    }

    @GetMapping("/topology/levels/{levelId}")
    public LevelDetailDto getLevel(@PathVariable String levelId) {
        return hierarchyService.getLevelDetail(levelId);
    }

    @GetMapping("/topology/buildings/{buildingId}/floors")
    public List<FloorSummaryDto> listBuildingFloors(@PathVariable String buildingId) {
        return hierarchyService.listFloorSummaries(buildingId);
    }

    @GetMapping("/topology/breadcrumbs/{levelId}")
    public List<BreadcrumbItemDto> getBreadcrumbs(@PathVariable String levelId) {
        return hierarchyService.getBreadcrumbs(levelId);
    }

    /** @deprecated use /topology/levels/{id} — kept for legacy clients that still GET /topology */
    @Deprecated
    @GetMapping("/topology")
    public GraphDataDto getTopology() {
        return topologyService.exportGraph();
    }

    @PostMapping("/topology")
    public GraphDataDto upsertTopology(@RequestBody GraphDataDto payload,
                                       @RequestParam(defaultValue = "false") boolean reset,
                                       @RequestParam(defaultValue = "false") boolean prune) {
        if (reset) {
            log.info("Topology full reset requested");
            return topologyService.resetTopology(payload);
        }
        return topologyService.upsertTopology(payload, prune);
    }

    @PutMapping("/topology/levels/{levelId}")
    public GraphDataDto upsertLevel(@PathVariable String levelId, @RequestBody LevelDto payload) {
        return topologyService.upsertLevel(levelId, payload, false);
    }

    @DeleteMapping("/topology/levels/{levelId}")
    public ResponseEntity<Void> deleteLevel(@PathVariable String levelId) {
        if (!topologyService.deleteLevel(levelId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/topology/levels/{levelId}/nodes")
    public GraphDataDto upsertLevelNodes(@PathVariable String levelId,
                                         @RequestBody Map<String, NodeDto> nodes) {
        return topologyService.upsertLevelNodes(levelId, nodes);
    }
}
