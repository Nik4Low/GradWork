package com.example.Backend.dto;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class FloorDto {
    private String name;
    private String floorId;
    private String background;
    private Integer sortOrder;
    private Map<String, Object> edges = new HashMap<>();
    private Map<String, NodeDto> nodes = new HashMap<>();

    public FloorDto() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFloorId() {
        return floorId;
    }

    public void setFloorId(String floorId) {
        this.floorId = floorId;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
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
}

