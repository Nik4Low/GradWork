package com.example.Backend.dto;

import java.util.ArrayList;
import java.util.List;

public class TopologyTreeNodeDto {
    private String id;
    private String name;
    private String levelKind;
    private String parentId;
    private String background;
    private int deviceCount;
    private boolean hasDevices;
    private List<TopologyTreeNodeDto> children = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLevelKind() { return levelKind; }
    public void setLevelKind(String levelKind) { this.levelKind = levelKind; }
    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }
    public int getDeviceCount() { return deviceCount; }
    public void setDeviceCount(int deviceCount) { this.deviceCount = deviceCount; }
    public boolean isHasDevices() { return hasDevices; }
    public void setHasDevices(boolean hasDevices) { this.hasDevices = hasDevices; }
    public List<TopologyTreeNodeDto> getChildren() { return children; }
    public void setChildren(List<TopologyTreeNodeDto> children) { this.children = children; }
}
