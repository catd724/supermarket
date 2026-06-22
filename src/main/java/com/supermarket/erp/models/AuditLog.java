package com.supermarket.erp.models;

import java.time.LocalDateTime;

public class AuditLog {
    private int logID;
    private String actionType;
    private String targetTable;
    private int recordID;
    private String executedBy;
    private String oldValue;
    private String newValue;
    private LocalDateTime timestamp;

    public AuditLog() {}

    public int getLogID() { return logID; }
    public void setLogID(int logID) { this.logID = logID; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public int getRecordID() { return recordID; }
    public void setRecordID(int recordID) { this.recordID = recordID; }

    public String getExecutedBy() { return executedBy; }
    public void setExecutedBy(String executedBy) { this.executedBy = executedBy; }

    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }

    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
