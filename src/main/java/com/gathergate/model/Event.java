package com.gathergate.model;

import java.time.LocalDateTime;

/**
 * Event entity representing an event
 */
public class Event {
    private int eventId;
    private int organizerId;
    private String title;
    private String description;
    private String location;
    private boolean isVirtual;
    private String virtualLink;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String eventCoverUrl;
    private int maxCapacity;
    private int currentRegistrations;
    private EventStatus status;
    private boolean isPrivate;
    private String joinCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum EventStatus {
        DRAFT, PUBLISHED, ONGOING, COMPLETED, CANCELLED
    }

    public Event() {}

    public Event(String title, int organizerId, LocalDateTime startDate, LocalDateTime endDate) {
        this.title = title;
        this.organizerId = organizerId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = EventStatus.DRAFT;
        this.currentRegistrations = 0;
    }

    // Getters and Setters
    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public int getOrganizerId() { return organizerId; }
    public void setOrganizerId(int organizerId) { this.organizerId = organizerId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public boolean isVirtual() { return isVirtual; }
    public void setVirtual(boolean virtual) { isVirtual = virtual; }

    public String getVirtualLink() { return virtualLink; }
    public void setVirtualLink(String virtualLink) { this.virtualLink = virtualLink; }

    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }

    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }

    public String getEventCoverUrl() { return eventCoverUrl; }
    public void setEventCoverUrl(String eventCoverUrl) { this.eventCoverUrl = eventCoverUrl; }

    public int getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }

    public int getCurrentRegistrations() { return currentRegistrations; }
    public void setCurrentRegistrations(int currentRegistrations) { this.currentRegistrations = currentRegistrations; }

    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean aPrivate) { isPrivate = aPrivate; }

    public String getJoinCode() { return joinCode; }
    public void setJoinCode(String joinCode) { this.joinCode = joinCode; }

    public int getAvailableSpots() {
        if (maxCapacity == 0) return Integer.MAX_VALUE;
        return maxCapacity - currentRegistrations;
    }

    public double getCapacityPercentage() {
        if (maxCapacity == 0) return 0;
        return (currentRegistrations * 100.0) / maxCapacity;
    }

    @Override
    public String toString() {
        return "Event{" +
                "eventId=" + eventId +
                ", title='" + title + '\'' +
                ", status=" + status +
                '}';
    }
}
