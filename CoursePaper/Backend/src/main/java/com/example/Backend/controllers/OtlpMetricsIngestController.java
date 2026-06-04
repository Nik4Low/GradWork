package com.example.Backend.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.services.metricshub.OtlpMetricsIngestService;
import com.google.protobuf.InvalidProtocolBufferException;

@RestController
@ConditionalOnProperty(name = "monitoring.transport", havingValue = "metricshub")
public class OtlpMetricsIngestController {

    private static final Logger log = LoggerFactory.getLogger(OtlpMetricsIngestController.class);

    private final OtlpMetricsIngestService ingestService;
    private final MetricshubProperties properties;

    public OtlpMetricsIngestController(OtlpMetricsIngestService ingestService,
                                       MetricshubProperties properties) {
        this.ingestService = ingestService;
        this.properties = properties;
    }

    @PostMapping(path = "${monitoring.metricshub.otlp-path:/internal/v1/metrics}",
            consumes = {"application/x-protobuf", "application/protobuf", "application/octet-stream"})
    public ResponseEntity<Void> ingest(@RequestBody byte[] body) {
        try {
            ingestService.ingest(body);
            return ResponseEntity.ok().build();
        } catch (InvalidProtocolBufferException e) {
            log.warn("Invalid OTLP payload on {}: {}", properties.getOtlpPath(), e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }
}
