package com.example.Backend.dto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FloorDetailDto {
    private String floorId;
    private String name;
    private String background;
    private Integer sortOrder;
    private String buildingId;
    private String buildingName;
    private int deviceCount;
    private boolean hasDevices;
    private Map<String, NodeDto> nodes = new HashMap<>();
    private Map<String, Object> edges = new HashMap<>();
    private List<FloorSlotDto> slots = new ArrayList<>();
    private List<BreadcrumbItemDto> breadcrumbs = new ArrayList<>();

    public String getFloorId() { return floorId; }
    public void setFloorId(String floorId) { this.floorId = floorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getBuildingId() { return buildingId; }
    public void setBuildingId(String buildingId) { this.buildingId = buildingId; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public int getDeviceCount() { return deviceCount; }
    public void setDeviceCount(int deviceCount) { this.deviceCount = deviceCount; }
    public boolean isHasDevices() { return hasDevices; }
    public void setHasDevices(boolean hasDevices) { this.hasDevices = hasDevices; }
    public Map<String, NodeDto> getNodes() { return nodes; }
    public void setNodes(Map<String, NodeDto> nodes) { this.nodes = nodes; }
    public Map<String, Object> getEdges() { return edges; }
    public void setEdges(Map<String, Object> edges) { this.edges = edges; }
    public List<FloorSlotDto> getSlots() { return slots; }
    public void setSlots(List<FloorSlotDto> slots) { this.slots = slots; }
    public List<BreadcrumbItemDto> getBreadcrumbs() { return breadcrumbs; }
    public void setBreadcrumbs(List<BreadcrumbItemDto> breadcrumbs) { this.breadcrumbs = breadcrumbs; }
}
