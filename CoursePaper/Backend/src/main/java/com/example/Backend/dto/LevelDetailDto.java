package com.example.Backend.dto;

import java.util.ArrayList;
import java.util.List;

public class LevelDetailDto extends LevelDto {

    private String id;
    private String levelType;
    private String levelKind;
    private String parentId;
    private int deviceCount;
    private boolean hasDevices;
    private List<FloorSummaryDto> floorSummaries = new ArrayList<>();
    private List<BreadcrumbItemDto> breadcrumbs = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLevelType() { return levelType; }
    public void setLevelType(String levelType) { this.levelType = levelType; }

    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    public String getLevelKind() { return levelKind; }
    public void setLevelKind(String levelKind) { this.levelKind = levelKind; }

    public int getDeviceCount() { return deviceCount; }
    public void setDeviceCount(int deviceCount) { this.deviceCount = deviceCount; }

    public boolean isHasDevices() { return hasDevices; }
    public void setHasDevices(boolean hasDevices) { this.hasDevices = hasDevices; }

    public List<FloorSummaryDto> getFloorSummaries() { return floorSummaries; }
    public void setFloorSummaries(List<FloorSummaryDto> floorSummaries) { this.floorSummaries = floorSummaries; }

    public List<BreadcrumbItemDto> getBreadcrumbs() { return breadcrumbs; }
    public void setBreadcrumbs(List<BreadcrumbItemDto> breadcrumbs) { this.breadcrumbs = breadcrumbs; }
}
