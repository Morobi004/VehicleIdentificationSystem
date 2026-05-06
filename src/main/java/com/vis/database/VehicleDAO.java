package com.vis.database;

import com.vis.model.Vehicle;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class VehicleDAO {




    public List<Vehicle> findAll() throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM v_vehicle_detail ORDER BY registration_number";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }


    public List<Vehicle> search(String query) throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM v_vehicle_detail "
                   + "WHERE LOWER(registration_number) LIKE LOWER(?) "
                   + "   OR LOWER(make)  LIKE LOWER(?) "
                   + "   OR LOWER(model) LIKE LOWER(?) "
                   + "ORDER BY registration_number";
        String p = "%" + query + "%";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p); ps.setString(2, p); ps.setString(3, p);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }


    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM vehicle";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }


    public void insert(Vehicle v) throws SQLException {
        String sql = "CALL sp_insert_vehicle(?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             CallableStatement cs = conn.prepareCall(sql)) {
            cs.setString(1, v.getRegistrationNumber());
            cs.setString(2, v.getMake());
            cs.setString(3, v.getModel());
            cs.setInt(4, v.getYear());
            cs.setInt(5, v.getOwnerId());
            cs.setString(6, v.getStatus());
            cs.execute();
        }
    }


    public void update(Vehicle v) throws SQLException {
        String sql = "UPDATE vehicle SET make=?, model=?, year=?, status=? WHERE vehicle_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getMake());
            ps.setString(2, v.getModel());
            ps.setInt(3, v.getYear());
            ps.setString(4, v.getStatus());
            ps.setInt(5, v.getId());
            ps.executeUpdate();
        }
    }


    public void delete(int vehicleId) throws SQLException {
        String sql = "DELETE FROM vehicle WHERE vehicle_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vehicleId);
            ps.executeUpdate();
        }
    }


    private Vehicle map(ResultSet rs) throws SQLException {
        return new Vehicle(
                rs.getInt("vehicle_id"),
                rs.getString("registration_number"),
                rs.getString("make"),
                rs.getString("model"),
                rs.getInt("year"),
                rs.getInt("owner_id"),
                rs.getString("owner_name"),
                rs.getString("status")
        );
    }
}
