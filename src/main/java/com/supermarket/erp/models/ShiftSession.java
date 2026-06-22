package com.supermarket.erp.models;

import java.time.LocalDateTime;

public class ShiftSession {
    private int shiftID;
    private int userID;
    private String terminalID;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double openingCash;
    private Double closingCash;
    private String status;

    // Helper Join values
    private String cashierName;

    public ShiftSession() {}

    public int getShiftID() { return shiftID; }
    public void setShiftID(int shiftID) { this.shiftID = shiftID; }

    public int getUserID() { return userID; }
    public void setUserID(int userID) { this.userID = userID; }

    public String getTerminalID() { return terminalID; }
    public void setTerminalID(String terminalID) { this.terminalID = terminalID; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public double getOpeningCash() { return openingCash; }
    public void setOpeningCash(double openingCash) { this.openingCash = openingCash; }

    public Double getClosingCash() { return closingCash; }
    public void setClosingCash(Double closingCash) { this.closingCash = closingCash; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCashierName() { return cashierName; }
    public void setCashierName(String cashierName) { this.cashierName = cashierName; }
}
