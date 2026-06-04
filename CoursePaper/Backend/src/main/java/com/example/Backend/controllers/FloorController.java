package com.example.Backend.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.Backend.dto.FloorDetailDto;
import com.example.Backend.dto.FloorSlotDto;
import com.example.Backend.dto.SlotAssignRequest;
import com.example.Backend.entities.Floor;
import com.example.Backend.repos.FloorRepo;
import com.example.Backend.services.SvgSlotsImporter;
import com.example.Backend.services.TopologyHierarchyService;

@RestController
@RequestMapping("/api/floors")
public class FloorController {

    private final TopologyHierarchyService hierarchyService;
    private final SvgSlotsImporter svgSlotsImporter;
    private final FloorRepo floorRepo;

    public FloorController(TopologyHierarchyService hierarchyService,
                           SvgSlotsImporter svgSlotsImporter,
                           FloorRepo floorRepo) {
        this.hierarchyService = hierarchyService;
        this.svgSlotsImporter = svgSlotsImporter;
        this.floorRepo = floorRepo;
    }

    @GetMapping("/{floorId}")
    public FloorDetailDto getFloor(@PathVariable String floorId) {
        return hierarchyService.getFloorDetail(floorId);
    }

    @GetMapping("/{floorId}/slots")
    public List<FloorSlotDto> getSlots(@PathVariable String floorId) {
        return hierarchyService.getFloorSlots(floorId);
    }

    @PutMapping("/{floorId}/slots/{slotId}/assign")
    public FloorSlotDto assignSlot(@PathVariable String floorId,
                                   @PathVariable String slotId,
                                   @RequestBody SlotAssignRequest request) {
        String nodeId = request != null ? request.getNodeId() : null;
        return hierarchyService.assignNodeToSlot(floorId, slotId, nodeId);
    }

    @PostMapping("/{floorId}/slots/import")
    public ResponseEntity<ImportResult> importSlots(@PathVariable String floorId,
                                                      @RequestParam("file") MultipartFile file,
                                                      @RequestParam(defaultValue = "true") boolean replace) throws Exception {
        Floor floor = floorRepo.findById(floorId)
                .orElseThrow(() -> new IllegalArgumentException("Floor not found: " + floorId));
        int count = svgSlotsImporter.importSlots(floor, file.getInputStream(), replace);
        return ResponseEntity.ok(new ImportResult(count));
    }

    public record ImportResult(int imported) {}
}
