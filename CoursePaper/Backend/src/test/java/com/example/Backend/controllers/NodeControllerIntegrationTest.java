package com.example.Backend.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.repos.NodeRepo;
import com.example.Backend.services.TopologySeedService;
import com.example.Backend.support.IntegrationTestBase;

@Transactional
@AutoConfigureMockMvc(addFilters = false)
class NodeControllerIntegrationTest extends IntegrationTestBase {

    @Autowired private MockMvc mockMvc;
    @Autowired private TopologySeedService seedService;
    @Autowired private NodeRepo nodeRepo;

    @Test
    void updatePosition_acceptsColonInNodeId() throws Exception {
        seedService.seedIfEmpty();

        mockMvc.perform(put("/api/nodes/{nodeId}/position", "nav:main:district_10")
                .contentType(APPLICATION_JSON)
                .content("{\"x\":412.5,\"y\":287.0}"))
                .andExpect(status().isOk());

        var node = nodeRepo.findById("nav:main:district_10").orElseThrow();
        assertEquals(412.5, node.getPosX(), 0.01);
        assertEquals(287.0, node.getPosY(), 0.01);
    }
}
