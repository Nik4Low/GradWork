package com.example.Backend.dto;

public class LevelSummaryDto {

    private String id;
    private String name;
    private String levelType;
    private String levelKind;
    private String parentId;
    private String background;
    private int deviceCount;
    private boolean hasDevices;

    public LevelSummaryDto() {}

    public LevelSummaryDto(String id, String name, String levelType, String parentId, String background) {
        this.id = id;
        this.name = name;
        this.levelType = levelType;
        this.parentId = parentId;
        this.background = background;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLevelType() { return levelType; }
    public void setLevelType(String levelType) { this.levelType = levelType; }

    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }

    public String getLevelKind() { return levelKind; }
    public void setLevelKind(String levelKind) { this.levelKind = levelKind; }

    public int getDeviceCount() { return deviceCount; }
    public void setDeviceCount(int deviceCount) { this.deviceCount = deviceCount; }

    public boolean isHasDevices() { return hasDevices; }
    public void setHasDevices(boolean hasDevices) { this.hasDevices = hasDevices; }
}
