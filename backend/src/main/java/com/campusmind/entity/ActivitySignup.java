package com.campusmind.entity;

import java.time.LocalDateTime;

public class ActivitySignup {

    private Integer id;
    private Integer activityId;
    private Integer userId;
    private LocalDateTime signedAt;
    private Integer checkedIn;
    private LocalDateTime checkedInAt;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getActivityId() { return activityId; }
    public void setActivityId(Integer activityId) { this.activityId = activityId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public LocalDateTime getSignedAt() { return signedAt; }
    public void setSignedAt(LocalDateTime signedAt) { this.signedAt = signedAt; }
    public Integer getCheckedIn() { return checkedIn; }
    public void setCheckedIn(Integer checkedIn) { this.checkedIn = checkedIn; }
    public LocalDateTime getCheckedInAt() { return checkedInAt; }
    public void setCheckedInAt(LocalDateTime checkedInAt) { this.checkedInAt = checkedInAt; }
}
