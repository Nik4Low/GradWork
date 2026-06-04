package com.example.Backend.entities;



import com.example.Backend.domain.DeviceProps;

import com.example.Backend.domain.NodeRole;

import com.example.Backend.domain.RenderStyle;



import jakarta.persistence.Column;

import jakarta.persistence.Entity;

import jakarta.persistence.EnumType;

import jakarta.persistence.Enumerated;

import jakarta.persistence.Id;

import jakarta.persistence.JoinColumn;

import jakarta.persistence.ManyToOne;

import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;

import org.hibernate.type.SqlTypes;



@Entity

@Table(name = "nodes")

public class Node {



    @Id

    @Column(name = "node_id")

    private String nodeId;



    @ManyToOne

    @JoinColumn(name = "level_id", referencedColumnName = "level_id")

    private Level level;



    @ManyToOne

    @JoinColumn(name = "floor_id", referencedColumnName = "floor_id")

    private Floor floor;



    @Column(name = "name")

    private String name;



    @Column(name = "station_name")

    private String stationName;



    @Enumerated(EnumType.STRING)

    @Column(name = "node_role")

    private NodeRole nodeRole = NodeRole.GENERIC;



    @Column(name = "device_type")

    private String deviceType;



    @Column(name = "status")

    private String status;



    @Column(name = "ip_address")

    private String ipAddress;



    @Column(name = "mac_address")

    private String macAddress;



    @Column(name = "operating_system")

    private String operatingSystem;



    @Column(name = "domain_name")

    private String domainName;



    @Column(name = "department")

    private String department;



    @Column(name = "cpu_load")

    private Double cpuLoad;



    @Column(name = "memory_load")

    private Double memoryLoad;



    @Column(name = "network_in_kbps")

    private Double networkInKbps;



    @Column(name = "network_out_kbps")

    private Double networkOutKbps;



    @Column(name = "pos_x")

    private Double posX;



    @Column(name = "pos_y")

    private Double posY;



    @ManyToOne

    @JoinColumn(name = "target_level_id", referencedColumnName = "level_id")

    private Level targetLevel;



    @ManyToOne

    @JoinColumn(name = "slot_id", referencedColumnName = "slot_id")

    private FloorSlot slot;



    @JdbcTypeCode(SqlTypes.JSON)

    @Column(name = "device_props")

    private DeviceProps deviceProps = new DeviceProps();



    @JdbcTypeCode(SqlTypes.JSON)

    @Column(name = "render_style")

    private RenderStyle renderStyle = new RenderStyle();



    public Node() {}



    /** @deprecated use {@link #getTargetLevel()} */

    @Deprecated

    public Level getChildLayer() { return targetLevel; }



    /** @deprecated use {@link #setTargetLevel(Level)} */

    @Deprecated

    public void setChildLayer(Level targetLevel) { this.targetLevel = targetLevel; }



    public String getNodeId() { return nodeId; }

    public void setNodeId(String nodeId) { this.nodeId = nodeId; }

    public Level getLevel() { return level; }

    public void setLevel(Level level) { this.level = level; }

    public Floor getFloor() { return floor; }

    public void setFloor(Floor floor) { this.floor = floor; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getStationName() { return stationName; }

    public void setStationName(String stationName) { this.stationName = stationName; }

    public NodeRole getNodeRole() { return nodeRole; }

    public void setNodeRole(NodeRole nodeRole) { this.nodeRole = nodeRole; }

    public String getDeviceType() { return deviceType; }

    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }

    public String getIpAddress() { return ipAddress; }

    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getMacAddress() { return macAddress; }

    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }

    public String getOperatingSystem() { return operatingSystem; }

    public void setOperatingSystem(String operatingSystem) { this.operatingSystem = operatingSystem; }

    public String getDomainName() { return domainName; }

    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDepartment() { return department; }

    public void setDepartment(String department) { this.department = department; }

    public Double getCpuLoad() { return cpuLoad; }

    public void setCpuLoad(Double cpuLoad) { this.cpuLoad = cpuLoad; }

    public Double getMemoryLoad() { return memoryLoad; }

    public void setMemoryLoad(Double memoryLoad) { this.memoryLoad = memoryLoad; }

    public Double getNetworkInKbps() { return networkInKbps; }

    public void setNetworkInKbps(Double networkInKbps) { this.networkInKbps = networkInKbps; }

    public Double getNetworkOutKbps() { return networkOutKbps; }

    public void setNetworkOutKbps(Double networkOutKbps) { this.networkOutKbps = networkOutKbps; }

    public Double getPosX() { return posX; }

    public void setPosX(Double posX) { this.posX = posX; }

    public Double getPosY() { return posY; }

    public void setPosY(Double posY) { this.posY = posY; }

    public Level getTargetLevel() { return targetLevel; }

    public void setTargetLevel(Level targetLevel) { this.targetLevel = targetLevel; }

    public FloorSlot getSlot() { return slot; }

    public void setSlot(FloorSlot slot) { this.slot = slot; }

    public DeviceProps getDeviceProps() { return deviceProps; }

    public void setDeviceProps(DeviceProps deviceProps) { this.deviceProps = deviceProps; }

    public RenderStyle getRenderStyle() { return renderStyle; }

    public void setRenderStyle(RenderStyle renderStyle) { this.renderStyle = renderStyle; }

}

