package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;

@SpringBootTest
public class RsvpServiceImplTest {

    @MockBean
    private RsvpRepository rsvpRepository;

    @Autowired
    private RsvpService rsvpService;

    private Rsvp testRsvp;

    @BeforeEach
    void setUp() {
        testRsvp = new Rsvp();
        testRsvp.setEventId(1L);
        testRsvp.setAttendeeEmail("user@example.com");
        testRsvp.setRsvpStatus("Going");
    }

    @Test
    void getAll_shouldReturnAllRsvps() {
        when(rsvpRepository.findAll()).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getAll();

        assertEquals(1, result.size());
        assertEquals("user@example.com", result.get(0).getAttendeeEmail());
        verify(rsvpRepository).findAll();
    }

    @Test
    void getRsvpsByEventId_shouldReturnEventRsvps() {
        when(rsvpRepository.findByEventId(1L)).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getRsvpsByEventId(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getEventId());
        verify(rsvpRepository).findByEventId(1L);
    }

    @Test
    void saveRsvp_shouldReturnSavedRsvp() {
        when(rsvpRepository.saveRsvp(testRsvp)).thenReturn(testRsvp);

        Rsvp result = rsvpService.saveRsvp(testRsvp);

        assertNotNull(result);
        assertEquals("Going", result.getRsvpStatus());
        verify(rsvpRepository).saveRsvp(testRsvp);
    }

    @Test
    void updateRsvp_shouldReturnUpdatedRsvp() {
        testRsvp.setRsvpStatus("Interested");
        when(rsvpRepository.updateRsvp(testRsvp)).thenReturn(testRsvp);

        Rsvp result = rsvpService.updateRsvp(testRsvp);

        assertEquals("Interested", result.getRsvpStatus());
        verify(rsvpRepository).updateRsvp(testRsvp);
    }

    @Test
    void getByFilters_shouldReturnFilteredRsvps() {
        when(rsvpRepository.findByFilters("user", "Going")).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByFilters("user", "Going");

        assertEquals(1, result.size());
        assertEquals("user@example.com", result.get(0).getAttendeeEmail());
        verify(rsvpRepository).findByFilters("user", "Going");
    }

    @Test
    void hasUserRsvped_shouldReturnTrue_whenExists() {
        when(rsvpRepository.existsRsvp(1L, "user@example.com")).thenReturn(true);

        boolean result = rsvpService.hasUserRsvped(1L, "user@example.com");

        assertTrue(result);
        verify(rsvpRepository).existsRsvp(1L, "user@example.com");
    }

    @Test
    void hasUserRsvped_shouldReturnFalse_whenNotExists() {
        when(rsvpRepository.existsRsvp(1L, "user@example.com")).thenReturn(false);

        boolean result = rsvpService.hasUserRsvped(1L, "user@example.com");

        assertFalse(result);
        verify(rsvpRepository).existsRsvp(1L, "user@example.com");
    }

    @Test
    void cancelRsvp_shouldCallRepositoryDelete() {
        doNothing().when(rsvpRepository).deleteRsvp(1L, "user@example.com");

        rsvpService.cancelRsvp(1L, "user@example.com");

        verify(rsvpRepository).deleteRsvp(1L, "user@example.com");
    }

    @Test
    void getRsvpByEventAndEmail_shouldReturnRsvp() {
        when(rsvpRepository.findByEventAndEmail(1L, "user@example.com")).thenReturn(testRsvp);

        Rsvp result = rsvpService.getRsvpByEventAndEmail(1L, "user@example.com");

        assertEquals("user@example.com", result.getAttendeeEmail());
        verify(rsvpRepository).findByEventAndEmail(1L, "user@example.com");
    }

    @Test
    void findByEventId_shouldReturnRsvps() {
        when(rsvpRepository.findByEventId(1L)).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.findByEventId(1L);

        assertEquals(1, result.size());
        verify(rsvpRepository).findByEventId(1L);
    }

    @Test
    void getByOrganiser_shouldReturnOrganiserRsvps() {
        when(rsvpRepository.findByOrganiser("admin")).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByOrganiser("admin");

        assertEquals(1, result.size());
        verify(rsvpRepository).findByOrganiser("admin");
    }

    @Test
    void getByOrganiserAndFilters_shouldReturnFilteredRsvps() {
        when(rsvpRepository.findByOrganiserAndFilters("admin", "user", "Going"))
                .thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByOrganiserAndFilters("admin", "user", "Going");

        assertEquals(1, result.size());
        assertEquals("Going", result.get(0).getRsvpStatus());
        verify(rsvpRepository).findByOrganiserAndFilters("admin", "user", "Going");
    }

    @Test
    void getRsvpsForUser_shouldReturnEvents() {
        Event event1 = new Event();
        event1.setId(1L);
        event1.setTitle("Test Event 1");

        Event event2 = new Event();
        event2.setId(2L);
        event2.setTitle("Test Event 2");

        List<Event> mockEvents = Arrays.asList(event1, event2);

        when(rsvpRepository.findByUserEmail("user@example.com")).thenReturn(mockEvents);

        List<Event> result = rsvpService.getRsvpsForUser("user@example.com");

        assertEquals(2, result.size());
        assertEquals("Test Event 1", result.get(0).getTitle());
        assertEquals("Test Event 2", result.get(1).getTitle());

        verify(rsvpRepository).findByUserEmail("user@example.com");
    }

}
