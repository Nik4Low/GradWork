package com.example.Backend.repos;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.entities.Floor;

public interface FloorRepo extends CrudRepository<Floor, String> {
    List<Floor> findByLevel_LevelId(String levelId);
    List<Floor> findByLevel_LevelIdOrderBySortOrderAsc(String levelId);
}