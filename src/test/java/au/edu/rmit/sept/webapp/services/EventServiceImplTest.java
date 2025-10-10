package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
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
import au.edu.rmit.sept.webapp.models.RecommendedEvents;
import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.EventRepository;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.repositories.UserRepository;

@SpringBootTest
public class EventServiceImplTest {

    @MockBean
    private EventRepository eventRepository;

    @MockBean
    private RsvpRepository rsvpRepository;

    @MockBean
    private UserRepository userRepository;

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
        when(eventRepository.saveEvent(testEvent)).thenReturn(testEvent);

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

        when(eventRepository.updateEvent(updatedEvent)).thenReturn(updatedEvent);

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

    // Acceptance Criteria: Should delegate to repository when searching
    @Test
    void searchEvents_shouldReturnResultsFromRepository() {
        Event e = createTestEvent("Music Fest", "desc", "Club", "Social", "Hall",
                testDate, true, "user1");
        when(eventRepository.searchEvents("music", null, null)).thenReturn(List.of(e));

        List<Event> results = eventService.searchEvents("music", null, null);

        assertEquals(1, results.size());
        assertEquals("Music Fest", results.get(0).getTitle());
        verify(eventRepository).searchEvents("music", null, null);
    }

    // Acceptance Criteria: Should return empty list when no events match
    @Test
    void searchEvents_shouldReturnEmptyList_whenNoMatch() {
        when(eventRepository.searchEvents("unknown", null, null)).thenReturn(List.of());

        List<Event> results = eventService.searchEvents("unknown", null, null);

        assertTrue(results.isEmpty());
        verify(eventRepository).searchEvents("unknown", null, null);
    }

    // Acceptance Criteria: Should apply category and date filters
    @Test
    void searchEvents_shouldApplyCategoryAndDateFilters() {
        Event e = createTestEvent("Tech Workshop", "desc", "Tech Club", "Academic",
                "Lab", testDate, true, "user1");
        when(eventRepository.searchEvents(null, "Academic", testDate.toLocalDate()))
                .thenReturn(List.of(e));

        List<Event> results = eventService.searchEvents(null, "Academic", testDate.toLocalDate());

        assertEquals(1, results.size());
        assertEquals("Tech Workshop", results.get(0).getTitle());
        verify(eventRepository).searchEvents(null, "Academic", testDate.toLocalDate());
    }

    @Test
    void getRecommendedEvents_shouldReturnEmptyList_whenUserNotFound() {
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        RecommendedEvents result = eventService.getRecommendedEvents("nonexistent");

        assertTrue(result.getRecommendedEvents().isEmpty());
        assertTrue(result.getCategoryCounts().isEmpty());
        verify(userRepository).findByUsername("nonexistent");
    }

    @Test
    void getRecommendedEvents_shouldReturnEmptyList_whenNoRsvps() {
        User user = new User("testuser", "test@test.com", "password", Role.USER);
        when(userRepository.findByUsername("testuser")).thenReturn(user);
        when(rsvpRepository.findByUserEmail(user.getEmail())).thenReturn(List.of());

        RecommendedEvents result = eventService.getRecommendedEvents("testuser");

        assertTrue(result.getRecommendedEvents().isEmpty());
        assertTrue(result.getCategoryCounts().isEmpty());
        verify(userRepository).findByUsername("testuser");
        verify(rsvpRepository).findByUserEmail(user.getEmail());
    }

    @Test
    void getRecommendedEvents_shouldReturnRecommendedEvents_whenRsvpsExist() {
        User user = new User("testuser", "test@test.com", "password", Role.USER);
        Event rsvpdEvent = createTestEvent("RSVPd Event", "desc", "Club", "Music", "Hall",
                testDate, true, "user1");
        Event recommendedEvent = createTestEvent("Recommended Event", "desc", "Club", "Music", "Hall",
                testDate.plusDays(1), true, "user1");

        when(userRepository.findByUsername("testuser")).thenReturn(user);
        when(rsvpRepository.findByUserEmail(user.getEmail())).thenReturn(List.of(rsvpdEvent));
        when(eventRepository.findByCategory("Music")).thenReturn(List.of(rsvpdEvent, recommendedEvent));

        RecommendedEvents result = eventService.getRecommendedEvents("testuser");

        assertEquals(1, result.getRecommendedEvents().size());
        assertEquals("Recommended Event", result.getRecommendedEvents().get(0).getTitle());
        assertEquals(1, result.getCategoryCounts().size());
        assertEquals(1L, result.getCategoryCounts().get("Music"));
        verify(userRepository).findByUsername("testuser");
        verify(rsvpRepository).findByUserEmail(user.getEmail());
        verify(eventRepository).findByCategory("Music");
    }

