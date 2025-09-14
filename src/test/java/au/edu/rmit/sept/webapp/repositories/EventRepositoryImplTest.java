package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import au.edu.rmit.sept.webapp.models.Event;

@SpringBootTest
public class EventRepositoryImplTest {

        @Autowired
        private Flyway flyway;

        @Autowired
        DataSource dataSource;

        EventRepository eventRepository;

        @BeforeEach
        void setUp() throws Exception {
                flyway.migrate();
                eventRepository = new EventRepositoryImpl(dataSource);

                try (Connection conn = dataSource.getConnection();
                                PreparedStatement stmt = conn.prepareStatement(
                                                "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {

                        stmt.setString(1, "user1");
                        stmt.setString(2, "user1@example.com");
                        stmt.setString(3, "pass1");
                        stmt.setString(4, "USER");
                        stmt.executeUpdate();

                        stmt.setString(1, "user2");
                        stmt.setString(2, "user2@example.com");
                        stmt.setString(3, "pass2");
                        stmt.setString(4, "USER");
                        stmt.executeUpdate();

                        stmt.setString(1, "user");
                        stmt.setString(2, "user@example.com");
                        stmt.setString(3, "pass3");
                        stmt.setString(4, "USER");
                        stmt.executeUpdate();
                }
        }

        @AfterEach
        void tearDown() {
                flyway.clean();
        }

        // Acceptance Criteria 6: Event should be written to the database
        @Test
        void saveEvent_shouldReturnGeneratedId() {
                Event event = createTestEvent("Spring Festival", "Annual spring celebration",
                                "Computer Club", "Cultural", "RMIT Building 80",
                                LocalDateTime.now().plusDays(7), true, "superadmin");

                Event saved = eventRepository.saveEvent(event);

                assertNotNull(saved.getId());
                assertTrue(saved.getId() > 0);
        }

        // Acceptance Criteria 6: Event details should be updated in the database
        @Test
        void updateEvent_shouldUpdateEventInDatabase() {
                Event event = createTestEvent("Original Title", "Original description",
                                "Original Club", "Academic", "Original Location",
                                LocalDateTime.now().plusDays(5), true, "superadmin");
                Event saved = eventRepository.saveEvent(event);

                saved.setTitle("Updated Title");
                saved.setDescription("Updated description");
                saved.setLocation("Updated Location");

                Event updated = eventRepository.updateEvent(saved);

                assertEquals("Updated Title", updated.getTitle());
                assertEquals("Updated description", updated.getDescription());
                assertEquals("Updated Location", updated.getLocation());
        }

        // Acceptance Criteria 7: Event should be deleted from the database
        @Test
        void deleteEvent_shouldRemoveEventFromDatabase() {
                Event event = createTestEvent("Event to Delete", "This will be deleted",
                                "Test Club", "Social", "Test Location",
                                LocalDateTime.now().plusDays(3), true, "superadmin");
                Event saved = eventRepository.saveEvent(event);

                boolean deleted = eventRepository.deleteEvent(saved.getId());

                assertTrue(deleted);
                assertNull(eventRepository.findById(saved.getId()));
        }

        @Test
        void findById_shouldReturnNull_whenEventNotExists() {
                Event event = eventRepository.findById(999L);
                assertNull(event);
        }

        @Test
        void findById_shouldReturnEvent_whenEventExists() {
                Event event = createTestEvent("Test Event", "Test description",
                                "Test Club", "Workshop", "Test Location",
                                LocalDateTime.now().plusDays(2), true, "superadmin");
                Event saved = eventRepository.saveEvent(event);

                Event found = eventRepository.findById(saved.getId());

                assertNotNull(found);
                assertEquals("Test Event", found.getTitle());
                assertEquals("Test description", found.getDescription());
        }

        // Acceptance Criteria 2: Event should be created and visible to other users
        // (published events)
        @Test
        void findAll_shouldReturnOnlyPublishedEvents() {
                eventRepository.saveEvent(createTestEvent("Published Event", "Published",
                                "Club A", "Academic", "Location A", LocalDateTime.now().plusDays(1), true, "user1"));
                eventRepository.saveEvent(createTestEvent("Unpublished Event", "Unpublished",
                                "Club B", "Social", "Location B", LocalDateTime.now().plusDays(2), false, "user2"));

                List<Event> events = eventRepository.findAll();

                assertEquals(1, events.size());
                assertEquals("Published Event", events.get(0).getTitle());
        }

        // Acceptance Criteria 4: User should see all unpublished events
        @Test
        void findUnpublishedEvents_shouldReturnUnpublishedEventsForUser() {
                eventRepository.saveEvent(createTestEvent("User1 Unpublished", "Draft",
                                "Club", "Academic", "Location", LocalDateTime.now().plusDays(1), false, "user1"));
                eventRepository.saveEvent(createTestEvent("User1 Published", "Published",
                                "Club", "Academic", "Location", LocalDateTime.now().plusDays(2), true, "user1"));
                eventRepository.saveEvent(createTestEvent("User2 Unpublished", "Draft",
                                "Club", "Academic", "Location", LocalDateTime.now().plusDays(3), false, "user2"));

                List<Event> unpublished = eventRepository.findUnpublishedEvents("user1");

                assertEquals(1, unpublished.size());
                assertEquals("User1 Unpublished", unpublished.get(0).getTitle());
                assertFalse(unpublished.get(0).getPublished());
        }

        // Acceptance Criteria 3: Should show message when no unpublished events
        @Test
        void findUnpublishedEvents_shouldReturnEmptyList_whenNoUnpublishedEvents() {
                eventRepository.saveEvent(createTestEvent("Published Event", "Published",
                                "Club", "Academic", "Location", LocalDateTime.now().plusDays(1), true, "user1"));

                List<Event> unpublished = eventRepository.findUnpublishedEvents("user1");

                assertTrue(unpublished.isEmpty());
        }

        @Test
        void findUnpublishedEvents_shouldReturnEmptyList_whenUsernameIsNull() {
                List<Event> unpublished = eventRepository.findUnpublishedEvents(null);
                assertTrue(unpublished.isEmpty());
        }

        @Test
        void constructor_shouldInitializeWithDataSource() {
                EventRepository repository = new EventRepositoryImpl(dataSource);
                assertNotNull(repository);
        }

        @Test
        void findById_shouldHandleNullParameter() {
                Event result = eventRepository.findById(null);
                assertNull(result);
        }

        @Test
        void findUnpublishedEvents_shouldReturnEmptyList_whenUsernameIsEmpty() {
                List<Event> unpublished = eventRepository.findUnpublishedEvents("");
                assertTrue(unpublished.isEmpty());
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