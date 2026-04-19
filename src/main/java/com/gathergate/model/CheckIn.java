package com.gathergate.model;

import java.time.LocalDateTime;

/**
 * CheckIn entity for attendance tracking
 */
public class CheckIn {
    private int checkInId;
    private int registrationId;
    private LocalDateTime checkInTime;
    private boolean badgeScanned;

    public CheckIn() {}

    public CheckIn(int registrationId, LocalDateTime checkInTime) {
        this.registrationId = registrationId;
        this.checkInTime = checkInTime;
        this.badgeScanned = true;
    }

    // Getters and Setters
    public int getCheckInId() { return checkInId; }
    public void setCheckInId(int checkInId) { this.checkInId = checkInId; }

    public int getRegistrationId() { return registrationId; }
    public void setRegistrationId(int registrationId) { this.registrationId = registrationId; }

    public LocalDateTime getCheckInTime() { return checkInTime; }
    public void setCheckInTime(LocalDateTime checkInTime) { this.checkInTime = checkInTime; }

    public boolean isBadgeScanned() { return badgeScanned; }
    public void setBadgeScanned(boolean badgeScanned) { this.badgeScanned = badgeScanned; }

    @Override
    public String toString() {
        return "CheckIn at " + checkInTime;
    }
}
