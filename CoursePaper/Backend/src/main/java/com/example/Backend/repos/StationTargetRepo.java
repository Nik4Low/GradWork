package com.example.Backend.repos;

import com.example.Backend.entities.StationTarget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StationTargetRepo extends JpaRepository<StationTarget, String> {

    List<StationTarget> findAllByEnabledTrue();
}
