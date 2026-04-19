package com.gathergate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registration entity for event registrations
 */
public class Registration {
    private int registrationId;
    private int eventId;
    private int userId;
    private String ticketType;
    private BigDecimal ticketPrice;
    private LocalDateTime registrationDate;
    private RegistrationStatus status;
    private boolean paid;
    private LocalDateTime paymentDate;

    public enum RegistrationStatus {
        CONFIRMED, PENDING, CANCELLED
    }

    public Registration() {}

    public Registration(int eventId, int userId, String ticketType) {
        this.eventId = eventId;
        this.userId = userId;
        this.ticketType = ticketType;
        this.status = RegistrationStatus.CONFIRMED;
        this.paid = false;
    }

    // Getters and Setters
    public int getRegistrationId() { return registrationId; }
    public void setRegistrationId(int registrationId) { this.registrationId = registrationId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getTicketType() { return ticketType; }
    public void setTicketType(String ticketType) { this.ticketType = ticketType; }

    public BigDecimal getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(BigDecimal ticketPrice) { this.ticketPrice = ticketPrice; }

    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }

    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }

    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }

    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }

    @Override
    public String toString() {
        return "Registration{" +
                "registrationId=" + registrationId +
                ", eventId=" + eventId +
                ", userId=" + userId +
                ", status=" + status +
                '}';
    }
}
