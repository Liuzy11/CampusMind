package com.campusmind.entity;

import java.time.LocalDate;

public class Crowding {

    private Integer id;
    private Integer canteenId;
    private LocalDate bizDate;
    private String timeSlot;
    private Integer level;
    private Integer people;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getCanteenId() { return canteenId; }
    public void setCanteenId(Integer canteenId) { this.canteenId = canteenId; }
    public LocalDate getBizDate() { return bizDate; }
    public void setBizDate(LocalDate bizDate) { this.bizDate = bizDate; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }
    public Integer getPeople() { return people; }
    public void setPeople(Integer people) { this.people = people; }
}
