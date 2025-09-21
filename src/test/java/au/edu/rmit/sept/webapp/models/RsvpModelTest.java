package au.edu.rmit.sept.webapp.models;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class RsvpModelTest {

    private Rsvp rsvp;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        rsvp = new Rsvp();
        now = LocalDateTime.of(2025, 1, 2, 10, 15);
    }

    @Test
    void newRsvp_shouldHaveEmptyFields() {
        Rsvp fresh = new Rsvp();

        assertNull(fresh.getRsvpId());
        assertNull(fresh.getEventId());
        assertNull(fresh.getAttendeeName());
        assertNull(fresh.getAttendeeEmail());
        assertNull(fresh.getRsvpStatus());
        assertNull(fresh.getRsvpAt());
        assertNull(fresh.getEventTitle());
    }

    // Setters/getters for the common fields
    @Test
    void rsvp_shouldStoreFields() {
        Long rsvpId = 10L;
        Long eventId = 22L;
        String name = "Jane Doe";
        String email = "jane@example.com";
        String status = "GOING";

        rsvp.setRsvpId(rsvpId);
        rsvp.setEventId(eventId);
        rsvp.setAttendeeName(name);
        rsvp.setAttendeeEmail(email);
        rsvp.setRsvpStatus(status);
        rsvp.setRsvpAt(now);
        rsvp.setEventTitle("Tech Talk");

        assertEquals(rsvpId, rsvp.getRsvpId());
        assertEquals(eventId, rsvp.getEventId());
        assertEquals(name, rsvp.getAttendeeName());
        assertEquals(email, rsvp.getAttendeeEmail());
        assertEquals(status, rsvp.getRsvpStatus());
        assertEquals(now, rsvp.getRsvpAt());
        assertEquals("Tech Talk", rsvp.getEventTitle());
    }

    @Test
    void rsvp_constructorWithParameters_shouldSetValues() {
        Long rsvpId = 5L;
        Long eventId = 99L;
        String name = "John Smith";
        String email = "john@uni.edu";
        String status = "INTERESTED";
        LocalDateTime at = now;

        Rsvp withParams = new Rsvp(rsvpId, eventId, name, email, status, at);

        assertEquals(rsvpId, withParams.getRsvpId());
        assertEquals(eventId, withParams.getEventId());
        assertEquals(name, withParams.getAttendeeName());
        assertEquals(email, withParams.getAttendeeEmail());
        assertEquals(status, withParams.getRsvpStatus());
        assertEquals(at, withParams.getRsvpAt());

        assertNull(withParams.getEventTitle());

        withParams.setEventTitle("Welcome Week");
        assertEquals("Welcome Week", withParams.getEventTitle());
    }

    @Test
    void rsvp_shouldAllowUpdatingStatusAndTime() {
        Rsvp withParams = new Rsvp(1L, 2L, "Alex", "alex@x.com", "INTERESTED", now.minusDays(1));
        withParams.setRsvpStatus("GOING");
        withParams.setRsvpAt(now);

        assertEquals("GOING", withParams.getRsvpStatus());
        assertEquals(now, withParams.getRsvpAt());
    }

    @Test
    void rsvp_defaultTickets_isOne() {
        Rsvp fresh = new Rsvp();
        assertEquals(1, fresh.getTickets());
    }

    @Test
    void setTickets_shouldUpdateValue() {
        rsvp.setTickets(3);
        assertEquals(3, rsvp.getTickets());

        rsvp.setTickets(0); //
        assertEquals(0, rsvp.getTickets());
    }
}
