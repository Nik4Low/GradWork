package com.example.Backend.repos;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.entities.Edge;

public interface EdgeRepo extends CrudRepository<Edge, String> {
    List<Edge> findByLevel_LevelId(String levelId);
    List<Edge> findByFloor_FloorId(String floorId);
    List<Edge> findBySourceNodeIdOrTargetNodeId(String sourceNodeId, String targetNodeId);
}
