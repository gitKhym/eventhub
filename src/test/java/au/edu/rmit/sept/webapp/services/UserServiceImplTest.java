package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.List;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class UserServiceImplTest {

    @MockBean
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    private User admin1;
    private User admin2;
    private User user;
    private User bannedUser;

    @BeforeEach
    void setUp() {
        admin1 = new User("admin1", "a1@example.com", "pass1", Role.ADMIN);
        admin2 = new User("admin2", "a2@example.com", "pass2", Role.ADMIN);
        user = new User("john", "john@example.com", "pass", Role.USER);
        bannedUser = new User("banned", "banned@example.com", "pass", Role.USER);
        bannedUser.setBanned(true);
    }

    @Test
    void findByRole_shouldReturnAdmins() {
        // Arrange
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(List.of(admin1, admin2));

        // Act
        List<User> admins = userService.findByRole(Role.ADMIN);

        // Assert
        assertNotNull(admins);
        assertEquals(2, admins.size());
        assertTrue(admins.contains(admin1));
        assertTrue(admins.contains(admin2));
        verify(userRepository).findByRole(Role.ADMIN);
    }

    @Test
    void createAdmin_shouldSaveAdmin() {
        // Arrange
        User expectedAdmin = new User("newadmin", "newadmin@example.com", "password", Role.ADMIN);
        when(userRepository.save(any())).thenReturn(expectedAdmin);

        // Act
        User created = userService.createAdmin("newadmin", "newadmin@example.com", "password");

        // Assert
        assertNotNull(created);
        assertEquals(Role.ADMIN, created.getRole());
        assertEquals("newadmin", created.getUsername());
        assertEquals("newadmin@example.com", created.getEmail());

        // Verify that the repository was called with a User that matches expectedAdmin
        // fields
        verify(userRepository).save(argThat(user -> user.getUsername().equals(expectedAdmin.getUsername()) &&
                user.getEmail().equals(expectedAdmin.getEmail()) &&
                user.getRole() == expectedAdmin.getRole()));
    }

    // --- banUser tests ---

    @Test
    void banUser_shouldBanActiveUser() {
        // Arrange
        when(userRepository.findByUsername("john")).thenReturn(user);

        // Act
        userService.banUser("john", "admin", "Violation of rules");

        // Assert
        assertTrue(user.getBanned());
        assertNotNull(user.getBannedAt());
        assertEquals("admin", user.getBannedBy());
        assertEquals("Violation of rules", user.getBannedReason());
        verify(userRepository).updateUserStatus(user);
    }

    @Test
    void banUser_shouldDoNothingIfAlreadyBanned() {
        // Arrange
        when(userRepository.findByUsername("banned")).thenReturn(bannedUser);

        // Act
        userService.banUser("banned", "admin", "reason");

        // Assert
        verify(userRepository, never()).updateUserStatus(any());
    }

    @Test
    void banUser_shouldThrowExceptionIfUserNotFound() {
        // Arrange
        when(userRepository.findByUsername("missing")).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.banUser("missing", "admin", "reason"));
        verify(userRepository, never()).updateUserStatus(any());
    }

    // --- unbanUser tests ---

    @Test
    void unbanUser_shouldUnbanBannedUser() {
        // Arrange
        when(userRepository.findByUsername("banned")).thenReturn(bannedUser);

        // Act
        userService.unbanUser("banned", "admin");

        // Assert
        assertFalse(bannedUser.getBanned());
        assertNull(bannedUser.getBannedAt());
        assertEquals("admin", bannedUser.getBannedBy());
        assertNull(bannedUser.getBannedReason());
        verify(userRepository).updateUserStatus(bannedUser);
    }

    @Test
    void unbanUser_shouldDoNothingIfUserNotBanned() {
        // Arrange
        when(userRepository.findByUsername("john")).thenReturn(user);

        // Act
        userService.unbanUser("john", "admin");

        // Assert
        verify(userRepository, never()).updateUserStatus(any());
    }

    @Test
    void unbanUser_shouldThrowExceptionIfUserNotFound() {
        // Arrange
        when(userRepository.findByUsername("missing")).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> userService.unbanUser("missing", "admin"));
        verify(userRepository, never()).updateUserStatus(any());
    }

    // --- findBannedUsers tests ---

    @Test
    void findBannedUsers_shouldReturnBannedUsers() {
        // Arrange
        when(userRepository.findBannedUsers()).thenReturn(List.of(bannedUser));

        // Act
        List<User> result = userService.findBannedUsers();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.contains(bannedUser));
        verify(userRepository).findBannedUsers();
    }

    @Test
    void getAllUsers_shouldReturnAllUsers() {
        // Arrange
        User user1 = new User("user1", "u1@example.com", "pass1", Role.USER);
        User user2 = new User("admin1", "a1@example.com", "pass2", Role.ADMIN);
        when(userRepository.findAll()).thenReturn(List.of(user1, user2));

        // Act
        List<User> result = userService.getAllUsers();

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains(user1));
        assertTrue(result.contains(user2));
        verify(userRepository).findAll();
    }

    @Test
    void getRegularUsers_shouldReturnOnlyNonAdminUsers() {
        // Arrange
        User user1 = new User("user1", "u1@example.com", "pass1", Role.USER);
        User user2 = new User("superadmin1", "sa1@example.com", "pass2", Role.SUPERADMIN);
        User user3 = new User("user2", "u2@example.com", "pass3", Role.USER);
        User user4 = new User("admin1", "a1@example.com", "pass4", Role.ADMIN);

        when(userRepository.findAll()).thenReturn(List.of(user1, user2, user3, user4));

        // Act
        List<User> regularUsers = userService.getRegularUsers();

        // Assert
        assertNotNull(regularUsers);
        assertEquals(2, regularUsers.size());
        assertTrue(regularUsers.contains(user1));
        assertTrue(regularUsers.contains(user3));
        assertFalse(regularUsers.contains(user2));
        assertFalse(regularUsers.contains(user4));
        verify(userRepository).findAll();
    }

    @Test
    void findByUsername_shouldReturnUser_whenExists() {
        // Arrange
        when(userRepository.findByUsername("john")).thenReturn(user);

        // Act
        User result = userService.findByUsername("john");

        // Assert
        assertNotNull(result);
        assertEquals("john", result.getUsername());
        assertEquals("john@example.com", result.getEmail());
        verify(userRepository).findByUsername("john");
    }

    @Test
    void findByUsername_shouldReturnNull_whenNotExists() {
        // Arrange
        when(userRepository.findByUsername("missing")).thenReturn(null);

        // Act
        User result = userService.findByUsername("missing");

        // Assert
        assertNull(result);
        verify(userRepository).findByUsername("missing");
    }

    @Test
    void findByEmail_shouldReturnUser_whenExists() {
        // Arrange
        when(userRepository.findByEmail("john@example.com")).thenReturn(user);

        // Act
        User result = userService.findByEmail("john@example.com");

        // Assert
        assertNotNull(result);
        assertEquals("john", result.getUsername());
        assertEquals("john@example.com", result.getEmail());
        verify(userRepository).findByEmail("john@example.com");
    }

    @Test
    void findByEmail_shouldReturnNull_whenNotExists() {
        // Arrange
        when(userRepository.findByEmail("missing@example.com")).thenReturn(null);

        // Act
        User result = userService.findByEmail("missing@example.com");

        // Assert
        assertNull(result);
        verify(userRepository).findByEmail("missing@example.com");
    }

    @Test
    void save_shouldReturnSavedUser() {
        // Arrange
        User newUser = new User("alice", "alice@example.com", "password", Role.USER);
        when(userRepository.save(newUser)).thenReturn(newUser);

        // Act
        User result = userService.save(newUser);

        // Assert
        assertNotNull(result);
        assertEquals("alice", result.getUsername());
        assertEquals("alice@example.com", result.getEmail());
        verify(userRepository).save(newUser);
    }

    @Test
    void deleteAdminByUsername_shouldCallRepositoryDelete() {
        // Arrange
        String username = "adminToDelete";

        // Act
        userService.deleteAdminByUsername(username);

        // Assert
        verify(userRepository).deleteByUsername(username);
    }


}
