package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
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

    @BeforeEach
    void setUp() {
        admin1 = new User("admin1", "a1@example.com", "pass1", Role.ADMIN);
        admin2 = new User("admin2", "a2@example.com", "pass2", Role.ADMIN);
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
}
