package com.example.Backend.dto;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class LevelDto {
    private String name;
    private String background;
    private Map<String, Object> edges = new HashMap<>();
    private Map<String, NodeDto> nodes = new HashMap<>();
    private Map<String, FloorDto> floors = new HashMap<>();

    public LevelDto() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public Map<String, Object> getEdges() {
        return edges;
    }

    public void setEdges(Map<String, Object> edges) {
        this.edges = edges;
    }

    public Map<String, NodeDto> getNodes() {
        return nodes;
    }

    public void setNodes(Map<String, NodeDto> nodes) {
        this.nodes = nodes;
    }

    public Map<String, FloorDto> getFloors() {
        return floors;
    }

    public void setFloors(Map<String, FloorDto> floors) {
        this.floors = floors;
    }
}