    // Acceptance Criteria: Should return events created by specific user
    @Test
    void getEventsByCreator_shouldReturnCreatorEvents() {
        Event event1 = createTestEvent("Event 1", "desc", "Club", "Academic", "Location",
                testDate, true, "testcreator");
        Event event2 = createTestEvent("Event 2", "desc", "Club", "Social", "Location",
                testDate.plusDays(1), true, "testcreator");
        List<Event> expectedEvents = Arrays.asList(event1, event2);

        when(eventRepository.findByCreator("testcreator")).thenReturn(expectedEvents);

        List<Event> result = eventService.getEventsByCreator("testcreator");

        assertEquals(2, result.size());
        assertEquals("Event 1", result.get(0).getTitle());
        assertEquals("Event 2", result.get(1).getTitle());
        verify(eventRepository).findByCreator("testcreator");
    }

    // Acceptance Criteria: Should return empty list when creator has no events
    @Test
    void getEventsByCreator_shouldReturnEmptyList_whenCreatorHasNoEvents() {
        when(eventRepository.findByCreator("newcreator")).thenReturn(Arrays.asList());

        List<Event> result = eventService.getEventsByCreator("newcreator");

        assertTrue(result.isEmpty());
        verify(eventRepository).findByCreator("newcreator");
    }

    // Acceptance Criteria: Admin should be able to delete event with reason
    @Test
    void deleteEventAsAdmin_shouldReturnTrue_whenSuccessful() {
        when(eventRepository.deleteEventAsAdmin(1L, "admin", "Violates policy")).thenReturn(true);

        boolean result = eventService.deleteEventAsAdmin(1L, "admin", "Violates policy");

        assertTrue(result);
        verify(eventRepository).deleteEventAsAdmin(1L, "admin", "Violates policy");
    }

    // Acceptance Criteria: Should return false when admin deletion fails
    @Test
    void deleteEventAsAdmin_shouldReturnFalse_whenUnsuccessful() {
        when(eventRepository.deleteEventAsAdmin(999L, "admin", "Reason")).thenReturn(false);

        boolean result = eventService.deleteEventAsAdmin(999L, "admin", "Reason");

        assertFalse(result);
        verify(eventRepository).deleteEventAsAdmin(999L, "admin", "Reason");
    }

    // Acceptance Criteria: Should return all events including admin deleted ones
    @Test
    void getAllEventsIncludingAdminDeleted_shouldReturnAllEvents() {
        Event activeEvent = createTestEvent("Active Event", "desc", "Club", "Academic",
                "Location", testDate, true, "user1");
        Event deletedEvent = createTestEvent("Deleted Event", "desc", "Club", "Social",
                "Location", testDate, true, "user2");
        List<Event> expectedEvents = Arrays.asList(activeEvent, deletedEvent);

        when(eventRepository.findAllIncludingAdminDeleted()).thenReturn(expectedEvents);

        List<Event> result = eventService.getAllEventsIncludingAdminDeleted();

        assertEquals(2, result.size());
        assertEquals("Active Event", result.get(0).getTitle());
        assertEquals("Deleted Event", result.get(1).getTitle());
        verify(eventRepository).findAllIncludingAdminDeleted();
    }

    // Acceptance Criteria: Should return empty list when no events exist
    @Test
    void getAllEventsIncludingAdminDeleted_shouldReturnEmptyList_whenNoEvents() {
        when(eventRepository.findAllIncludingAdminDeleted()).thenReturn(Arrays.asList());

        List<Event> result = eventService.getAllEventsIncludingAdminDeleted();

        assertTrue(result.isEmpty());
        verify(eventRepository).findAllIncludingAdminDeleted();
    }

    // Acceptance Criteria: Admin should be able to delete event without reason
    @Test
    void deleteEventAsAdmin_shouldReturnTrue_whenNoReasonProvided() {
        when(eventRepository.deleteEventAsAdmin(1L, "admin", null)).thenReturn(true);

        boolean result = eventService.deleteEventAsAdmin(1L, "admin", null);

        assertTrue(result);
        verify(eventRepository).deleteEventAsAdmin(1L, "admin", null);
    }
}