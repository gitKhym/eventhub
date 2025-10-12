package au.edu.rmit.sept.webapp.models;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class EventModelTest {

    private Event event;
    private AttendeeRow attendee;
    private LocalDateTime testDate;
    private EventImage image;
    private LocalDateTime uploadedTime;

        @BeforeEach
        void setUp() {
            event = new Event();
            testDate = LocalDateTime.of(2024, 12, 25, 14, 30);

            attendee = new AttendeeRow(
                    1L,
                    100L,
                    "Tech Conference",
                    "John Doe",
                    "john@example.com",
                    "CONFIRMED",
                    testDate,
                    true,
                    5,
                    3
            ); 

            uploadedTime = LocalDateTime.of(2025, 10, 12, 16, 45);
            image = new EventImage(
                    1L,
                    100L,
                    "poster.png",
                    "/uploads/poster.png",
                    "john@example.com",
                    uploadedTime
            );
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
    void newAttendeeRow_shouldHaveEmptyFields() {
        AttendeeRow newAttendee = new AttendeeRow();
        assertNull(newAttendee.getRsvpId());
        assertNull(newAttendee.getEventId());
        assertNull(newAttendee.getEventTitle());
        assertNull(newAttendee.getAttendeeName());
        assertNull(newAttendee.getAttendeeEmail());
        assertNull(newAttendee.getRsvpStatus());
        assertNull(newAttendee.getRsvpAt());
        assertFalse(newAttendee.isAttended());
        assertEquals(0, newAttendee.getTicketsTotal());
        assertEquals(0, newAttendee.getTicketsCheckedIn());
    }

    @Test
    void attendeeRow_constructor_shouldSetAllFields() {
        assertEquals(1L, attendee.getRsvpId());
        assertEquals(100L, attendee.getEventId());
        assertEquals("Tech Conference", attendee.getEventTitle());
        assertEquals("John Doe", attendee.getAttendeeName());
        assertEquals("john@example.com", attendee.getAttendeeEmail());
        assertEquals("CONFIRMED", attendee.getRsvpStatus());
        assertEquals(testDate, attendee.getRsvpAt());
        assertTrue(attendee.isAttended());
        assertEquals(5, attendee.getTicketsTotal());
        assertEquals(3, attendee.getTicketsCheckedIn());
    }

    @Test
    void attendeeRow_shouldUpdateAllFieldsUsingSetters() {
        LocalDateTime newDate = LocalDateTime.of(2026, 1, 1, 12, 0);

        attendee.setRsvpId(2L);
        attendee.setEventId(200L);
        attendee.setEventTitle("Updated Event");
        attendee.setAttendeeName("Jane Doe");
        attendee.setAttendeeEmail("jane@example.com");
        attendee.setRsvpStatus("PENDING");
        attendee.setRsvpAt(newDate);
        attendee.setAttended(false);
        attendee.setTicketsTotal(10);
        attendee.setTicketsCheckedIn(7);

        assertEquals(2L, attendee.getRsvpId());
        assertEquals(200L, attendee.getEventId());
        assertEquals("Updated Event", attendee.getEventTitle());
        assertEquals("Jane Doe", attendee.getAttendeeName());
        assertEquals("jane@example.com", attendee.getAttendeeEmail());
        assertEquals("PENDING", attendee.getRsvpStatus());
        assertEquals(newDate, attendee.getRsvpAt());
        assertFalse(attendee.isAttended());
        assertEquals(10, attendee.getTicketsTotal());
        assertEquals(7, attendee.getTicketsCheckedIn());
    }

    @Test
    void newEventImage_shouldHaveEmptyFields() {
        EventImage newImage = new EventImage();

        assertNull(newImage.getImageId());
        assertNull(newImage.getEventId());
        assertNull(newImage.getFileName());
        assertNull(newImage.getFilePath());
        assertNull(newImage.getUploadedBy());
        assertNull(newImage.getUploadedAt());
    }

    @Test
    void constructor_shouldSetAllFields() {
        assertEquals(1L, image.getImageId());
        assertEquals(100L, image.getEventId());
        assertEquals("poster.png", image.getFileName());
        assertEquals("/uploads/poster.png", image.getFilePath());
        assertEquals("john@example.com", image.getUploadedBy());
        assertEquals(uploadedTime, image.getUploadedAt());
    }

    @Test
    void settersAndGetters_shouldWorkCorrectly() {
        LocalDateTime newTime = LocalDateTime.of(2026, 1, 5, 10, 15);

        image.setImageId(2L);
        image.setEventId(200L);
        image.setFileName("flyer.jpg");
        image.setFilePath("/assets/flyer.jpg");
        image.setUploadedBy("jane@example.com");
        image.setUploadedAt(newTime);

        assertEquals(2L, image.getImageId());
        assertEquals(200L, image.getEventId());
        assertEquals("flyer.jpg", image.getFileName());
        assertEquals("/assets/flyer.jpg", image.getFilePath());
        assertEquals("jane@example.com", image.getUploadedBy());
        assertEquals(newTime, image.getUploadedAt());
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
