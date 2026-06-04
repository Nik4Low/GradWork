package com.example.Backend.repos;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.entities.FloorSlot;

public interface FloorSlotRepo extends CrudRepository<FloorSlot, String> {

    List<FloorSlot> findByFloor_FloorIdOrderBySlotNumberAsc(String floorId);
}
