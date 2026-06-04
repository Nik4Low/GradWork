package com.example.Backend.repos;

import com.example.Backend.entities.MetricSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MetricSnapshotRepo extends JpaRepository<MetricSnapshot, Long> {

    Optional<MetricSnapshot> findTopByHostnameIgnoreCaseOrderByTimestampDesc(String hostname);

    List<MetricSnapshot> findByHostnameIgnoreCaseAndTimestampAfterOrderByTimestampAsc(
            String hostname, LocalDateTime since);
}
