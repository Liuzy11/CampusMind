package com.campusmind.entity;

public class Classroom {

    private Integer id;
    private Integer buildingId;
    private String name;
    private Integer capacity;
    private Integer hasAc;
    private Integer status;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getBuildingId() { return buildingId; }
    public void setBuildingId(Integer buildingId) { this.buildingId = buildingId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public Integer getHasAc() { return hasAc; }
    public void setHasAc(Integer hasAc) { this.hasAc = hasAc; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
