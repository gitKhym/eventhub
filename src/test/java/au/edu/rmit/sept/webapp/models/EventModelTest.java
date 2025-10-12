package au.edu.rmit.sept.webapp.models;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class EventModelTest {

    private Event event;
    private LocalDateTime testDate;

    @BeforeEach
    void setUp() {
        event = new Event();
        testDate = LocalDateTime.of(2024, 12, 25, 14, 30);
    }

    // Acceptance Criteria: Event should have empty fields for all variables
    // (title, description, date/time, location, category)
    @Test
    void newEvent_shouldHaveEmptyFields() {
        Event newEvent = new Event();

        assertNull(newEvent.getId());
        assertNull(newEvent.getTitle());
        assertNull(newEvent.getDescription());
        assertNull(newEvent.getClub());
        assertNull(newEvent.getLocation());
        assertNull(newEvent.getCategory());
        assertNull(newEvent.getDate());
        assertNull(newEvent.getCreatedBy());
        assertFalse(newEvent.getPublished());
    }

    // Acceptance Criteria: Event should contain all mandatory fields (title,
    // description, date/time, location, category)
    @Test
    void event_shouldStoreMandatoryFields() {
        event.setTitle("Spring Festival");
        event.setDescription("Annual spring celebration");
        event.setDate(testDate);
        event.setLocation("RMIT Building 80");
        event.setCategory("Cultural");

        assertEquals("Spring Festival", event.getTitle());
        assertEquals("Annual spring celebration", event.getDescription());
        assertEquals(testDate, event.getDate());
        assertEquals("RMIT Building 80", event.getLocation());
        assertEquals("Cultural", event.getCategory());
    }

    // Acceptance Criteria: Event should support publish functionality
    @Test
    void event_shouldSupportPublishCheckbox() {
        assertFalse(event.getPublished()); // Default unpublished

        event.setPublished(true);
        assertTrue(event.getPublished());

        event.setPublished(false);
        assertFalse(event.getPublished());
    }

    @Test
    void event_shouldStoreCreatorInformation() {
        String creator = "testuser@example.com";
        event.setCreatedBy(creator);

        assertEquals(creator, event.getCreatedBy());
    }

    @Test
    void event_shouldStoreClubInformation() {
        String club = "Computer Science Club";
        event.setClub(club);

        assertEquals(club, event.getClub());
    }

    @Test
    void event_shouldStoreIdCorrectly() {
        Long eventId = 123L;
        event.setId(eventId);

        assertEquals(eventId, event.getId());
    }

    @Test
    void event_constructorWithParameters_shouldSetValues() {
        Event eventWithParams = new Event(1L, "Test Event", "Test Description");

        assertEquals(1L, eventWithParams.getId());
        assertEquals("Test Event", eventWithParams.getTitle());
        assertEquals("Test Description", eventWithParams.getDescription());
    }

    @Test
    void event_shouldStoreTags() {
        Set<Tag> tags = new HashSet<>();
        tags.add(new Tag("tag1"));
        tags.add(new Tag("tag2"));
        event.setTags(tags);

        assertEquals(2, event.getTags().size());
        assertTrue(event.getTags().contains(new Tag("tag1")));
    }
}