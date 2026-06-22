package com.supermarket.erp.models;

import java.time.LocalDateTime;

public class SystemAlert {
    private int alertID;
    private String alertType;
    private String alertMessage;
    private int targetID;
    private boolean isRead;
    private LocalDateTime createdAt;

    public SystemAlert() {}

    public int getAlertID() { return alertID; }
    public void setAlertID(int alertID) { this.alertID = alertID; }

    public String getAlertType() { return alertType; }
    public void setAlertType(String alertType) { this.alertType = alertType; }

    public String getAlertMessage() { return alertMessage; }
    public void setAlertMessage(String alertMessage) { this.alertMessage = alertMessage; }

    public int getTargetID() { return targetID; }
    public void setTargetID(int targetID) { this.targetID = targetID; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
