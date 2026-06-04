package com.example.Backend.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.security.JwtAuthenticationFilter;
import com.example.Backend.services.metricshub.OtlpMetricsIngestService;

import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.metrics.v1.Gauge;
import io.opentelemetry.proto.metrics.v1.Metric;
import io.opentelemetry.proto.metrics.v1.NumberDataPoint;
import io.opentelemetry.proto.metrics.v1.ResourceMetrics;
import io.opentelemetry.proto.metrics.v1.ScopeMetrics;
import io.opentelemetry.proto.resource.v1.Resource;

@WebMvcTest(controllers = OtlpMetricsIngestController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "monitoring.transport=metricshub")
class OtlpMetricsIngestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OtlpMetricsIngestService ingestService;

    @MockitoBean
    @SuppressWarnings("unused")
    private MetricshubProperties metricshubProperties;

    @MockitoBean
    @SuppressWarnings("unused")
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void ingest_acceptsProtobuf() throws Exception {
        byte[] body = ExportMetricsServiceRequest.newBuilder()
                .addResourceMetrics(ResourceMetrics.newBuilder()
                        .setResource(Resource.newBuilder()
                                .addAttributes(KeyValue.newBuilder()
                                        .setKey("host.name")
                                        .setValue(AnyValue.newBuilder().setStringValue("LAB-DC"))))
                        .addScopeMetrics(ScopeMetrics.newBuilder()
                                .addMetrics(Metric.newBuilder()
                                        .setName("metricshub.host.observed")
                                        .setGauge(Gauge.newBuilder()
                                                .addDataPoints(NumberDataPoint.newBuilder()
                                                        .setAsDouble(1.0))))))
                .build()
                .toByteArray();

        mockMvc.perform(post("/internal/v1/metrics")
                        .contentType(MediaType.parseMediaType("application/x-protobuf"))
                        .content(body))
                .andExpect(status().isOk());

        verify(ingestService).ingest(any());
    }
}
