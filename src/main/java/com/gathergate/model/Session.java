package com.gathergate.model;

/**
 * Session entity for event agenda items
 */
public class Session {
    private int sessionId;
    private int eventId;
    private String title;
    private String description;
    private String speakerName;
    private String speakerEmail;
    private String track;
    private String roomLocation;
    private String startTime;
    private String endTime;
    private int durationMinutes;
    private SessionStatus status;

    public enum SessionStatus {
        SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
    }

    public Session() {}

    public Session(String title, int eventId) {
        this.title = title;
        this.eventId = eventId;
        this.status = SessionStatus.SCHEDULED;
    }

    // Getters and Setters
    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSpeakerName() { return speakerName; }
    public void setSpeakerName(String speakerName) { this.speakerName = speakerName; }

    public String getSpeakerEmail() { return speakerEmail; }
    public void setSpeakerEmail(String speakerEmail) { this.speakerEmail = speakerEmail; }

    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }

    public String getRoomLocation() { return roomLocation; }
    public void setRoomLocation(String roomLocation) { this.roomLocation = roomLocation; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    @Override
    public String toString() {
        return title;
    }
}
