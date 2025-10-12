package au.edu.rmit.sept.webapp.repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;

@Repository
public class UserRepositoryImpl implements UserRepository {
    private final DataSource dataSource;

    public UserRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next())
                    return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding user by username", e);
        }
        return null;
    }

    @Override
    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next())
                    return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding user by email", e);
        }
        return null;
    }

    @Override
    public User save(User user) {
        String fullSql = "INSERT INTO users (username, email, password, role, banned, banned_at, banned_by, banned_reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement stmt = conn.prepareStatement(fullSql)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            stmt.setString(4, user.getRole().name());
            stmt.setBoolean(5, Boolean.TRUE.equals(user.getBanned()));
            if (user.getBannedAt() != null) {
                stmt.setTimestamp(6, java.sql.Timestamp.valueOf(user.getBannedAt()));
            } else {
                stmt.setTimestamp(6, null);
            }
            stmt.setString(7, user.getBannedBy());
            stmt.setString(8, user.getBannedReason());
            stmt.executeUpdate();
            return user;
        } catch (SQLException e) {
            String oldSql = "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)";
            try (Connection conn = dataSource.getConnection(); PreparedStatement stmt = conn.prepareStatement(oldSql)) {
                stmt.setString(1, user.getUsername());
                stmt.setString(2, user.getEmail());
                stmt.setString(3, user.getPassword());
                stmt.setString(4, user.getRole().name());
                stmt.executeUpdate();
                return user;
            } catch (SQLException ex) {
                throw new RuntimeException("Error saving user", ex);
            }
        }
    }

    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all users", e);
        }
        return users;
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        // Reading a user
        user.setRole(Role.valueOf(rs.getString("role")));
        try {
            user.setBanned(rs.getBoolean("banned"));
            java.sql.Timestamp ts = rs.getTimestamp("banned_at");
            if (ts != null)
                user.setBannedAt(ts.toLocalDateTime());
            user.setBannedBy(rs.getString("banned_by"));
            user.setBannedReason(rs.getString("banned_reason"));
        } catch (SQLException ignore) {
        }
        return user;
    }

    @Override
    public User updateUserStatus(User user) {
        String fullSql = "UPDATE users SET email = ?, password = ?, role = ?, banned = ?, banned_at = ?, banned_by = ?, banned_reason = ? WHERE username = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement stmt = conn.prepareStatement(fullSql)) {
            stmt.setString(1, user.getEmail());
            stmt.setString(2, user.getPassword());
            stmt.setString(3, user.getRole().name());
            stmt.setBoolean(4, user.getBanned());
            if (user.getBannedAt() != null)
                stmt.setTimestamp(5, java.sql.Timestamp.valueOf(user.getBannedAt()));
            else
                stmt.setTimestamp(5, null);
            stmt.setString(6, user.getBannedBy());
            stmt.setString(7, user.getBannedReason());
            stmt.setString(8, user.getUsername());
            stmt.executeUpdate();
            return user;
        } catch (SQLException e) {
            String oldSql = "UPDATE users SET email = ?, password = ?, role = ? WHERE username = ?";
            try (Connection conn = dataSource.getConnection(); PreparedStatement stmt = conn.prepareStatement(oldSql)) {
                stmt.setString(1, user.getEmail());
                stmt.setString(2, user.getPassword());
                stmt.setString(3, user.getRole().name());
                stmt.setString(4, user.getUsername());
                stmt.executeUpdate();
                return user;
            } catch (SQLException ex) {
                throw new RuntimeException("Error updating user", ex);
            }
        }
    }

    @Override
    public List<User> findBannedUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE banned = TRUE";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding banned users", e);
        }
        return users;
    }

    @Override
    public List<User> findByRole(Role role) {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, role.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding users by role", e);
        }
        return users;
    }

    @Override
    public void deleteByUsername(String username) {
        String sql = "DELETE FROM users WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting user", e);
        }
    }
}
