package com.campusmind.entity;

import java.time.LocalDateTime;

public class RepairOrder {

    private Integer id;
    private Integer userId;
    private String dorm;
    private String category;
    private String autoCategory;
    private String description;
    private Integer status;
    private Integer handlerId;
    private String feedback;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getDorm() { return dorm; }
    public void setDorm(String dorm) { this.dorm = dorm; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getAutoCategory() { return autoCategory; }
    public void setAutoCategory(String autoCategory) { this.autoCategory = autoCategory; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getHandlerId() { return handlerId; }
    public void setHandlerId(Integer handlerId) { this.handlerId = handlerId; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
}
