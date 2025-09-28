package org.ren1kron;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.Optional;

public class UserManager {
    private final MessageDigest md;

    public UserManager() throws NoSuchAlgorithmException {
        this.md = MessageDigest.getInstance("MD2"); // ТЗ: MD2
    }

    public boolean register(String login, String pass) throws SQLException {
        String hash = hash(pass);
        String sql = "INSERT INTO users(login, pass_hash) VALUES (?, ?)";
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, hash);
            return ps.executeUpdate() == 1;
        }
    }

    public Optional<Long> authenticate(String login, String pass) throws SQLException {
        String hash = hash(pass);
        String sql = "SELECT id FROM users WHERE login = ? AND pass_hash = ?";
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, hash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("id")) : Optional.empty();
            }
        }
    }

    private String hash(String input) {
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
