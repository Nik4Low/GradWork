package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.entities.Floor;
import com.example.Backend.entities.FloorSlot;
import com.example.Backend.repos.FloorSlotRepo;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SvgSlotsImporterTest {

    @Mock private FloorSlotRepo floorSlotRepo;
    @InjectMocks private SvgSlotsImporter importer;

    @Test
    void importSlots_parsesCircleInSlotsGroup() throws Exception {
        Floor floor = new Floor();
        floor.setFloorId("gu_1f");

        when(floorSlotRepo.findById(any())).thenReturn(java.util.Optional.empty());

        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg">
                  <g id="slots">
                    <circle data-slot-id="1" cx="120" cy="340" r="8"/>
                    <rect data-slot-id="2" x="200" y="100" width="40" height="20"/>
                  </g>
                </svg>
                """;

        int count = importer.importSlots(floor,
                new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)), true);

        assertEquals(2, count);
        ArgumentCaptor<FloorSlot> captor = ArgumentCaptor.forClass(FloorSlot.class);
        verify(floorSlotRepo, org.mockito.Mockito.atLeast(2)).save(captor.capture());
        assertTrue(captor.getAllValues().stream()
                .anyMatch(s -> "gu_1f-slot-1".equals(s.getSlotId()) && s.getX() == 120 && s.getY() == 340));
    }
}
