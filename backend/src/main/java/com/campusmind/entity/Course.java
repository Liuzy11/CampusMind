package com.campusmind.entity;

public class Course {

    private Integer id;
    private String name;
    private Integer teacherId;
    private Integer dayOfWeek;
    private Integer startSection;
    private Integer endSection;
    private String weeks;
    private Integer classroomId;
    private String className;
    private String color;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getTeacherId() { return teacherId; }
    public void setTeacherId(Integer teacherId) { this.teacherId = teacherId; }
    public Integer getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(Integer dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public Integer getStartSection() { return startSection; }
    public void setStartSection(Integer startSection) { this.startSection = startSection; }
    public Integer getEndSection() { return endSection; }
    public void setEndSection(Integer endSection) { this.endSection = endSection; }
    public String getWeeks() { return weeks; }
    public void setWeeks(String weeks) { this.weeks = weeks; }
    public Integer getClassroomId() { return classroomId; }
    public void setClassroomId(Integer classroomId) { this.classroomId = classroomId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
