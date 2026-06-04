package com.example.Backend.repos;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.entities.Level;

public interface LevelRepo extends CrudRepository<Level, String> {

    List<Level> findByParentIsNullOrderByNameAsc();

    List<Level> findByParent_LevelIdOrderByNameAsc(String parentLevelId);
}