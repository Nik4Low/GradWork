package com.example.Backend.dto;

public class CreateNodeRequest {
    private String name;
    private String stationName;
    private String deviceType;
    private String addressingType;
    private String ipAddress;
    private String subnetMask;
    private String gateway;
    private String dnsServers;
    private String macAddress;
    private String domainName;
    private String domainGroup;
    private String operatingSystem;
    private String department;
    private String status;
    private String shape;
    private String color;
    private Integer size;
    private Double x;
    private Double y;
    private String levelId;
    private String nodeRole;
    private String targetLevelId;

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
    private Integer switchPortCount;
    private String switchVlanConfig;
    private String switchManagementIp;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public String getAddressingType() { return addressingType; }
    public void setAddressingType(String addressingType) { this.addressingType = addressingType; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getSubnetMask() { return subnetMask; }
    public void setSubnetMask(String subnetMask) { this.subnetMask = subnetMask; }

    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }

    public String getDnsServers() { return dnsServers; }
    public void setDnsServers(String dnsServers) { this.dnsServers = dnsServers; }

    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDomainGroup() { return domainGroup; }
    public void setDomainGroup(String domainGroup) { this.domainGroup = domainGroup; }

    public String getOperatingSystem() { return operatingSystem; }
    public void setOperatingSystem(String operatingSystem) { this.operatingSystem = operatingSystem; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getShape() { return shape; }
    public void setShape(String shape) { this.shape = shape; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    public Double getX() { return x; }
    public void setX(Double x) { this.x = x; }

    public Double getY() { return y; }
    public void setY(Double y) { this.y = y; }

    public String getLevelId() { return levelId; }
    public void setLevelId(String levelId) { this.levelId = levelId; }

    public String getNodeRole() { return nodeRole; }
    public void setNodeRole(String nodeRole) { this.nodeRole = nodeRole; }

    public String getTargetLevelId() { return targetLevelId; }
    public void setTargetLevelId(String targetLevelId) { this.targetLevelId = targetLevelId; }

    public String getRouterAdminUsername() { return routerAdminUsername; }
    public void setRouterAdminUsername(String routerAdminUsername) { this.routerAdminUsername = routerAdminUsername; }

    public String getRouterAdminPassword() { return routerAdminPassword; }
    public void setRouterAdminPassword(String routerAdminPassword) { this.routerAdminPassword = routerAdminPassword; }

    public String getRouterAdminUrl() { return routerAdminUrl; }
    public void setRouterAdminUrl(String routerAdminUrl) { this.routerAdminUrl = routerAdminUrl; }

    public String getServerDomainName() { return serverDomainName; }
    public void setServerDomainName(String serverDomainName) { this.serverDomainName = serverDomainName; }

    public String getServerDns() { return serverDns; }
    public void setServerDns(String serverDns) { this.serverDns = serverDns; }

    public String getServerDhcp() { return serverDhcp; }
    public void setServerDhcp(String serverDhcp) { this.serverDhcp = serverDhcp; }

    public Integer getServerConnectedStations() { return serverConnectedStations; }
    public void setServerConnectedStations(Integer serverConnectedStations) { this.serverConnectedStations = serverConnectedStations; }

    public String getServerRemoteEndpoint() { return serverRemoteEndpoint; }
    public void setServerRemoteEndpoint(String serverRemoteEndpoint) { this.serverRemoteEndpoint = serverRemoteEndpoint; }

    public String getWorkstationRole() { return workstationRole; }
    public void setWorkstationRole(String workstationRole) { this.workstationRole = workstationRole; }

    public String getWorkstationDomain() { return workstationDomain; }
    public void setWorkstationDomain(String workstationDomain) { this.workstationDomain = workstationDomain; }

    public String getWorkstationLastActivity() { return workstationLastActivity; }
    public void setWorkstationLastActivity(String workstationLastActivity) { this.workstationLastActivity = workstationLastActivity; }

    public String getWorkstationRemoteEndpoint() { return workstationRemoteEndpoint; }
    public void setWorkstationRemoteEndpoint(String workstationRemoteEndpoint) { this.workstationRemoteEndpoint = workstationRemoteEndpoint; }

    public Integer getSwitchPortCount() { return switchPortCount; }
    public void setSwitchPortCount(Integer switchPortCount) { this.switchPortCount = switchPortCount; }

    public String getSwitchVlanConfig() { return switchVlanConfig; }
    public void setSwitchVlanConfig(String switchVlanConfig) { this.switchVlanConfig = switchVlanConfig; }

    public String getSwitchManagementIp() { return switchManagementIp; }
    public void setSwitchManagementIp(String switchManagementIp) { this.switchManagementIp = switchManagementIp; }
}
