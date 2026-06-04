package com.example.Backend.services;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.example.Backend.domain.DeviceProps;
import com.example.Backend.domain.RenderStyle;
import com.example.Backend.dto.CreateNodeRequest;
import com.example.Backend.dto.NodeDto;
import com.example.Backend.dto.StationDto;
import com.example.Backend.dto.UpdateNodeRequest;
import com.example.Backend.entities.Level;
import com.example.Backend.entities.Node;
import com.example.Backend.util.NumberCoercion;

@Component
public class NodeMapper {

    private final FieldEncryptionService encryptionService;

    public NodeMapper(FieldEncryptionService encryptionService) {
        this.encryptionService = encryptionService;
    }

    public NodeDto toNodeDto(Node node) {
        if (node == null) {
            return null;
        }
        NodeDto dto = new NodeDto();
        dto.setName(node.getName());
        dto.setDeviceType(node.getDeviceType());
        dto.setIpAddress(node.getIpAddress());
        dto.setMacAddress(node.getMacAddress());
        dto.setOperatingSystem(node.getOperatingSystem());
        dto.setDepartment(node.getDepartment());
        dto.setStatus(node.getStatus());
        dto.setCpuLoad(node.getCpuLoad());
        dto.setMemoryLoad(node.getMemoryLoad());
        dto.setNetworkInKbps(node.getNetworkInKbps());
        dto.setNetworkOutKbps(node.getNetworkOutKbps());
        dto.setStationName(node.getStationName());
        dto.setDomainName(node.getDomainName());
        if (node.getTargetLevel() != null) {
            dto.setChildLayer(node.getTargetLevel().getLevelId());
            dto.setTargetLevelId(node.getTargetLevel().getLevelId());
        }
        if (node.getNodeRole() != null) {
            dto.setNodeRole(node.getNodeRole().name());
        }
        if (node.getPosX() != null) {
            dto.setX(node.getPosX());
        }
        if (node.getPosY() != null) {
            dto.setY(node.getPosY());
        }
        applyRenderStyleToDto(dto, safeRenderStyle(node));
        applyDevicePropsToDto(dto, safeDeviceProps(node));
        return dto;
    }

    public StationDto toStationDto(Node node) {
        StationDto dto = new StationDto();
        dto.setId(node.getNodeId());
        dto.setName(node.getName());
        dto.setStationName(node.getStationName());
        dto.setDeviceType(node.getDeviceType());
        dto.setIpAddress(node.getIpAddress());
        dto.setMacAddress(node.getMacAddress());
        dto.setOperatingSystem(node.getOperatingSystem());
        dto.setDepartment(node.getDepartment());
        dto.setStatus(node.getStatus());
        dto.setCpuLoad(node.getCpuLoad());
        dto.setMemoryLoad(node.getMemoryLoad());
        dto.setNetworkInKbps(node.getNetworkInKbps());
        dto.setNetworkOutKbps(node.getNetworkOutKbps());
        dto.setDomainName(node.getDomainName());
        DeviceProps props = safeDeviceProps(node);
        dto.setAddressingType(props.getAddressingType());
        dto.setSubnetMask(props.getSubnetMask());
        dto.setGateway(props.getGateway());
        dto.setDnsServers(props.getDnsServers());
        dto.setDomainGroup(props.getDomainGroup());
        dto.setRouterAdminUsername(props.getRouterAdminUsername());
        dto.setRouterAdminPassword(encryptionService.decrypt(props.getRouterAdminPassword()));
        dto.setRouterAdminUrl(props.getRouterAdminUrl());
        dto.setServerDomainName(props.getServerDomainName());
        dto.setServerDns(props.getServerDns());
        dto.setServerDhcp(props.getServerDhcp());
        dto.setServerConnectedStations(props.getServerConnectedStations());
        dto.setServerRemoteEndpoint(props.getServerRemoteEndpoint());
        dto.setWorkstationRole(props.getWorkstationRole());
        dto.setWorkstationDomain(props.getWorkstationDomain());
        dto.setWorkstationLastActivity(props.getWorkstationLastActivity());
        dto.setWorkstationRemoteEndpoint(props.getWorkstationRemoteEndpoint());
        dto.setSwitchPortCount(props.getSwitchPortCount());
        dto.setSwitchVlanConfig(props.getSwitchVlanConfig());
        dto.setSwitchManagementIp(props.getSwitchManagementIp());
        if (node.getPosX() != null && node.getPosY() != null) {
            dto.setX(node.getPosX());
            dto.setY(node.getPosY());
        }
        return dto;
    }

