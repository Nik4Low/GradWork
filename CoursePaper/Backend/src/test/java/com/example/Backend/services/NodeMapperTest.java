package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.Backend.domain.DeviceProps;
import com.example.Backend.dto.NodeDto;
import com.example.Backend.entities.Node;

class NodeMapperTest {

    private final NodeMapper mapper = new NodeMapper(
            new FieldEncryptionService("test-encryption-key-32-chars-min!!"));

    @Test
    void roundTripsRouterPasswordThroughEncryption() {
        Node node = new Node();
        node.setNodeId("r1");
        node.setName("Router-1");
        node.setDeviceType("router");

        NodeDto dto = new NodeDto();
        dto.setRouterAdminPassword("super-secret");
        mapper.applyNodeDto(node, dto, null);

        NodeDto out = mapper.toNodeDto(node);
        assertEquals("super-secret", out.getRouterAdminPassword());
        assertTrue(node.getDeviceProps().getRouterAdminPassword().startsWith("ENC("));
    }

    @Test
    void mapsRenderStyleFields() {
        Node node = new Node();
        NodeDto dto = new NodeDto();
        dto.setShape("square");
        dto.setColor("#ff0000");
        dto.setSize(24);
        mapper.applyNodeDto(node, dto, null);

        NodeDto out = mapper.toNodeDto(node);
        assertEquals("square", out.getShape());
        assertEquals("#ff0000", out.getColor());
        assertEquals(24, out.getSize());
    }

    @Test
    void mapsDevicePropsFields() {
        Node node = new Node();
        NodeDto dto = new NodeDto();
        dto.setSwitchPortCount(48);
        dto.setSwitchManagementIp("10.0.0.1");
        mapper.applyNodeDto(node, dto, null);

        DeviceProps props = node.getDeviceProps();
        assertEquals(48, props.getSwitchPortCount());
        assertEquals("10.0.0.1", props.getSwitchManagementIp());
    }
}
