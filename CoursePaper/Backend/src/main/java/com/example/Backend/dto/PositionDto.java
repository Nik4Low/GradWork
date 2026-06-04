package com.example.Backend.dto;

public class PositionDto {
    private Double x;
    private Double y;

    public PositionDto() {
    }

    public PositionDto(Double x, Double y) {
        this.x = x;
        this.y = y;
    }

    public Double getX() {
        return x;
    }

    public void setX(Double x) {
        this.x = x;
    }

    public Double getY() {
        return y;
    }

    public void setY(Double y) {
        this.y = y;
    }
}

