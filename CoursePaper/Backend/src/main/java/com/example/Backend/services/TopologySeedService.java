package com.example.Backend.services;



import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import com.example.Backend.domain.DeviceProps;

import com.example.Backend.domain.NodeRole;

import com.example.Backend.domain.RenderStyle;

import com.example.Backend.entities.Floor;

import com.example.Backend.entities.Node;

import com.example.Backend.entities.StationTarget;

import com.example.Backend.repos.FloorRepo;

import com.example.Backend.repos.NodeRepo;

import com.example.Backend.repos.StationTargetRepo;



@Service

public class TopologySeedService {



    private static final Logger log = LoggerFactory.getLogger(TopologySeedService.class);



    static final String REGION_ID = DataJsonTopologySeedService.REGION_ID;

    static final String BUILDING_ID = DataJsonTopologySeedService.BUILDING_GLAV_ID;

    static final String FLOOR2_ID = DataJsonTopologySeedService.FLOOR2_GLAV_ID;



    private final DataJsonTopologySeedService dataJsonSeedService;

    private final FloorRepo floorRepo;

    private final NodeRepo nodeRepo;

    private final StationTargetRepo stationTargetRepo;



    public TopologySeedService(DataJsonTopologySeedService dataJsonSeedService,

                               FloorRepo floorRepo,

                               NodeRepo nodeRepo,

                               StationTargetRepo stationTargetRepo) {

        this.dataJsonSeedService = dataJsonSeedService;

        this.floorRepo = floorRepo;

        this.nodeRepo = nodeRepo;

        this.stationTargetRepo = stationTargetRepo;

    }



    @Transactional

    public void seedIfEmpty() {

        dataJsonSeedService.importAll();

        int relinked = dataJsonSeedService.relinkNavTargetsFromDataJson();

        if (relinked > 0) {

            log.info("Repaired {} NAV navigation links", relinked);

        }

        ensureLabDevices();

        log.info("Topology seed complete: {} with lab devices on {}", REGION_ID, FLOOR2_ID);

    }



    @Transactional
    public void ensureLabDevices() {

        Floor floor2 = floorRepo.findById(FLOOR2_ID).orElse(null);

        if (floor2 == null) {

            log.warn("Lab floor {} not found — skip lab device seed", FLOOR2_ID);

            return;

        }



        saveDevice(floor2, "lab-dc", "LAB-DC", "server", "192.168.10.1",

                "Windows Server 2019", "Infrastructure", "rect", "#ef5350", 10, -120, -40);

        saveDevice(floor2, "ws01", "WS01", "workstation", "192.168.10.10",

                "Windows 11", "Users", "circle", "#42a5f5", 10, 0, 80);

        saveDevice(floor2, "lab-dev", "LAB-DEV", "workstation", "192.168.10.20",

                "Windows 11", "Development", "circle", "#66bb6a", 10, 120, -40);



        upsertStationTarget("lab-dc", "lab-dc.lab.local", "192.168.10.1", true);

        upsertStationTarget("ws01", "ws01.lab.local", "192.168.10.10", true);

        upsertStationTarget("lab-dev", "lab-dev.lab.local", "192.168.10.20", true);

    }



    private void saveDevice(Floor floor, String id, String name, String deviceType, String ip,

                            String os, String department, String shape, String color, int size,

                            double x, double y) {

        boolean isNew = !nodeRepo.existsById(id);
        Node node = nodeRepo.findById(id).orElseGet(Node::new);

        node.setNodeId(id);

        node.setFloor(floor);

        node.setLevel(null);

        node.setName(name);

        node.setStationName(name);

        node.setNodeRole(NodeRole.DEVICE);

        node.setDeviceType(deviceType);

        node.setIpAddress(ip);

        node.setOperatingSystem(os);

        node.setDepartment(department);

        if (isNew || node.getStatus() == null || node.getStatus().isBlank()) {
            node.setStatus("offline");
        }

        node.setDomainName("lab.local");

        if (isNew || node.getPosX() == null || node.getPosY() == null) {
            node.setPosX(x);
            node.setPosY(y);
        }

        node.setCpuLoad(0.0);

        node.setMemoryLoad(0.0);

        node.setNetworkInKbps(0.0);

        node.setNetworkOutKbps(0.0);



        RenderStyle style = node.getRenderStyle() != null ? node.getRenderStyle() : new RenderStyle();

        if (isNew) {
            style.setShape(shape);
            style.setColor(color);
            style.setSize(size);
            style.setIcon(defaultDeviceIcon(deviceType));
            style.setFontFamily("Font Awesome 6 Free");
            style.setFontColor("#1B263B");
            style.setFontSize(size);
            style.setHideIcon(false);
            style.setDraggable(true);
        }

        node.setRenderStyle(style);



        DeviceProps props = node.getDeviceProps() != null ? node.getDeviceProps() : new DeviceProps();

        props.setAddressingType("static");

        props.setSubnetMask("255.255.255.0");

        props.setGateway("192.168.10.1");

        props.setDnsServers("192.168.10.1");

        if ("server".equals(deviceType)) {

            props.setServerDomainName("lab.local");

            props.setServerDns("127.0.0.1");

        } else {

            props.setWorkstationDomain("lab.local");

        }

        node.setDeviceProps(props);



        nodeRepo.save(node);

    }



    private static String defaultDeviceIcon(String deviceType) {
        if (deviceType == null) {
            return "\uf390";
        }
        return switch (deviceType.toLowerCase()) {
            case "server" -> "\uf233";
            case "router" -> "\uf6ff";
            case "switch" -> "\uf6ff";
            case "printer" -> "\uf02f";
            default -> "\uf390";
        };
    }

    private void upsertStationTarget(String id, String hostname, String ipOverride, boolean enabled) {

        StationTarget target = stationTargetRepo.findById(id).orElseGet(StationTarget::new);

        target.setId(id);

        target.setHostname(hostname);

        target.setIpOverride(ipOverride);

        target.setEnabled(enabled);
        target.setDiscoverySource("manual");

        stationTargetRepo.save(target);

    }

}

