package com.example.Backend.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.Backend.services.TopologyCleanupService;
import com.example.Backend.services.TopologyCleanupService.CleanupResult;

@RestController
@RequestMapping("/api/admin/topology")
public class AdminTopologyController {

    private final TopologyCleanupService cleanupService;

    public AdminTopologyController(TopologyCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    /** Idempotent: removes legacy {@code main} branch and duplicate {@code ws01.lab.local} node. */
    @PostMapping("/cleanup-legacy")
    public ResponseEntity<CleanupResult> cleanupLegacy() {
        CleanupResult result = cleanupService.cleanupLegacyTopology();
        if (!result.changed()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(result);
    }
}