    public void applyNodeDto(Node node, NodeDto dto, Map<String, Level> levelMap) {
        if (dto.getName() != null) node.setName(dto.getName());
        if (dto.getDeviceType() != null) node.setDeviceType(dto.getDeviceType());
        if (dto.getIpAddress() != null) node.setIpAddress(dto.getIpAddress());
        if (dto.getMacAddress() != null) node.setMacAddress(dto.getMacAddress());
        if (dto.getOperatingSystem() != null) node.setOperatingSystem(dto.getOperatingSystem());
        if (dto.getDepartment() != null) node.setDepartment(dto.getDepartment());
        if (dto.getStatus() != null) node.setStatus(dto.getStatus());
        if (dto.getCpuLoad() != null) node.setCpuLoad(dto.getCpuLoad());
        if (dto.getMemoryLoad() != null) node.setMemoryLoad(dto.getMemoryLoad());
        if (dto.getNetworkInKbps() != null) node.setNetworkInKbps(dto.getNetworkInKbps());
        if (dto.getNetworkOutKbps() != null) node.setNetworkOutKbps(dto.getNetworkOutKbps());
        if (dto.getStationName() != null) node.setStationName(dto.getStationName());
        if (dto.getDomainName() != null) node.setDomainName(dto.getDomainName());
        if (dto.getChildLayer() != null && levelMap != null) {
            node.setTargetLevel(levelMap.get(dto.getChildLayer()));
        } else if (dto.getTargetLevelId() != null && levelMap != null) {
            node.setTargetLevel(levelMap.get(dto.getTargetLevelId()));
        }
        if (dto.getNodeRole() != null) {
            try {
                node.setNodeRole(com.example.Backend.domain.NodeRole.valueOf(dto.getNodeRole()));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (dto.getX() != null) {
            node.setPosX(dto.getX());
        }
        if (dto.getY() != null) {
            node.setPosY(dto.getY());
        }
        inferNodeRole(node);
        mergeRenderStyleFromDto(node, dto);
        mergeDevicePropsFromDto(node, dto);
    }

    public void applyCreateRequest(Node node, CreateNodeRequest req) {
        node.setName(req.getName());
        node.setStationName(req.getStationName());
        node.setDeviceType(req.getDeviceType());
        node.setIpAddress(req.getIpAddress());
        node.setMacAddress(req.getMacAddress());
        node.setOperatingSystem(req.getOperatingSystem());
        node.setDepartment(req.getDepartment());
        node.setStatus(req.getStatus() != null ? req.getStatus() : "online");
        node.setDomainName(req.getDomainName());
        DeviceProps props = safeDeviceProps(node);
        props.setAddressingType(req.getAddressingType());
        props.setSubnetMask(req.getSubnetMask());
        props.setGateway(req.getGateway());
        props.setDnsServers(req.getDnsServers());
        props.setDomainGroup(req.getDomainGroup());
        props.setRouterAdminUsername(req.getRouterAdminUsername());
        props.setRouterAdminPassword(encryptionService.encrypt(req.getRouterAdminPassword()));
        props.setRouterAdminUrl(req.getRouterAdminUrl());
        props.setServerDomainName(req.getServerDomainName());
        props.setServerDns(req.getServerDns());
        props.setServerDhcp(req.getServerDhcp());
        props.setServerConnectedStations(req.getServerConnectedStations());
        props.setServerRemoteEndpoint(req.getServerRemoteEndpoint());
        props.setWorkstationRole(req.getWorkstationRole());
        props.setWorkstationDomain(req.getWorkstationDomain());
        props.setWorkstationLastActivity(req.getWorkstationLastActivity());
        props.setWorkstationRemoteEndpoint(req.getWorkstationRemoteEndpoint());
        props.setSwitchPortCount(req.getSwitchPortCount());
        props.setSwitchVlanConfig(req.getSwitchVlanConfig());
        props.setSwitchManagementIp(req.getSwitchManagementIp());
        node.setDeviceProps(props);
        RenderStyle style = safeRenderStyle(node);
        style.setShape(req.getShape() != null ? req.getShape() : "circle");
        style.setColor(req.getColor() != null ? req.getColor() : "#4f46e5");
        style.setSize(NumberCoercion.toInt(req.getSize(), 16));
        style.setDraggable(true);
        node.setRenderStyle(style);
    }

    public void applyUpdateRequest(Node node, UpdateNodeRequest req) {
        if (req.getName() != null) node.setName(req.getName());
        if (req.getStationName() != null) node.setStationName(req.getStationName());
        if (req.getDeviceType() != null) node.setDeviceType(req.getDeviceType());
        if (req.getIpAddress() != null) node.setIpAddress(req.getIpAddress());
        if (req.getMacAddress() != null) node.setMacAddress(req.getMacAddress());
        if (req.getOperatingSystem() != null) node.setOperatingSystem(req.getOperatingSystem());
        if (req.getDepartment() != null) node.setDepartment(req.getDepartment());
        if (req.getStatus() != null) node.setStatus(req.getStatus());
        if (req.getDomainName() != null) node.setDomainName(req.getDomainName());
        if (req.getCpuLoad() != null) node.setCpuLoad(req.getCpuLoad());
        if (req.getMemoryLoad() != null) node.setMemoryLoad(req.getMemoryLoad());
        if (req.getNetworkInKbps() != null) node.setNetworkInKbps(req.getNetworkInKbps());
        if (req.getNetworkOutKbps() != null) node.setNetworkOutKbps(req.getNetworkOutKbps());
        DeviceProps props = safeDeviceProps(node);
        if (req.getAddressingType() != null) props.setAddressingType(req.getAddressingType());
        if (req.getSubnetMask() != null) props.setSubnetMask(req.getSubnetMask());
        if (req.getGateway() != null) props.setGateway(req.getGateway());
        if (req.getDnsServers() != null) props.setDnsServers(req.getDnsServers());
        if (req.getDomainGroup() != null) props.setDomainGroup(req.getDomainGroup());
        if (req.getRouterAdminUsername() != null) props.setRouterAdminUsername(req.getRouterAdminUsername());
        if (req.getRouterAdminPassword() != null) {
            props.setRouterAdminPassword(encryptionService.encrypt(req.getRouterAdminPassword()));
        }
        if (req.getRouterAdminUrl() != null) props.setRouterAdminUrl(req.getRouterAdminUrl());
        if (req.getServerDomainName() != null) props.setServerDomainName(req.getServerDomainName());
        if (req.getServerDns() != null) props.setServerDns(req.getServerDns());
        if (req.getServerDhcp() != null) props.setServerDhcp(req.getServerDhcp());
        if (req.getServerConnectedStations() != null) props.setServerConnectedStations(req.getServerConnectedStations());
        if (req.getServerRemoteEndpoint() != null) props.setServerRemoteEndpoint(req.getServerRemoteEndpoint());
        if (req.getWorkstationRole() != null) props.setWorkstationRole(req.getWorkstationRole());
        if (req.getWorkstationDomain() != null) props.setWorkstationDomain(req.getWorkstationDomain());
        if (req.getWorkstationLastActivity() != null) props.setWorkstationLastActivity(req.getWorkstationLastActivity());
        if (req.getWorkstationRemoteEndpoint() != null) props.setWorkstationRemoteEndpoint(req.getWorkstationRemoteEndpoint());
        if (req.getSwitchPortCount() != null) props.setSwitchPortCount(req.getSwitchPortCount());
        if (req.getSwitchVlanConfig() != null) props.setSwitchVlanConfig(req.getSwitchVlanConfig());
        if (req.getSwitchManagementIp() != null) props.setSwitchManagementIp(req.getSwitchManagementIp());
        node.setDeviceProps(props);
        RenderStyle style = safeRenderStyle(node);
        if (req.getShape() != null) style.setShape(req.getShape());
        if (req.getColor() != null) style.setColor(req.getColor());
        if (req.getSize() != null) style.setSize(req.getSize());
        if (req.getIcon() != null) style.setIcon(req.getIcon());
        if (req.getHideIcon() != null) style.setHideIcon(req.getHideIcon());
        if (req.getFontFamily() != null) style.setFontFamily(req.getFontFamily());
        if (req.getFontColor() != null) style.setFontColor(req.getFontColor());
        if (req.getFontSize() != null) style.setFontSize(req.getFontSize());
        if (req.getDraggable() != null) style.setDraggable(req.getDraggable());
        node.setRenderStyle(style);
    }

    public void applyDefaultWorkstationStyle(Node node, String icon, String color) {
        RenderStyle style = safeRenderStyle(node);
        style.setIcon(icon);
        style.setShape("circle");
        style.setColor(color);
        style.setSize(20);
        style.setDraggable(true);
        node.setRenderStyle(style);
    }

    private void mergeRenderStyleFromDto(Node node, NodeDto dto) {
        RenderStyle style = safeRenderStyle(node);
        if (dto.getShape() != null) style.setShape(dto.getShape());
        if (dto.getColor() != null) style.setColor(dto.getColor());
        if (dto.getSize() != null) style.setSize(dto.getSize());
        if (dto.getIcon() != null) style.setIcon(dto.getIcon());
        if (dto.getHideIcon() != null) style.setHideIcon(dto.getHideIcon());
        if (dto.getDraggable() != null) style.setDraggable(dto.getDraggable());
        if (dto.getBorderRadius() != null) style.setBorderRadius(dto.getBorderRadius());
        if (dto.getStrokeWidth() != null) style.setStrokeWidth(dto.getStrokeWidth());
        if (dto.getStrokeColor() != null) style.setStrokeColor(dto.getStrokeColor());
        if (dto.getStrokeDasharray() != null) style.setStrokeDasharray(dto.getStrokeDasharray());
        if (dto.getLabelDirection() != null) style.setLabelDirection(dto.getLabelDirection());
        if (dto.getLabelPosition() != null) style.setLabelPosition(dto.getLabelPosition());
        if (dto.getFontFamily() != null) style.setFontFamily(dto.getFontFamily());
        if (dto.getFontColor() != null) style.setFontColor(dto.getFontColor());
        if (dto.getFontSize() != null) style.setFontSize(dto.getFontSize());
        node.setRenderStyle(style);
    }

    private void mergeDevicePropsFromDto(Node node, NodeDto dto) {
        DeviceProps props = safeDeviceProps(node);
        if (dto.getRouterAdminUsername() != null) props.setRouterAdminUsername(dto.getRouterAdminUsername());
        if (dto.getRouterAdminPassword() != null) {
            props.setRouterAdminPassword(encryptionService.encrypt(dto.getRouterAdminPassword()));
        }
        if (dto.getRouterAdminUrl() != null) props.setRouterAdminUrl(dto.getRouterAdminUrl());
        if (dto.getServerDomainName() != null) props.setServerDomainName(dto.getServerDomainName());
        if (dto.getServerDns() != null) props.setServerDns(dto.getServerDns());
        if (dto.getServerDhcp() != null) props.setServerDhcp(dto.getServerDhcp());
        if (dto.getServerConnectedStations() != null) props.setServerConnectedStations(dto.getServerConnectedStations());
        if (dto.getServerRemoteEndpoint() != null) props.setServerRemoteEndpoint(dto.getServerRemoteEndpoint());
        if (dto.getWorkstationRole() != null) props.setWorkstationRole(dto.getWorkstationRole());
        if (dto.getWorkstationDomain() != null) props.setWorkstationDomain(dto.getWorkstationDomain());
        if (dto.getWorkstationLastActivity() != null) props.setWorkstationLastActivity(dto.getWorkstationLastActivity());
        if (dto.getWorkstationRemoteEndpoint() != null) props.setWorkstationRemoteEndpoint(dto.getWorkstationRemoteEndpoint());
        if (dto.getAddressingType() != null) props.setAddressingType(dto.getAddressingType());
        if (dto.getSubnetMask() != null) props.setSubnetMask(dto.getSubnetMask());
        if (dto.getGateway() != null) props.setGateway(dto.getGateway());
        if (dto.getDnsServers() != null) props.setDnsServers(dto.getDnsServers());
        if (dto.getDomainGroup() != null) props.setDomainGroup(dto.getDomainGroup());
        if (dto.getSwitchPortCount() != null) props.setSwitchPortCount(dto.getSwitchPortCount());
        if (dto.getSwitchVlanConfig() != null) props.setSwitchVlanConfig(dto.getSwitchVlanConfig());
        if (dto.getSwitchManagementIp() != null) props.setSwitchManagementIp(dto.getSwitchManagementIp());
        node.setDeviceProps(props);
    }

    private void applyRenderStyleToDto(NodeDto dto, RenderStyle style) {
        dto.setShape(style.getShape());
        dto.setColor(style.getColor());
        dto.setSize(style.getSize());
        dto.setIcon(style.getIcon());
        dto.setHideIcon(style.getHideIcon());
        dto.setDraggable(style.getDraggable());
        dto.setBorderRadius(style.getBorderRadius());
        dto.setStrokeWidth(style.getStrokeWidth());
        dto.setStrokeColor(style.getStrokeColor());
        dto.setStrokeDasharray(style.getStrokeDasharray());
        dto.setLabelDirection(style.getLabelDirection());
        dto.setLabelPosition(style.getLabelPosition());
        dto.setFontFamily(style.getFontFamily());
        dto.setFontColor(style.getFontColor());
        dto.setFontSize(style.getFontSize());
    }

    private void applyDevicePropsToDto(NodeDto dto, DeviceProps props) {
        dto.setRouterAdminUsername(props.getRouterAdminUsername());
        dto.setRouterAdminPassword(encryptionService.decrypt(props.getRouterAdminPassword()));
        dto.setRouterAdminUrl(props.getRouterAdminUrl());
        dto.setServerDomainName(props.getServerDomainName());
        dto.setServerDns(props.getServerDns());
        dto.setServerDhcp(props.getServerDhcp());
        dto.setServerConnectedStations(props.getServerConnectedStations());
        dto.setServerRemoteEndpoint(props.getServerRemoteEndpoint());
        dto.setWorkstationRole(props.getWorkstationRole());
        dto.setWorkstationDomain(props.getWorkstationDomain());
        dto.setWorkstationLastActivity(props.getWorkstationLastActivity());
        dto.setWorkstationRemoteEndpoint(props.getWorkstationRemoteEndpoint());
        dto.setAddressingType(props.getAddressingType());
        dto.setSubnetMask(props.getSubnetMask());
        dto.setGateway(props.getGateway());
        dto.setDnsServers(props.getDnsServers());
        dto.setDomainGroup(props.getDomainGroup());
        dto.setSwitchPortCount(props.getSwitchPortCount());
        dto.setSwitchVlanConfig(props.getSwitchVlanConfig());
        dto.setSwitchManagementIp(props.getSwitchManagementIp());
    }

    private void inferNodeRole(Node node) {
        if (node.getNodeRole() != null && node.getNodeRole() != com.example.Backend.domain.NodeRole.GENERIC) {
            return;
        }
        if (node.getDeviceType() != null && !node.getDeviceType().isBlank()) {
            node.setNodeRole(com.example.Backend.domain.NodeRole.DEVICE);
        } else if (node.getTargetLevel() != null) {
            node.setNodeRole(com.example.Backend.domain.NodeRole.NAV);
        } else if (node.getFloor() != null) {
            node.setNodeRole(com.example.Backend.domain.NodeRole.ROOM);
        } else {
            node.setNodeRole(com.example.Backend.domain.NodeRole.GENERIC);
        }
    }

    private RenderStyle safeRenderStyle(Node node) {
        if (node.getRenderStyle() == null) {
            node.setRenderStyle(new RenderStyle());
        }
        return node.getRenderStyle();
    }

    private DeviceProps safeDeviceProps(Node node) {
        if (node.getDeviceProps() == null) {
            node.setDeviceProps(new DeviceProps());
        }
        return node.getDeviceProps();
    }
}
