package com.gathergate.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.Vendor;

/**
 * Data Access Object for Vendor entity
 */
public class VendorDAO {
    private static final Logger logger = LoggerFactory.getLogger(VendorDAO.class);

    /**
     * Create a new vendor
     */
    public static int createVendor(Vendor vendor) {
        String sql = "INSERT INTO vendors (organizer_id, vendor_name, vendor_category, contact_person, " +
                     "email, phone, budget_allocation, contract_status, contract_start_date, contract_end_date, notes) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, vendor.getOrganizerId());
            stmt.setString(2, vendor.getVendorName());
            stmt.setString(3, vendor.getVendorCategory());
            stmt.setString(4, vendor.getContactPerson());
            stmt.setString(5, vendor.getEmail());
            stmt.setString(6, vendor.getPhone());
            stmt.setDouble(7, vendor.getBudgetAllocation());
            stmt.setString(8, vendor.getContractStatus().toString());
            stmt.setString(9, vendor.getContractStartDate());
            stmt.setString(10, vendor.getContractEndDate());
            stmt.setString(11, vendor.getNotes());
            
            int rowsInserted = stmt.executeUpdate();
            if (rowsInserted > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    int vendorId = rs.getInt(1);
                    logger.info("Vendor created: {}", vendorId);
                    return vendorId;
                }
            }
        } catch (SQLException e) {
            logger.error("Error creating vendor", e);
        }
        return -1;
    }

    /**
     * Get vendors by organizer
     */
    public static List<Vendor> getVendorsByOrganizer(int organizerId) {
        List<Vendor> vendors = new ArrayList<>();
        String sql = "SELECT * FROM vendors WHERE organizer_id = ? ORDER BY vendor_name";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, organizerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                vendors.add(mapResultSetToVendor(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting vendors by organizer", e);
        }
        return vendors;
    }

    /**
     * Get vendor by ID
     */
    public static Vendor getVendorById(int vendorId) {
        String sql = "SELECT * FROM vendors WHERE vendor_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, vendorId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToVendor(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting vendor by ID", e);
        }
        return null;
    }

    /**
     * Get total vendor spend
     */
    public static double getTotalVendorSpend(int organizerId) {
        String sql = "SELECT SUM(budget_allocation) as total FROM vendors WHERE organizer_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, organizerId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            logger.error("Error getting total vendor spend", e);
        }
        return 0;
    }

    /**
     * Update vendor
     */
    public static boolean updateVendor(Vendor vendor) {
        String sql = "UPDATE vendors SET vendor_name = ?, vendor_category = ?, contact_person = ?, " +
                     "email = ?, phone = ?, budget_allocation = ?, contract_status = ?, " +
                     "contract_start_date = ?, contract_end_date = ?, notes = ? WHERE vendor_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, vendor.getVendorName());
            stmt.setString(2, vendor.getVendorCategory());
            stmt.setString(3, vendor.getContactPerson());
            stmt.setString(4, vendor.getEmail());
            stmt.setString(5, vendor.getPhone());
            stmt.setDouble(6, vendor.getBudgetAllocation());
            stmt.setString(7, vendor.getContractStatus().toString());
            stmt.setString(8, vendor.getContractStartDate());
            stmt.setString(9, vendor.getContractEndDate());
            stmt.setString(10, vendor.getNotes());
            stmt.setInt(11, vendor.getVendorId());
            
            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            logger.error("Error updating vendor", e);
        }
        return false;
    }

    /**
     * Delete vendor
     */
    public static boolean deleteVendor(int vendorId) {
        String sql = "DELETE FROM vendors WHERE vendor_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, vendorId);
            int rowsDeleted = stmt.executeUpdate();
            return rowsDeleted > 0;
        } catch (SQLException e) {
            logger.error("Error deleting vendor", e);
        }
        return false;
    }

    /**
     * Map ResultSet to Vendor object
     */
    private static Vendor mapResultSetToVendor(ResultSet rs) throws SQLException {
        Vendor vendor = new Vendor();
        vendor.setVendorId(rs.getInt("vendor_id"));
        vendor.setOrganizerId(rs.getInt("organizer_id"));
        vendor.setVendorName(rs.getString("vendor_name"));
        vendor.setVendorCategory(rs.getString("vendor_category"));
        vendor.setContactPerson(rs.getString("contact_person"));
        vendor.setEmail(rs.getString("email"));
        vendor.setPhone(rs.getString("phone"));
        vendor.setBudgetAllocation(rs.getDouble("budget_allocation"));
        vendor.setContractStatus(Vendor.ContractStatus.valueOf(rs.getString("contract_status")));
        vendor.setContractStartDate(rs.getString("contract_start_date"));
        vendor.setContractEndDate(rs.getString("contract_end_date"));
        vendor.setNotes(rs.getString("notes"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            vendor.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        return vendor;
    }
}
