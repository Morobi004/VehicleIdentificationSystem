package com.vis.database;

import com.vis.model.PoliceReport;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class PoliceReportDAO {

    public List<PoliceReport> findAll() throws SQLException {
        List<PoliceReport> list = new ArrayList<>();
        String sql = "SELECT pr.*, v.registration_number "
                   + "FROM police_report pr "
                   + "JOIN vehicle v ON pr.vehicle_id = v.vehicle_id "
                   + "ORDER BY pr.report_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM police_report";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public void insert(PoliceReport r) throws SQLException {
        String sql = "INSERT INTO police_report(vehicle_id, report_date, report_type, description, officer_name, status) "
                   + "VALUES(?,?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getVehicleId());
            ps.setDate(2, Date.valueOf(r.getReportDate()));
            ps.setString(3, r.getReportType());
            ps.setString(4, r.getDescription());
            ps.setString(5, r.getOfficerName());
            ps.setString(6, r.getStatus());
            ps.executeUpdate();
        }
    }

    public void update(PoliceReport r) throws SQLException {
        String sql = "UPDATE police_report SET report_type=?, description=?, officer_name=?, status=? WHERE report_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getReportType());
            ps.setString(2, r.getDescription());
            ps.setString(3, r.getOfficerName());
            ps.setString(4, r.getStatus());
            ps.setInt(5, r.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM police_report WHERE report_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private PoliceReport map(ResultSet rs) throws SQLException {
        return new PoliceReport(
                rs.getInt("report_id"),
                rs.getInt("vehicle_id"),
                rs.getString("registration_number"),
                rs.getDate("report_date").toLocalDate(),
                rs.getString("report_type"),
                rs.getString("description"),
                rs.getString("officer_name"),
                rs.getString("status")
        );
    }
}
