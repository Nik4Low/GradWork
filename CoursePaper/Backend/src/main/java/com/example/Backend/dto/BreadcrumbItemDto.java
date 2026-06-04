package com.example.Backend.dto;

public class BreadcrumbItemDto {

    private String id;
    private String name;
    private String levelType;

    public BreadcrumbItemDto() {}

    public BreadcrumbItemDto(String id, String name, String levelType) {
        this.id = id;
        this.name = name;
        this.levelType = levelType;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLevelType() { return levelType; }
    public void setLevelType(String levelType) { this.levelType = levelType; }
}
