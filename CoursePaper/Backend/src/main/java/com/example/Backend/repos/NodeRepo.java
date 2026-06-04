package com.example.Backend.repos;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.domain.NodeRole;
import com.example.Backend.entities.Node;

public interface NodeRepo extends CrudRepository<Node, String> {
    List<Node> findByLevel_LevelId(String levelId);
    List<Node> findByFloor_FloorId(String floorId);
    Optional<Node> findBySlot_SlotId(String slotId);
    long countByFloor_FloorIdAndNodeRole(String floorId, NodeRole nodeRole);
    long countByLevel_LevelIdAndNodeRole(String levelId, NodeRole nodeRole);
    List<Node> findByTargetLevel_LevelId(String levelId);

    List<Node> findByNodeRole(NodeRole nodeRole);
}
