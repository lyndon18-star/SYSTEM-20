package com.gathergate.model;

import java.time.LocalDateTime;

/**
 * Vendor entity for vendor management
 */
public class Vendor {
    private int vendorId;
    private int organizerId;
    private String vendorName;
    private String vendorCategory;
    private String contactPerson;
    private String email;
    private String phone;
    private double budgetAllocation;
    private ContractStatus contractStatus;
    private String contractStartDate;
    private String contractEndDate;
    private String notes;
    private LocalDateTime createdAt;

    public enum ContractStatus {
        ACTIVE, PENDING, CANCELLED, COMPLETED
    }

    public Vendor() {}

    public Vendor(String vendorName, int organizerId) {
        this.vendorName = vendorName;
        this.organizerId = organizerId;
        this.contractStatus = ContractStatus.PENDING;
    }

    // Getters and Setters
    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }

    public int getOrganizerId() { return organizerId; }
    public void setOrganizerId(int organizerId) { this.organizerId = organizerId; }

    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public String getVendorCategory() { return vendorCategory; }
    public void setVendorCategory(String vendorCategory) { this.vendorCategory = vendorCategory; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public double getBudgetAllocation() { return budgetAllocation; }
    public void setBudgetAllocation(double budgetAllocation) { this.budgetAllocation = budgetAllocation; }

    public ContractStatus getContractStatus() { return contractStatus; }
    public void setContractStatus(ContractStatus contractStatus) { this.contractStatus = contractStatus; }

    public String getContractStartDate() { return contractStartDate; }
    public void setContractStartDate(String contractStartDate) { this.contractStartDate = contractStartDate; }

    public String getContractEndDate() { return contractEndDate; }
    public void setContractEndDate(String contractEndDate) { this.contractEndDate = contractEndDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return vendorName;
    }
}
