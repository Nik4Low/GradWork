package com.example.Backend.entities;



import com.example.Backend.domain.LevelKind;



import jakarta.persistence.Column;

import jakarta.persistence.Entity;

import jakarta.persistence.EnumType;

import jakarta.persistence.Enumerated;

import jakarta.persistence.JoinColumn;

import jakarta.persistence.ManyToOne;

import jakarta.persistence.Table;



@Entity

@Table(name = "levels")

public class Level {



    @jakarta.persistence.Id

    @Column(name = "level_id")

    private String levelId;



    @Column(name = "name")

    private String name;



    @Column(name = "background")

    private String background;



    @Enumerated(EnumType.STRING)

    @Column(name = "level_kind")

    private LevelKind levelKind = LevelKind.LAYER;



    @ManyToOne

    @JoinColumn(name = "parent_level_id", referencedColumnName = "level_id")

    private Level parent;



    public Level() {}



    public Level(String levelId, String name, String background, LevelKind levelKind) {

        this.levelId = levelId;

        this.name = name;

        this.background = background;

        this.levelKind = levelKind;

    }



    /** @deprecated use {@link #getLevelKind()} */

    @Deprecated

    public String getLevelType() {

        return levelKind != null ? levelKind.name().toLowerCase() : "layer";

    }



    /** @deprecated use {@link #setLevelKind(LevelKind)} */

    @Deprecated

    public void setLevelType(String levelType) {

        if (levelType == null) {

            this.levelKind = LevelKind.LAYER;

            return;

        }

        this.levelKind = switch (levelType.toLowerCase()) {

            case "region" -> LevelKind.REGION;

            case "district" -> LevelKind.DISTRICT;

            case "object", "settlement" -> LevelKind.SETTLEMENT;

            case "site" -> LevelKind.SITE;

            case "building" -> LevelKind.BUILDING;

            default -> LevelKind.LAYER;

        };

    }



    public String getLevelId() { return levelId; }

    public void setLevelId(String levelId) { this.levelId = levelId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getBackground() { return background; }

    public void setBackground(String background) { this.background = background; }

    public LevelKind getLevelKind() { return levelKind; }

    public void setLevelKind(LevelKind levelKind) { this.levelKind = levelKind; }

    public Level getParent() { return parent; }

    public void setParent(Level parent) { this.parent = parent; }

}

