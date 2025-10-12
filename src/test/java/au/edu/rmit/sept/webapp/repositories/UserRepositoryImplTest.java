package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
    void deleteByUsername_shouldDeleteUser() throws SQLException {
        // Given a user to delete
        String usernameToDelete = "user1";
        
        // Ensure the user exists first
        User u = userRepository.findByUsername(usernameToDelete);
        assertNotNull(u, "User should exist before deletion");
        
        // Perform delete
        userRepository.deleteByUsername(usernameToDelete);
        
        // Assert that the user no longer exists
        User deletedUser = userRepository.findByUsername(usernameToDelete);
        assertNull(deletedUser, "User should be deleted");
    }


    @Test
    void updateUserStatus_shouldWorkWhenNoChangesMade() throws SQLException {
        // Retrieve the user and make no changes
        User u = userRepository.findByUsername("user1");
        assertNotNull(u);
        
        // Save the original values
        String originalEmail = u.getEmail();
        String originalPassword = u.getPassword();
        
        // Update user with the same values
        userRepository.updateUserStatus(u);
        
        // Ensure no fields were changed
        User updatedUser = userRepository.findByUsername("user1");
        assertNotNull(updatedUser);
        assertEquals(originalEmail, updatedUser.getEmail());
        assertEquals(originalPassword, updatedUser.getPassword());
    }

    @Test
    void findBannedUsers_shouldReturnOnlyBannedUsers() throws SQLException {
        // First, mark one user as banned
        try (Connection conn = dataSource.getConnection();
            PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE users SET banned = TRUE WHERE username = ?")) {
            stmt.setString(1, "user1");
            stmt.executeUpdate();
        }
        
        // Call the method to get banned users
        List<User> bannedUsers = userRepository.findBannedUsers();
        
        // Assert that only the banned user is returned
        assertTrue(bannedUsers.stream().anyMatch(u -> "user1".equals(u.getUsername())));
        assertFalse(bannedUsers.stream().anyMatch(u -> "user2".equals(u.getUsername())));
    }

    @Test
    void save_shouldThrowExceptionIfRequiredFieldIsNull() {
        // Create a user with a null username
        User invalidUser = new User(null, "invalid@example.com", "password", Role.USER);
        
        // Assert that saving this user throws an exception
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userRepository.save(invalidUser);
        });

        assertEquals("Error saving user", exception.getMessage());
        assertTrue(exception.getCause() instanceof SQLException);
    }



}