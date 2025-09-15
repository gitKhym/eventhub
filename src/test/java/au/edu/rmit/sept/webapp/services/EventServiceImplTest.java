package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.EventRepository;

@SpringBootTest
public class EventServiceImplTest {

    @MockBean
    private EventRepository eventRepository;

    @Autowired
    private EventService eventService;

    private Event testEvent;
    private LocalDateTime testDate;

    @BeforeEach
    void setUp() {
        testDate = LocalDateTime.of(2024, 12, 25, 14, 30);
        testEvent = createTestEvent("Test Event", "Test description",
                "Test Club", "Academic", "Test Location", testDate, true, "superadmin");
        testEvent.setId(1L);
    }

    // Acceptance Criteria 4: Event should be created successfully
    @Test
    void createEvent_shouldReturnSavedEvent() {
        when(eventRepository.saveEvent(any(Event.class))).thenReturn(testEvent);

        Event result = eventService.createEvent(testEvent);

        assertNotNull(result);
        assertEquals(testEvent.getTitle(), result.getTitle());
        assertEquals(testEvent.getId(), result.getId());
        verify(eventRepository).saveEvent(testEvent);
    }

    @Test
    void getAllEvents_shouldReturnAllEvents() {
        List<Event> expectedEvents = Arrays.asList(testEvent);
        when(eventRepository.findAll()).thenReturn(expectedEvents);

        List<Event> result = eventService.getAllEvents();

        assertEquals(1, result.size());
        assertEquals(testEvent.getTitle(), result.get(0).getTitle());
        verify(eventRepository).findAll();
    }

    @Test
    void getEventById_shouldReturnEvent_whenExists() {
        when(eventRepository.findById(1L)).thenReturn(testEvent);

        Event result = eventService.getEventById(1L);

        assertNotNull(result);
        assertEquals(testEvent.getTitle(), result.getTitle());
        verify(eventRepository).findById(1L);
    }

    @Test
    void getEventById_shouldReturnNull_whenNotExists() {
        when(eventRepository.findById(999L)).thenReturn(null);

        Event result = eventService.getEventById(999L);

        assertNull(result);
        verify(eventRepository).findById(999L);
    }

    // Acceptance Criteria 6: Event details should be updated in the database
    @Test
    void editEvent_shouldReturnUpdatedEvent() {
        Event updatedEvent = createTestEvent("Updated Event", "Updated description",
                "Updated Club", "Workshop", "Updated Location", testDate, true, "superadmin");
        updatedEvent.setId(1L);

        when(eventRepository.updateEvent(any(Event.class))).thenReturn(updatedEvent);

        Event result = eventService.editEvent(updatedEvent);

        assertNotNull(result);
        assertEquals("Updated Event", result.getTitle());
        assertEquals("Updated description", result.getDescription());
        verify(eventRepository).updateEvent(updatedEvent);
    }

    // Acceptance Criteria 7: Event should be deleted from the database
    @Test
    void deleteEvent_shouldReturnTrue_whenSuccessful() {
        when(eventRepository.deleteEvent(1L)).thenReturn(true);

        boolean result = eventService.deleteEvent(1L);

        assertTrue(result);
        verify(eventRepository).deleteEvent(1L);
    }

    @Test
    void deleteEvent_shouldReturnFalse_whenUnsuccessful() {
        when(eventRepository.deleteEvent(1L)).thenReturn(false);

        boolean result = eventService.deleteEvent(1L);

        assertFalse(result);
        verify(eventRepository).deleteEvent(1L);
    }

    @Test
    void getUpcomingEvents_shouldReturnLimitedEvents() {
        List<Event> expectedEvents = Arrays.asList(testEvent);
        when(eventRepository.findUpcomingEvents(5)).thenReturn(expectedEvents);

        List<Event> result = eventService.getUpcomingEvents(5);

        assertEquals(1, result.size());
        assertEquals(testEvent.getTitle(), result.get(0).getTitle());
        verify(eventRepository).findUpcomingEvents(5);
    }

    // Acceptance Criteria 4: User should see all unpublished events
    @Test
    void getUnpublishedEvents_shouldReturnUserUnpublishedEvents() {
        Event unpublishedEvent = createTestEvent("Unpublished Event", "Draft",
                "Test Club", "Academic", "Test Location", testDate, false, "superadmin");
        List<Event> expectedEvents = Arrays.asList(unpublishedEvent);
        when(eventRepository.findUnpublishedEvents("superadmin")).thenReturn(expectedEvents);

        List<Event> result = eventService.getUnpublishedEvents("superadmin");

        assertEquals(1, result.size());
        assertEquals("Unpublished Event", result.get(0).getTitle());
        assertFalse(result.get(0).getPublished());
        verify(eventRepository).findUnpublishedEvents("superadmin");
    }

    // Acceptance Criteria 3: Should handle empty unpublished events list
    @Test
    void getUnpublishedEvents_shouldReturnEmptyList_whenNoUnpublishedEvents() {
        when(eventRepository.findUnpublishedEvents("superadmin")).thenReturn(Arrays.asList());

        List<Event> result = eventService.getUnpublishedEvents("superadmin");

        assertTrue(result.isEmpty());
        verify(eventRepository).findUnpublishedEvents("superadmin");
    }

    private Event createTestEvent(String title, String description, String club,
            String category, String location, LocalDateTime date,
            boolean published, String createdBy) {
        Event event = new Event();
        event.setTitle(title);
        event.setDescription(description);
        event.setClub(club);
        event.setCategory(category);
        event.setLocation(location);
        event.setDate(date);
        event.setPublished(published);
        event.setCreatedBy(createdBy);
        return event;
    }
}