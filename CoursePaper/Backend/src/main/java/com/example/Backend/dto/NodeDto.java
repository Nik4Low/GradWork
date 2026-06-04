package com.example.Backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class NodeDto {
    private String name;
    private String shape;
    private String color;
    private Integer size;
    private String childLayer;
    private String targetLevelId;
    private String nodeRole;
    private Double x;
    private Double y;
    private String icon;
    private Boolean hideIcon;
    private Boolean draggable;
    private Integer borderRadius;
    private Integer strokeWidth;
    private String strokeColor;
    private String strokeDasharray;
    private String labelDirection;
    private String labelPosition;
    private String fontFamily;
    private String fontColor;
    private Integer fontSize;
    private String deviceType;
    private String ipAddress;
    private String macAddress;
    private String operatingSystem;
    private String department;
    private String status;
    private Double cpuLoad;
    private Double memoryLoad;
    private Double networkInKbps;
    private Double networkOutKbps;
    private String routerAdminUsername;
    private String routerAdminPassword;
    private String routerAdminUrl;
    private String serverDomainName;
    private String serverDns;
    private String serverDhcp;
    private Integer serverConnectedStations;
    private String serverRemoteEndpoint;
    private String workstationRole;
    private String workstationDomain;
    private String workstationLastActivity;
    private String workstationRemoteEndpoint;
    private String addressingType;
    private String subnetMask;
    private String gateway;
    private String dnsServers;
    private String domainName;
    private String domainGroup;
    private String stationName;
    private Integer switchPortCount;
    private String switchVlanConfig;
    private String switchManagementIp;

    public NodeDto() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShape() {
        return shape;
    }

    public void setShape(String shape) {
        this.shape = shape;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public String getChildLayer() {
        return childLayer;
    }

    public void setChildLayer(String childLayer) {
        this.childLayer = childLayer;
    }

    public String getTargetLevelId() {
        return targetLevelId;
    }

    public void setTargetLevelId(String targetLevelId) {
        this.targetLevelId = targetLevelId;
    }

    public String getNodeRole() {
        return nodeRole;
    }

    public void setNodeRole(String nodeRole) {
        this.nodeRole = nodeRole;
    }

    public Double getX() {
        return x;
    }

    public void setX(Double x) {
        this.x = x;
    }

    public Double getY() {
        return y;
    }

    public void setY(Double y) {
        this.y = y;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Boolean getHideIcon() {
        return hideIcon;
    }

    public void setHideIcon(Boolean hideIcon) {
        this.hideIcon = hideIcon;
    }

    public Boolean getDraggable() {
        return draggable;
    }

    public void setDraggable(Boolean draggable) {
        this.draggable = draggable;
    }

    public Integer getBorderRadius() {
        return borderRadius;
    }

    public void setBorderRadius(Integer borderRadius) {
        this.borderRadius = borderRadius;
    }

    public Integer getStrokeWidth() {
        return strokeWidth;
    }

    public void setStrokeWidth(Integer strokeWidth) {
        this.strokeWidth = strokeWidth;
    }

    public String getStrokeColor() {
        return strokeColor;
    }

    public void setStrokeColor(String strokeColor) {
        this.strokeColor = strokeColor;
    }

    public String getStrokeDasharray() {
        return strokeDasharray;
    }

    public void setStrokeDasharray(String strokeDasharray) {
        this.strokeDasharray = strokeDasharray;
    }

    public String getLabelDirection() {
        return labelDirection;
    }

    public void setLabelDirection(String labelDirection) {
        this.labelDirection = labelDirection;
    }

    public String getLabelPosition() {
        return labelPosition;
    }

    public void setLabelPosition(String labelPosition) {
        this.labelPosition = labelPosition;
    }

    public String getFontFamily() {
        return fontFamily;
    }

    public void setFontFamily(String fontFamily) {
        this.fontFamily = fontFamily;
    }

    public String getFontColor() {
        return fontColor;
    }

    public void setFontColor(String fontColor) {
        this.fontColor = fontColor;
    }

    public Integer getFontSize() {
        return fontSize;
    }

    public void setFontSize(Integer fontSize) {
        this.fontSize = fontSize;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getCpuLoad() {
        return cpuLoad;
    }

    public void setCpuLoad(Double cpuLoad) {
        this.cpuLoad = cpuLoad;
    }

    public Double getMemoryLoad() {
        return memoryLoad;
    }

    public void setMemoryLoad(Double memoryLoad) {
        this.memoryLoad = memoryLoad;
    }

    public Double getNetworkInKbps() {
        return networkInKbps;
    }

    public void setNetworkInKbps(Double networkInKbps) {
        this.networkInKbps = networkInKbps;
    }

    public Double getNetworkOutKbps() {
        return networkOutKbps;
    }

    public void setNetworkOutKbps(Double networkOutKbps) {
        this.networkOutKbps = networkOutKbps;
    }

    public String getRouterAdminUsername() {
        return routerAdminUsername;
    }

    public void setRouterAdminUsername(String routerAdminUsername) {
        this.routerAdminUsername = routerAdminUsername;
    }

    public String getRouterAdminPassword() {
        return routerAdminPassword;
    }

    public void setRouterAdminPassword(String routerAdminPassword) {
        this.routerAdminPassword = routerAdminPassword;
    }

    public String getRouterAdminUrl() {
        return routerAdminUrl;
    }

    public void setRouterAdminUrl(String routerAdminUrl) {
        this.routerAdminUrl = routerAdminUrl;
    }

    public String getServerDomainName() {
        return serverDomainName;
    }

    public void setServerDomainName(String serverDomainName) {
        this.serverDomainName = serverDomainName;
    }

    public String getServerDns() {
        return serverDns;
    }

    public void setServerDns(String serverDns) {
        this.serverDns = serverDns;
    }

    public String getServerDhcp() {
        return serverDhcp;
    }

    public void setServerDhcp(String serverDhcp) {
        this.serverDhcp = serverDhcp;
    }

    public Integer getServerConnectedStations() {
        return serverConnectedStations;
    }

    public void setServerConnectedStations(Integer serverConnectedStations) {
        this.serverConnectedStations = serverConnectedStations;
    }

    public String getServerRemoteEndpoint() {
        return serverRemoteEndpoint;
    }

    public void setServerRemoteEndpoint(String serverRemoteEndpoint) {
        this.serverRemoteEndpoint = serverRemoteEndpoint;
    }

    public String getWorkstationRole() {
        return workstationRole;
    }

    public void setWorkstationRole(String workstationRole) {
        this.workstationRole = workstationRole;
    }

    public String getWorkstationDomain() {
        return workstationDomain;
    }

    public void setWorkstationDomain(String workstationDomain) {
        this.workstationDomain = workstationDomain;
    }

    public String getWorkstationLastActivity() {
        return workstationLastActivity;
    }

    public void setWorkstationLastActivity(String workstationLastActivity) {
        this.workstationLastActivity = workstationLastActivity;
    }

    public String getWorkstationRemoteEndpoint() {
        return workstationRemoteEndpoint;
    }

    public void setWorkstationRemoteEndpoint(String workstationRemoteEndpoint) {
        this.workstationRemoteEndpoint = workstationRemoteEndpoint;
    }

    public String getAddressingType() {
        return addressingType;
    }

    public void setAddressingType(String addressingType) {
        this.addressingType = addressingType;
    }

    public String getSubnetMask() {
        return subnetMask;
    }

    public void setSubnetMask(String subnetMask) {
        this.subnetMask = subnetMask;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public String getDnsServers() {
        return dnsServers;
    }

    public void setDnsServers(String dnsServers) {
        this.dnsServers = dnsServers;
    }

    public String getDomainName() {
        return domainName;
    }

    public void setDomainName(String domainName) {
        this.domainName = domainName;
    }

    public String getDomainGroup() {
        return domainGroup;
    }

    public void setDomainGroup(String domainGroup) {
        this.domainGroup = domainGroup;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public Integer getSwitchPortCount() { return switchPortCount; }
    public void setSwitchPortCount(Integer switchPortCount) { this.switchPortCount = switchPortCount; }

    public String getSwitchVlanConfig() { return switchVlanConfig; }
    public void setSwitchVlanConfig(String switchVlanConfig) { this.switchVlanConfig = switchVlanConfig; }

    public String getSwitchManagementIp() { return switchManagementIp; }
    public void setSwitchManagementIp(String switchManagementIp) { this.switchManagementIp = switchManagementIp; }
}
