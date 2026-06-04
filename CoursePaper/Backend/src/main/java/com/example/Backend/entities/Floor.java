package com.example.Backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "floors")
public class Floor {

    @Id
    @Column(name = "floor_id")
    private String floorId;

    @ManyToOne
    @JoinColumn(name = "level_id", referencedColumnName = "level_id")
    private Level level;

    @Column(name = "name")
    private String name;

    @Column(name = "floor_number")
    private Integer floorNumber;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "background")
    private String background;

    public Floor() {}

    public Floor(String floorId, String name, Integer floorNumber) {
        this.floorId = floorId;
        this.name = name;
        this.floorNumber = floorNumber;
        this.sortOrder = floorNumber;
    }

    public String getFloorId() { return floorId; }
    public void setFloorId(String floorId) { this.floorId = floorId; }
    public Level getLevel() { return level; }
    public void setLevel(Level level) { this.level = level; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getFloorNumber() { return floorNumber; }
    public void setFloorNumber(Integer floorNumber) { this.floorNumber = floorNumber; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }

    /** @deprecated edges stored in edges table */
    @Deprecated
    public String getEdges() { return "{}"; }

    /** @deprecated edges stored in edges table */
    @Deprecated
    public void setEdges(String edges) {
        // no-op
    }
}
