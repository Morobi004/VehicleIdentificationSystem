package com.vis.database;

import com.vis.model.ServiceRecord;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class ServiceRecordDAO {

    public List<ServiceRecord> findAll() throws SQLException {
        List<ServiceRecord> list = new ArrayList<>();
        String sql = "SELECT sr.*, v.registration_number "
                   + "FROM service_record sr "
                   + "JOIN vehicle v ON sr.vehicle_id = v.vehicle_id "
                   + "ORDER BY sr.service_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM service_record";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public void insert(ServiceRecord sr) throws SQLException {
        String sql = "INSERT INTO service_record(vehicle_id, service_date, service_type, description, cost) "
                   + "VALUES(?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sr.getVehicleId());
            ps.setDate(2, Date.valueOf(sr.getServiceDate()));
            ps.setString(3, sr.getServiceType());
            ps.setString(4, sr.getDescription());
            ps.setDouble(5, sr.getCost());
            ps.executeUpdate();
        }
    }

    public void update(ServiceRecord sr) throws SQLException {
        String sql = "UPDATE service_record SET service_type=?, description=?, cost=? WHERE service_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sr.getServiceType());
            ps.setString(2, sr.getDescription());
            ps.setDouble(3, sr.getCost());
            ps.setInt(4, sr.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM service_record WHERE service_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private ServiceRecord map(ResultSet rs) throws SQLException {
        return new ServiceRecord(
                rs.getInt("service_id"),
                rs.getInt("vehicle_id"),
                rs.getString("registration_number"),
                rs.getDate("service_date").toLocalDate(),
                rs.getString("service_type"),
                rs.getString("description"),
                rs.getDouble("cost")
        );
    }
}
