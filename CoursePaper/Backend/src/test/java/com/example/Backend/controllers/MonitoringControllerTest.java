package com.example.Backend.controllers;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.Backend.dto.StationDto;
import com.example.Backend.security.JwtAuthenticationFilter;
import com.example.Backend.services.MonitoringService;

@WebMvcTest(controllers = MonitoringController.class)
@AutoConfigureMockMvc(addFilters = false)
class MonitoringControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MonitoringService monitoringService;

    @MockitoBean
    @SuppressWarnings("unused")
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void stations_returnsOkAndEmptyArray() throws Exception {
        when(monitoringService.getStations()).thenReturn(List.of());

        mockMvc.perform(get("/api/monitor/stations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void station_returnsMockedDto() throws Exception {
        StationDto dto = new StationDto();
        dto.setId("ws01");
        dto.setName("WS01");
        when(monitoringService.getStation("ws01")).thenReturn(java.util.Optional.of(dto));

        mockMvc.perform(get("/api/monitor/stations/ws01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("ws01"));
    }
}
