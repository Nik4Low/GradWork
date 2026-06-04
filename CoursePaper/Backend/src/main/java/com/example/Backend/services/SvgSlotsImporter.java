package com.example.Backend.services;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.entities.Floor;
import com.example.Backend.entities.FloorSlot;
import com.example.Backend.repos.FloorSlotRepo;

@Service
public class SvgSlotsImporter {

    private static final Pattern TRANSFORM_TRANSLATE = Pattern.compile("translate\\(([-\\d.]+)[,\\s]+([-\\d.]+)\\)");

    private final FloorSlotRepo floorSlotRepo;

    public SvgSlotsImporter(FloorSlotRepo floorSlotRepo) {
        this.floorSlotRepo = floorSlotRepo;
    }

    @Transactional
    public int importSlots(Floor floor, InputStream svgStream, boolean replaceExisting) throws Exception {
        if (replaceExisting) {
            for (FloorSlot existing : floorSlotRepo.findByFloor_FloorIdOrderBySlotNumberAsc(floor.getFloorId())) {
                floorSlotRepo.delete(existing);
            }
        }

        Document doc = Jsoup.parse(new String(svgStream.readAllBytes(), StandardCharsets.UTF_8), "", Parser.xmlParser());
        Element slotsRoot = doc.selectFirst("g#slots, [id=slots]");
        if (slotsRoot == null) {
            return 0;
        }

        int imported = 0;
        for (Element el : slotsRoot.select("[data-slot-id]")) {
            String slotKey = el.attr("data-slot-id").trim();
            if (slotKey.isEmpty()) {
                continue;
            }
            double[] center = centerOf(el);
            if (center == null) {
                continue;
            }

            Integer slotNumber = parseInt(slotKey);
            String slotId = floor.getFloorId() + "-slot-" + slotKey;

            FloorSlot slot = floorSlotRepo.findById(slotId).orElse(new FloorSlot());
            slot.setSlotId(slotId);
            slot.setFloor(floor);
            slot.setSlotNumber(slotNumber);
            slot.setX(center[0]);
            slot.setY(center[1]);
            slot.setLabel(el.attr("data-label"));
            if (slot.getLabel() == null || slot.getLabel().isBlank()) {
                slot.setLabel("Slot " + slotKey);
            }
            slot.setRoomLabel(el.attr("data-room"));
            floorSlotRepo.save(slot);
            imported++;
        }
        return imported;
    }

    private static double[] centerOf(Element el) {
        String tag = el.tagName().toLowerCase(Locale.ROOT);
        if ("circle".equals(tag)) {
            return new double[] { parseDouble(el.attr("cx"), 0), parseDouble(el.attr("cy"), 0) };
        }
        if ("rect".equals(tag)) {
            double x = parseDouble(el.attr("x"), 0);
            double y = parseDouble(el.attr("y"), 0);
            double w = parseDouble(el.attr("width"), 0);
            double h = parseDouble(el.attr("height"), 0);
            return new double[] { x + w / 2.0, y + h / 2.0 };
        }
        if ("ellipse".equals(tag)) {
            return new double[] { parseDouble(el.attr("cx"), 0), parseDouble(el.attr("cy"), 0) };
        }
        if ("g".equals(tag)) {
            Element child = el.selectFirst("circle, rect, ellipse");
            if (child != null) {
                double[] c = centerOf(child);
                if (c != null) {
                    return applyTransform(c[0], c[1], el.attr("transform"));
                }
            }
        }
        return null;
    }

    private static double[] applyTransform(double x, double y, String transform) {
        if (transform == null || transform.isBlank()) {
            return new double[] { x, y };
        }
        Matcher m = TRANSFORM_TRANSLATE.matcher(transform);
        if (m.find()) {
            return new double[] { x + parseDouble(m.group(1), 0), y + parseDouble(m.group(2), 0) };
        }
        return new double[] { x, y };
    }

    private static double parseDouble(String value, double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.valueOf(value.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
