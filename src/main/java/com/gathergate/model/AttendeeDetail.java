package com.gathergate.model;

import java.time.LocalDateTime;

/**
 * DTO for displaying attendee details in the organizer's event view.
 * Combines registration and user information.
 */
public class AttendeeDetail {
    private String fullName;
    private String email;
    private LocalDateTime registrationDate;
    private Registration.RegistrationStatus status;
    private boolean paid;

    public AttendeeDetail(String fullName, String email, LocalDateTime registrationDate, Registration.RegistrationStatus status, boolean paid) {
        this.fullName = fullName;
        this.email = email;
        this.registrationDate = registrationDate;
        this.status = status;
        this.paid = paid;
    }

    // Getters
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public Registration.RegistrationStatus getStatus() { return status; }
    public boolean isPaid() { return paid; }

    @Override
    public String toString() {
        return "AttendeeDetail{" +
                "fullName='" + fullName + '\'' +
                ", email='" + email + '\'' +
                ", status=" + status +
                '}';
    }
}
