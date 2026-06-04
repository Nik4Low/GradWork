package com.example.Backend.domain;

public class DeviceProps {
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
    private String domainGroup;
    private Integer switchPortCount;
    private String switchVlanConfig;
    private String switchManagementIp;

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
    public String getAddressingType() { return addressingType; }
    public void setAddressingType(String addressingType) { this.addressingType = addressingType; }
    public String getSubnetMask() { return subnetMask; }
    public void setSubnetMask(String subnetMask) { this.subnetMask = subnetMask; }
    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }
    public String getDnsServers() { return dnsServers; }
    public void setDnsServers(String dnsServers) { this.dnsServers = dnsServers; }
    public String getDomainGroup() { return domainGroup; }
    public void setDomainGroup(String domainGroup) { this.domainGroup = domainGroup; }
    public Integer getSwitchPortCount() { return switchPortCount; }
    public void setSwitchPortCount(Integer switchPortCount) { this.switchPortCount = switchPortCount; }
    public String getSwitchVlanConfig() { return switchVlanConfig; }
    public void setSwitchVlanConfig(String switchVlanConfig) { this.switchVlanConfig = switchVlanConfig; }
    public String getSwitchManagementIp() { return switchManagementIp; }
    public void setSwitchManagementIp(String switchManagementIp) { this.switchManagementIp = switchManagementIp; }
}
