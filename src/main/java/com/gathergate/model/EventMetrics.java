package com.gathergate.model;

import java.time.LocalDateTime;

/**
 * EventMetrics entity for tracking event performance
 */
public class EventMetrics {
    private int metricId;
    private int eventId;
    private int totalRegistrations;
    private int checkedInCount;
    private double revenue;
    private double conversionRate;
    private double attendanceRate;
    private double netPromoterScore;
    private LocalDateTime recordedDate;

    public EventMetrics() {}

    public EventMetrics(int eventId) {
        this.eventId = eventId;
        this.totalRegistrations = 0;
        this.checkedInCount = 0;
        this.revenue = 0;
    }

    // Getters and Setters
    public int getMetricId() { return metricId; }
    public void setMetricId(int metricId) { this.metricId = metricId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public int getTotalRegistrations() { return totalRegistrations; }
    public void setTotalRegistrations(int totalRegistrations) { this.totalRegistrations = totalRegistrations; }

    public int getCheckedInCount() { return checkedInCount; }
    public void setCheckedInCount(int checkedInCount) { this.checkedInCount = checkedInCount; }

    public double getRevenue() { return revenue; }
    public void setRevenue(double revenue) { this.revenue = revenue; }

    public double getConversionRate() { return conversionRate; }
    public void setConversionRate(double conversionRate) { this.conversionRate = conversionRate; }

    public double getAttendanceRate() { return attendanceRate; }
    public void setAttendanceRate(double attendanceRate) { this.attendanceRate = attendanceRate; }

    public double getNetPromoterScore() { return netPromoterScore; }
    public void setNetPromoterScore(double netPromoterScore) { this.netPromoterScore = netPromoterScore; }

    public LocalDateTime getRecordedDate() { return recordedDate; }
    public void setRecordedDate(LocalDateTime recordedDate) { this.recordedDate = recordedDate; }

    @Override
    public String toString() {
        return "EventMetrics{" +
                "eventId=" + eventId +
                ", totalRegistrations=" + totalRegistrations +
                ", checkedInCount=" + checkedInCount +
                ", revenue=" + revenue +
                '}';
    }
}
