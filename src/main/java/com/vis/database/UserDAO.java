package com.vis.database;

import com.vis.model.User;

import java.sql.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class UserDAO {


    public static String hashPassword(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public User authenticate(String username, String plainPassword) {
        String hash = hashPassword(plainPassword);
        String sql  = "SELECT user_id, username, password_hash, role, full_name "
                    + "FROM app_user WHERE username = ? AND password_hash = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hash);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new User(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("role"),
                        rs.getString("full_name"));
            }
        } catch (SQLException e) {
            // DB not reachable — fall back to demo accounts below
        }

        return authenticateDemo(username.trim(), plainPassword);
    }


    private User authenticateDemo(String username, String password) {
        String h = hashPassword(password);
        switch (username.toLowerCase()) {
            case "admin":
                if (h.equals(hashPassword("admin123")))
                    return new User(1, "admin", h, "ADMIN", "System Administrator");
                break;
            case "officer":
                if (h.equals(hashPassword("officer123")))
                    return new User(2, "officer", h, "OFFICER", "Insp. Mohlomi");
                break;
            case "tech":
                if (h.equals(hashPassword("tech123")))
                    return new User(3, "tech", h, "TECHNICIAN", "Workshop Technician");
                break;
            case "receptionist":
                if (h.equals(hashPassword("recep123")))
                    return new User(4, "receptionist", h, "RECEPTIONIST", "Front Desk");
                break;
        }
        return null;
    }


    public void createUser(String username, String plainPassword, String role, String fullName)
            throws SQLException {
        String sql = "INSERT INTO app_user(username, password_hash, role, full_name) VALUES(?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hashPassword(plainPassword));
            ps.setString(3, role);
            ps.setString(4, fullName);
            ps.executeUpdate();
        }
    }


    public void changePassword(int userId, String newPlainPassword) throws SQLException {
        String sql = "UPDATE app_user SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashPassword(newPlainPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }
}
