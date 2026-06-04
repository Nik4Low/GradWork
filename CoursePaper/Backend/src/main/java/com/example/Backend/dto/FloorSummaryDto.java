package com.example.Backend.dto;

public class FloorSummaryDto {
    private String floorId;
    private String name;
    private Integer sortOrder;
    private String background;
    private int deviceCount;
    private boolean hasDevices;

    public String getFloorId() { return floorId; }
    public void setFloorId(String floorId) { this.floorId = floorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }
    public int getDeviceCount() { return deviceCount; }
    public void setDeviceCount(int deviceCount) { this.deviceCount = deviceCount; }
    public boolean isHasDevices() { return hasDevices; }
    public void setHasDevices(boolean hasDevices) { this.hasDevices = hasDevices; }
}
