package com.example.Backend.dto;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class GraphDataDto {
    private Map<String, LevelDto> levels = new HashMap<>();
    private Map<String, Map<String, PositionDto>> layouts = new HashMap<>();
    private Map<String, Object> edges = new HashMap<>();

    public GraphDataDto() {
    }

    public Map<String, LevelDto> getLevels() {
        return levels;
    }

    public void setLevels(Map<String, LevelDto> levels) {
        this.levels = levels;
    }

    public Map<String, Map<String, PositionDto>> getLayouts() {
        return layouts;
    }

    public void setLayouts(Map<String, Map<String, PositionDto>> layouts) {
        this.layouts = layouts;
    }

    public Map<String, Object> getEdges() {
        return edges;
    }

    public void setEdges(Map<String, Object> edges) {
        this.edges = edges;
    }
}

