package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;

@SpringBootTest
@Transactional
public class UserRepositoryImplTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private DataSource dataSource;

    private UserRepositoryImpl userRepository;

    @BeforeEach
    void setUp() throws Exception {
        // Clean first to remove any leftover data
        flyway.clean();
        flyway.migrate();
        userRepository = new UserRepositoryImpl(dataSource);

        // Seed test users
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {

            stmt.setString(1, "user1");
            stmt.setString(2, "user1@example.com");
            stmt.setString(3, "pass1");
            stmt.setString(4, Role.USER.name());
            stmt.executeUpdate();

            stmt.setString(1, "user2");
            stmt.setString(2, "user2@example.com");
            stmt.setString(3, "pass2");
            stmt.setString(4, Role.USER.name());
            stmt.executeUpdate();

            stmt.setString(1, "admin");
            stmt.setString(2, "admin@example.com");
            stmt.setString(3, "adminpass");
            stmt.setString(4, Role.ADMIN.name());
            stmt.executeUpdate();
        }
    }

    @AfterEach
    void tearDown() {
        flyway.clean();
    }

    @Test
    void findAll_shouldReturnAllUsers() {
        List<User> users = userRepository.findAll();

        // Verify the specific users we expect are present
        assertTrue(users.stream()
                .anyMatch(u -> "user1".equals(u.getUsername()) && "user1@example.com".equals(u.getEmail())));
        assertTrue(users.stream()
                .anyMatch(u -> "user2".equals(u.getUsername()) && "user2@example.com".equals(u.getEmail())));
        assertTrue(users.stream()
                .anyMatch(u -> "admin".equals(u.getUsername()) && "admin@example.com".equals(u.getEmail())));

        // Also verify we have at least our expected users
        assertTrue(users.size() >= 3, "Should have at least 3 users, but found " + users.size());
    }

    @Test
    void findByRole_shouldReturnCorrectUsers() {
        List<User> admins = userRepository.findByRole(Role.ADMIN);
        assertTrue(admins.stream().anyMatch(u -> "admin@example.com".equals(u.getEmail())));

        List<User> regularUsers = userRepository.findByRole(Role.USER);
        assertTrue(regularUsers.stream().anyMatch(u -> "user1@example.com".equals(u.getEmail())));
        assertTrue(regularUsers.stream().anyMatch(u -> "user2@example.com".equals(u.getEmail())));
        assertTrue(regularUsers.size() >= 2,
                "Should have at least 2 USER role users, but found " + regularUsers.size());
    }

    @Test
    void findByRole_shouldReturnEmptyForNonexistentRole() throws SQLException {
        // Remove all admin users to test empty result
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE role = ?")) {
            stmt.setString(1, Role.ADMIN.name());
            stmt.executeUpdate();
        }

        List<User> admins = userRepository.findByRole(Role.ADMIN);
        assertTrue(admins.isEmpty());
    }

    @Test
    void saveUser_shouldInsertUser() throws SQLException {
        User newUser = new User("newuser", "newuser@example.com", "newpass", Role.USER);
        userRepository.save(newUser);

        List<User> all = userRepository.findAll();
        assertTrue(all.stream().anyMatch(u -> "newuser@example.com".equals(u.getEmail())));
        assertTrue(all.stream().anyMatch(u -> "newuser".equals(u.getUsername())));
    }

    @Test
    void findByUsername_shouldReturnCorrectUser() {
        User u = userRepository.findByUsername("user1");
        assertNotNull(u);
        assertEquals("user1@example.com", u.getEmail());
    }

    @Test
    void findByUsername_shouldReturnNullForNonexistentUser() {
        User u = userRepository.findByUsername("nonexistent");
        assertNull(u);
    }

    @Test
    void findByEmail_shouldReturnCorrectUser() {
        User u = userRepository.findByEmail("user2@example.com");
        assertNotNull(u);
        assertEquals("user2", u.getUsername());
    }

    @Test
    void findByEmail_shouldReturnNullForNonexistentEmail() {
        User u = userRepository.findByEmail("noone@example.com");
        assertNull(u);
    }

    // Exception handling tests

    @Test
    void findByUsername_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByUsername("testuser");
        });

        assertEquals("Error finding user by username", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void findByEmail_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByEmail("test@example.com");
        });

        assertEquals("Error finding user by email", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void save_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);
        User testUser = new User("testuser", "test@example.com", "password", Role.USER);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.save(testUser);
        });

        assertEquals("Error saving user", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void findAll_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findAll();
        });

        assertEquals("Error finding all users", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void findByRole_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByRole(Role.USER);
        });

        assertEquals("Error finding users by role", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void findByUsername_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByUsername("testuser");
        });

        assertEquals("Error finding user by username", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void findByEmail_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByEmail("test@example.com");
        });

        assertEquals("Error finding user by email", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void save_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);
        User testUser = new User("testuser", "test@example.com", "password", Role.USER);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.save(testUser);
        });

        assertEquals("Error saving user", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void findAll_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findAll();
        });

        assertEquals("Error finding all users", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void findByRole_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByRole(Role.USER);
        });

        assertEquals("Error finding users by role", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void findByUsername_shouldThrowRuntimeException_whenResultSetFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockResultSet.next()).thenThrow(new SQLException("ResultSet error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByUsername("testuser");
        });

        assertEquals("Error finding user by username", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("ResultSet error", exception.getCause().getMessage());
    }

    @Test
    void findByEmail_shouldThrowRuntimeException_whenResultSetFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockResultSet.next()).thenThrow(new SQLException("ResultSet error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findByEmail("test@example.com");
        });

        assertEquals("Error finding user by email", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("ResultSet error", exception.getCause().getMessage());
    }

    @Test
    void updateUser_shouldModifyFields() throws SQLException {
        User u = userRepository.findByUsername("user1");
        assertNotNull(u);

        u.setEmail("user1_changed@example.com");
        u.setPassword("newpass");
        u.setRole(Role.USER);
        u.setBanned(true);
        u.setBannedAt(java.time.LocalDateTime.now());
        u.setBannedBy("testadmin");
        u.setBannedReason("test reason");

        userRepository.updateUserStatus(u);

        User updated = userRepository.findByUsername("user1");
        assertNotNull(updated);
        assertEquals("user1_changed@example.com", updated.getEmail());
        assertEquals("newpass", updated.getPassword());
        assertEquals(Role.USER, updated.getRole());
    }

    @Test
    void save_shouldSetTimestampAndExecuteUpdate() throws SQLException {

        DataSource spyDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(spyDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeUpdate()).thenReturn(1);

        User user = new User("testuser", "test@example.com", "password", Role.USER);
        user.setBanned(true);
        user.setBannedAt(java.time.LocalDateTime.of(2025, 10, 10, 10, 0));
        user.setBannedBy("admin");
        user.setBannedReason("violation");

        User result = new UserRepositoryImpl(spyDataSource).save(user);

        assertEquals(user, result);

        verify(mockStmt).setString(1, "testuser");
        verify(mockStmt).setString(2, "test@example.com");
        verify(mockStmt).setString(3, "password");
        verify(mockStmt).setString(4, "USER");
        verify(mockStmt).setBoolean(5, true);
        verify(mockStmt).setTimestamp(eq(6), any(java.sql.Timestamp.class));
        verify(mockStmt).setString(7, "admin");
        verify(mockStmt).setString(8, "violation");
        verify(mockStmt).executeUpdate();
    }

    @Test
    void save_shouldSetNullTimestampWhenBannedAtIsNull() throws SQLException {
        DataSource spyDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(spyDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeUpdate()).thenReturn(1);

        User user = new User("testuser", "test@example.com", "password", Role.USER);
        user.setBanned(true); // bannedAt null

        new UserRepositoryImpl(spyDataSource).save(user);

        verify(mockStmt).setTimestamp(6, null);
        verify(mockStmt).executeUpdate();
    }

    @Test
    void save_shouldThrowRuntimeExceptionWhenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        // Make BOTH the full SQL and fallback SQL fail
        when(mockStmt.executeUpdate()).thenThrow(new SQLException("DB down"));

        User user = new User("u", "e@example.com", "pass", Role.USER);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> new UserRepositoryImpl(mockDataSource).save(user));
        assertEquals("Error saving user", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("DB down", ex.getCause().getMessage());
    }

    @Test
    void updateUserStatus_shouldSetTimestampAndExecuteUpdate() throws SQLException {
        DataSource spyDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(spyDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeUpdate()).thenReturn(1);

        User user = new User("testuser", "new@example.com", "pass2", Role.ADMIN);
        user.setBanned(true);
        user.setBannedAt(java.time.LocalDateTime.of(2025, 10, 10, 12, 0));
        user.setBannedBy("admin");
        user.setBannedReason("reason");

        User result = new UserRepositoryImpl(spyDataSource).updateUserStatus(user);

        assertEquals(user, result);

        verify(mockStmt).setString(1, "new@example.com");
        verify(mockStmt).setString(2, "pass2");
        verify(mockStmt).setString(3, "ADMIN");
        verify(mockStmt).setBoolean(4, true);
        verify(mockStmt).setTimestamp(eq(5), any(java.sql.Timestamp.class));
        verify(mockStmt).setString(6, "admin");
        verify(mockStmt).setString(7, "reason");
        verify(mockStmt).setString(8, "testuser");
        verify(mockStmt).executeUpdate();
    }

    @Test
    void updateUserStatus_shouldSetNullTimestampWhenBannedAtIsNull() throws SQLException {
        DataSource spyDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(spyDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeUpdate()).thenReturn(1);

        User user = new User("testuser", "new@example.com", "pass2", Role.ADMIN);
        user.setBanned(true); // bannedAt null

        new UserRepositoryImpl(spyDataSource).updateUserStatus(user);

        verify(mockStmt).setTimestamp(5, null);
        verify(mockStmt).executeUpdate();
    }

    @Test
    void updateUserStatus_shouldThrowRuntimeExceptionWhenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        // Make BOTH the full SQL and fallback SQL fail
        when(mockStmt.executeUpdate()).thenThrow(new SQLException("DB down"));

        User user = new User("u", "e@example.com", "pass", Role.USER);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> new UserRepositoryImpl(mockDataSource).updateUserStatus(user));
        assertEquals("Error updating user", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("DB down", ex.getCause().getMessage());
    }

    // Tests for findBannedUsers()
    @Test
    void findBannedUsers_shouldReturnBannedUsers() throws SQLException {
        // Ban one user
        User user = userRepository.findByUsername("user1");
        assertNotNull(user);
        user.setBanned(true);
        user.setBannedAt(java.time.LocalDateTime.now());
        user.setBannedBy("admin");
        user.setBannedReason("test ban");
        userRepository.updateUserStatus(user);

        List<User> bannedUsers = userRepository.findBannedUsers();

        assertTrue(bannedUsers.stream().anyMatch(u -> "user1".equals(u.getUsername())));
        assertTrue(bannedUsers.stream().allMatch(User::getBanned));
    }

    @Test
    void findBannedUsers_shouldReturnEmptyListWhenNoBannedUsers() throws SQLException {
        // Ensure no users are banned
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement("UPDATE users SET banned = FALSE")) {
            stmt.executeUpdate();
        }

        List<User> bannedUsers = userRepository.findBannedUsers();
        assertTrue(bannedUsers.isEmpty());
    }

    @Test
    void findBannedUsers_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findBannedUsers();
        });

        assertEquals("Error finding banned users", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Database connection failed", exception.getCause().getMessage());
    }

    @Test
    void findBannedUsers_shouldThrowRuntimeException_whenPreparedStatementFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Statement preparation failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findBannedUsers();
        });

        assertEquals("Error finding banned users", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("Statement preparation failed", exception.getCause().getMessage());
    }

    @Test
    void findBannedUsers_shouldThrowRuntimeException_whenResultSetFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockResultSet.next()).thenThrow(new SQLException("ResultSet error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            repository.findBannedUsers();
        });

        assertEquals("Error finding banned users", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
        assertEquals("ResultSet error", exception.getCause().getMessage());
    }

    // Tests for save() fallback logic
    @Test
    void save_shouldUseFallbackSql_whenFullSqlFails() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection1 = mock(Connection.class);
        Connection mockConnection2 = mock(Connection.class);
        PreparedStatement mockStmt1 = mock(PreparedStatement.class);
        PreparedStatement mockStmt2 = mock(PreparedStatement.class);

        // First connection for full SQL (will fail)
        when(mockDataSource.getConnection())
                .thenReturn(mockConnection1)
                .thenReturn(mockConnection2);

        // Full SQL fails with SQLException
        when(mockConnection1.prepareStatement(anyString())).thenReturn(mockStmt1);
        when(mockStmt1.executeUpdate()).thenThrow(new SQLException("Column not found"));

        // Fallback SQL succeeds
        when(mockConnection2.prepareStatement(anyString())).thenReturn(mockStmt2);
        when(mockStmt2.executeUpdate()).thenReturn(1);

        User user = new User("testuser", "test@example.com", "password", Role.USER);
        User result = new UserRepositoryImpl(mockDataSource).save(user);

        assertEquals(user, result);

        // Verify fallback SQL was called with correct parameters
        verify(mockStmt2).setString(1, "testuser");
        verify(mockStmt2).setString(2, "test@example.com");
        verify(mockStmt2).setString(3, "password");
        verify(mockStmt2).setString(4, "USER");
        verify(mockStmt2).executeUpdate();
    }

    // Tests for mapResultSetToUser() with null timestamp
    @Test
    void findByUsername_shouldHandleNullBannedAtTimestamp() throws SQLException {
        // Insert user with banned=true but banned_at=null
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO users (username, email, password, role, banned, banned_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            stmt.setString(1, "nulltimeuser");
            stmt.setString(2, "nulltime@example.com");
            stmt.setString(3, "pass");
            stmt.setString(4, Role.USER.name());
            stmt.setBoolean(5, true);
            stmt.setTimestamp(6, null);
            stmt.executeUpdate();
        }

        User user = userRepository.findByUsername("nulltimeuser");

        assertNotNull(user);
        assertEquals("nulltimeuser", user.getUsername());
        assertTrue(user.getBanned());
        assertNull(user.getBannedAt()); // Should be null
    }

    // Tests for mapResultSetToUser() SQLException handling
    @Test
    void findByUsername_shouldIgnoreSQLException_whenReadingBannedFields() throws SQLException {
        // Create a user in a database that doesn't have banned columns
        // This simulates the old schema where banned fields don't exist
        // We'll use the fallback save which doesn't set banned fields
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeQuery()).thenReturn(mockResultSet);

        // ResultSet returns user data
        when(mockResultSet.next()).thenReturn(true).thenReturn(false);
        when(mockResultSet.getString("username")).thenReturn("testuser");
        when(mockResultSet.getString("email")).thenReturn("test@example.com");
        when(mockResultSet.getString("password")).thenReturn("password");
        when(mockResultSet.getString("role")).thenReturn("USER");

        // Simulate SQLException when trying to read banned fields (old schema)
        when(mockResultSet.getBoolean("banned")).thenThrow(new SQLException("Column 'banned' not found"));

        // Should not throw - should ignore the SQLException and return user with basic
        // fields
        User user = repository.findByUsername("testuser");

        assertNotNull(user);
        assertEquals("testuser", user.getUsername());
        assertEquals("test@example.com", user.getEmail());
        assertEquals(Role.USER, user.getRole());
        // Banned fields should be default/null since SQLException was ignored
    }

    @Test
    void findAll_shouldIgnoreSQLException_whenReadingBannedFieldsForMultipleUsers() throws SQLException {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStmt = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        UserRepository repository = new UserRepositoryImpl(mockDataSource);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStmt);
        when(mockStmt.executeQuery()).thenReturn(mockResultSet);

        // Two users in result set
        when(mockResultSet.next()).thenReturn(true).thenReturn(true).thenReturn(false);

        // First user
        when(mockResultSet.getString("username")).thenReturn("user1").thenReturn("user2");
        when(mockResultSet.getString("email")).thenReturn("user1@example.com").thenReturn("user2@example.com");
        when(mockResultSet.getString("password")).thenReturn("pass1").thenReturn("pass2");
        when(mockResultSet.getString("role")).thenReturn("USER").thenReturn("ADMIN");

        // Simulate SQLException when trying to read banned fields
        when(mockResultSet.getBoolean("banned")).thenThrow(new SQLException("Column 'banned' not found"));

        List<User> users = repository.findAll();

        assertEquals(2, users.size());
        assertEquals("user1", users.get(0).getUsername());
        assertEquals("user2", users.get(1).getUsername());
    }

    @Test
    void mapResultSetToUser_shouldHandleNonNullTimestampConversion() throws SQLException {
        // Insert user with a specific banned_at timestamp
        java.time.LocalDateTime specificTime = java.time.LocalDateTime.of(2025, 5, 15, 14, 30, 0);

        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO users (username, email, password, role, banned, banned_at, banned_by, banned_reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            stmt.setString(1, "timeuser");
            stmt.setString(2, "time@example.com");
            stmt.setString(3, "pass");
            stmt.setString(4, Role.USER.name());
            stmt.setBoolean(5, true);
            stmt.setTimestamp(6, java.sql.Timestamp.valueOf(specificTime));
            stmt.setString(7, "admin");
            stmt.setString(8, "test reason");
            stmt.executeUpdate();
        }

        User user = userRepository.findByUsername("timeuser");

        assertNotNull(user);
        assertEquals("timeuser", user.getUsername());
        assertTrue(user.getBanned());
        assertNotNull(user.getBannedAt());
        assertEquals(specificTime, user.getBannedAt());
        assertEquals("admin", user.getBannedBy());
        assertEquals("test reason", user.getBannedReason());
    }

    // @Test
    // void deleteByUsername_removesUserFromDatabase() {
    //     // Confirm user exists before deletion
    //     User existingUser = userRepository.findByUsername("testuser");
    //     assertNotNull(existingUser, "User should exist before deletion");

    //     // Call the method under test
    //     userRepository.deleteByUsername("testuser");

    //     // Confirm user no longer exists
    //     User deletedUser = userRepository.findByUsername("testuser");
    //     assertNull(deletedUser, "User should be deleted from the database");
    // }

    @Test
    void deleteByUsername_throwsRuntimeException_onSQLException() throws Exception {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);

        when(mockDataSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);

        doThrow(new SQLException("DB error")).when(mockStatement).executeUpdate();

        UserRepositoryImpl repo = new UserRepositoryImpl(mockDataSource);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> repo.deleteByUsername("testuser"));

        assertTrue(ex.getMessage().contains("Error deleting user"));
        assertTrue(ex.getCause() instanceof SQLException);

        verify(mockStatement).setString(1, "testuser");
        verify(mockStatement).executeUpdate();
        verify(mockConnection).close();
        verify(mockStatement).close();
    }

}