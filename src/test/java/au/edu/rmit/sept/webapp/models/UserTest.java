package au.edu.rmit.sept.webapp.models;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

public class UserTest {

    @Test
    public void gettersAndSetters_shouldWork() {
        User u = new User();
        u.setUsername("alice");
        u.setEmail("alice@example.com");
        u.setPassword("s3cr3t");
        u.setRole(Role.USER);

        assertEquals("alice", u.getUsername());
        assertEquals("alice@example.com", u.getEmail());
        assertEquals("s3cr3t", u.getPassword());
        assertEquals(Role.USER, u.getRole());
    }

    @Test
    public void bannedFields_defaultAndSetters() {
        User u = new User("bob", "bob@example.com", "pw", Role.USER);
        assertNotNull(u.getBanned());
        assertFalse(u.getBanned());

        u.setBanned(true);
        assertTrue(u.getBanned());

        LocalDateTime now = LocalDateTime.now();
        u.setBannedAt(now);
        u.setBannedBy("admin");
        u.setBannedReason("violation");

        assertEquals(now, u.getBannedAt());
        assertEquals("admin", u.getBannedBy());
        assertEquals("violation", u.getBannedReason());
    }
}
