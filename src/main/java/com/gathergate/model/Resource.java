package com.gathergate.model;

/**
 * Resource entity for resource management
 */
public class Resource {
    private int resourceId;
    private int organizerId;
    private String resourceName;
    private String resourceType;
    private int quantityAvailable;
    private int quantityInUse;
    private String condition;
    private String lastMaintenance;
    private String location;
    private String notes;

    public Resource() {}

    public Resource(String resourceName, int organizerId, String resourceType) {
        this.resourceName = resourceName;
        this.organizerId = organizerId;
        this.resourceType = resourceType;
        this.quantityInUse = 0;
    }

    // Getters and Setters
    public int getResourceId() { return resourceId; }
    public void setResourceId(int resourceId) { this.resourceId = resourceId; }

    public int getOrganizerId() { return organizerId; }
    public void setOrganizerId(int organizerId) { this.organizerId = organizerId; }

    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }

    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }

    public int getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(int quantityAvailable) { this.quantityAvailable = quantityAvailable; }

    public int getQuantityInUse() { return quantityInUse; }
    public void setQuantityInUse(int quantityInUse) { this.quantityInUse = quantityInUse; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }

    public String getLastMaintenance() { return lastMaintenance; }
    public void setLastMaintenance(String lastMaintenance) { this.lastMaintenance = lastMaintenance; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getAvailableQuantity() {
        return quantityAvailable - quantityInUse;
    }

    @Override
    public String toString() {
        return resourceName + " (" + getAvailableQuantity() + "/" + quantityAvailable + ")";
    }
}
