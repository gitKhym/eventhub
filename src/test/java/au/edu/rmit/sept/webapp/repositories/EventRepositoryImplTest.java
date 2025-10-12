package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;

@SpringBootTest
@Transactional
public class EventRepositoryImplTest {

        @Autowired
        private Flyway flyway;

        @Autowired
        DataSource dataSource;

        EventRepository eventRepository;
        FeedbackRepository feedbackRepository;
        RsvpRepository rsvpRepository;

        @BeforeEach
        void setUp() throws Exception {
                flyway.migrate();
                eventRepository = new EventRepositoryImpl(dataSource);
                feedbackRepository = new FeedbackRepositoryImpl(dataSource);
                rsvpRepository = new RsvpRepositoryImpl(dataSource);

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

        // Tests for findUnpublishedEvents SQLException
        @Test
        void findUnpublishedEvents_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
                // Create a mock DataSource that throws SQLException
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.findUnpublishedEvents("testuser");
                        });

                        assertTrue(exception.getMessage().contains("Error fetching unpublished events for: testuser"));
                        assertTrue(exception.getCause() instanceof SQLException);
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        // Tests for findAll() SQLException handling
        @Test
        void findAll_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.findAll();
                        });

                        assertEquals("Error fetching all events", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                        assertEquals("Database connection failed", exception.getCause().getMessage());
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void findAll_shouldThrowRuntimeException_whenSQLExceptionOnPrepareStatement() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findAll();
                });

                assertEquals("Error fetching all events", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement", exception.getCause().getMessage());
        }

        @Test
        void findAll_shouldThrowRuntimeException_whenSQLExceptionOnExecuteQuery() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
                when(mockStatement.executeQuery()).thenThrow(new SQLException("Query execution failed"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findAll();
                });

                assertEquals("Error fetching all events", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Query execution failed", exception.getCause().getMessage());
        }

        // Tests for findById() SQLException handling
        @Test
        void findById_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.findById(1L);
                        });

                        assertEquals("Error finding event with id 1", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                        assertEquals("Database connection failed", exception.getCause().getMessage());
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void findById_shouldThrowRuntimeException_whenSQLExceptionOnPrepareStatement() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findById(1L);
                });

                assertEquals("Error finding event with id 1", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement", exception.getCause().getMessage());
        }

        @Test
        void findById_shouldThrowRuntimeException_whenSQLExceptionOnSetParameter() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
                doThrow(new SQLException("Failed to set parameter")).when(mockStatement).setLong(1, 1L);

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findById(1L);
                });

                assertEquals("Error finding event with id 1", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to set parameter", exception.getCause().getMessage());
        }

        @Test
        void findById_shouldThrowRuntimeException_whenSQLExceptionOnExecuteQuery() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
                when(mockStatement.executeQuery()).thenThrow(new SQLException("Query execution failed"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findById(1L);
                });

                assertEquals("Error finding event with id 1", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Query execution failed", exception.getCause().getMessage());
        }

        @Test
        void findById_shouldThrowRuntimeException_whenSQLExceptionOnResultSetNext() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                ResultSet mockResultSet = mock(ResultSet.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
                when(mockStatement.executeQuery()).thenReturn(mockResultSet);
                when(mockResultSet.next()).thenThrow(new SQLException("ResultSet navigation failed"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findById(1L);
                });

                assertEquals("Error finding event with id 1", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("ResultSet navigation failed", exception.getCause().getMessage());
        }

        // Tests for deleteEvent - both exceptions
        @Test
        void deleteEvent_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.deleteEvent(1L);
                        });

                        assertEquals("Error deleting event and associated data", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void deleteEvent_shouldThrowSQLException_whenNoRowsDeleted() throws Exception {

                Event event = createTestEvent("Event to Delete", "Description",
                                "Club", "Academic", "Location",
                                LocalDateTime.now().plusDays(1), true, "superadmin");

                Event saved = eventRepository.saveEvent(event);
                assertNotNull(saved);
                assertNotNull(saved.getId());

                boolean deleted = eventRepository.deleteEvent(saved.getId());
                assertTrue(deleted);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> eventRepository.deleteEvent(saved.getId()));
        assertEquals("Error deleting event and associated data", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertTrue(exception.getCause().getMessage().contains("Failed to delete event: " + saved.getId()));
        }

        // Tests for updateEvent - both exceptions
        @Test
        void updateEvent_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                Event event = createTestEvent("Test", "Description", "Club", "Academic",
                                "Location", LocalDateTime.now().plusDays(1), true, "testuser");
                event.setId(1L);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.updateEvent(event);
                        });

                        assertEquals("Error getting connection for updating event", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void updateEvent_shouldThrowSQLException_whenNoRowsUpdated() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location",
                                LocalDateTime.now().plusDays(1), true, "testuser");
                event.setId(999L); // Non-existent ID

                // Try to update non-existent event - should throw RuntimeException wrapping
                // SQLException
                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        eventRepository.updateEvent(event);
                });

                assertEquals("Error updating event", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertTrue(exception.getCause().getMessage().contains("Failed to update event: " + event.toString()));
        }

        // Tests for saveEvent - both exceptions
        @Test
        void saveEvent_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                Event event = createTestEvent("Test", "Description", "Club", "Academic",
                                "Location", LocalDateTime.now().plusDays(1), true, "testuser");

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.saveEvent(event);
                        });

                        assertEquals("Error getting connection for saving event", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void saveEvent_shouldThrowSQLException_whenInsertFails() throws Exception {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                Event event = createTestEvent("Test", "Description", "Club", "Academic",
                                "Location", LocalDateTime.now().plusDays(1), true, "testuser");

                try {
                        when(mockDataSource.getConnection()).thenReturn(mockConnection);
                        when(mockConnection.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS)))
                                        .thenReturn(mockStatement);
                        when(mockStatement.executeUpdate()).thenReturn(0); // Simulate no rows inserted

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.saveEvent(event);
                        });

                        assertEquals("Error saving event", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                        assertTrue(exception.getCause().getMessage()
                                        .contains("Failed to create event: " + event.toString()));
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void deleteEvent_withNoFeedbackOrRsvps_shouldSucceedCleanly() {
                Event event = createTestEvent("No Data", "No feedback or RSVPs", "Test Club", "Social", "Test Location",
                                LocalDateTime.now().plusDays(3), true, "superadmin");
                Event savedEvent = eventRepository.saveEvent(event);

                assertTrue(feedbackRepository.findByOrganiser("superadmin").stream()
                                .noneMatch(f -> f.getEventID().equals(savedEvent.getId())));
                assertTrue(rsvpRepository.findByEventId(savedEvent.getId()).isEmpty());

                boolean deleted = eventRepository.deleteEvent(savedEvent.getId());
                assertTrue(deleted);
                assertNull(eventRepository.findById(savedEvent.getId()));
        }

        @Test
        void deleteEvent_withRsvpsOnly_shouldDeleteRsvps() {
                Event event = createTestEvent("RSVP Only", "No feedback", "Test Club", "Social", "Test Location",
                                LocalDateTime.now().plusDays(3), true, "superadmin");
                Event savedEvent = eventRepository.saveEvent(event);

                Rsvp rsvp1 = createTestRsvp(savedEvent.getId(), "user1", "user1@example.com");
                Rsvp rsvp2 = createTestRsvp(savedEvent.getId(), "user2", "user2@example.com");
                rsvpRepository.saveRsvp(rsvp1);
                rsvpRepository.saveRsvp(rsvp2);

                assertEquals(2, rsvpRepository.findByEventId(savedEvent.getId()).size());
                assertTrue(feedbackRepository.findByOrganiser("superadmin").stream()
                                .noneMatch(f -> f.getEventID().equals(savedEvent.getId())));

                boolean deleted = eventRepository.deleteEvent(savedEvent.getId());
                assertTrue(deleted);
                assertNull(eventRepository.findById(savedEvent.getId()));
                assertTrue(rsvpRepository.findByEventId(savedEvent.getId()).isEmpty());
        }

        @Test
        void deleteEvent_withFeedbackAndRsvps_shouldCascadeDeleteAll() {
                Event event = createTestEvent("Full Cascade", "Has feedback and RSVPs", "Test Club", "Social",
                                "Test Location",
                                LocalDateTime.now().plusDays(3), true, "superadmin");
                Event savedEvent = eventRepository.saveEvent(event);

                Feedback feedback = createTestFeedback(savedEvent.getId(), "user@example.com", "Loved it!");
                feedbackRepository.createAndSaveEventFeedback(feedback);

                Rsvp rsvp = createTestRsvp(savedEvent.getId(), "user", "user@example.com");
                rsvpRepository.saveRsvp(rsvp);

                assertFalse(feedbackRepository.findByOrganiser("superadmin").stream()
                                .noneMatch(f -> f.getEventID().equals(savedEvent.getId())));
                assertFalse(rsvpRepository.findByEventId(savedEvent.getId()).isEmpty());

                boolean deleted = eventRepository.deleteEvent(savedEvent.getId());
                assertTrue(deleted);
                assertNull(eventRepository.findById(savedEvent.getId()));
                assertTrue(feedbackRepository.findByOrganiser("superadmin").stream()
                                .noneMatch(f -> f.getEventID().equals(savedEvent.getId())));
                assertTrue(rsvpRepository.findByEventId(savedEvent.getId()).isEmpty());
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

        @Test
        void searchEvents_shouldReturnMatchingEventByKeyword() {
                Event event = createTestEvent("Music Fest", "Annual concert", "Music Club",
                                "Social", "Hall", LocalDateTime.now().plusDays(5), true, "user1");
                eventRepository.saveEvent(event);

                List<Event> results = eventRepository.searchEvents("music", null, null);

                assertEquals(1, results.size());
                assertEquals("Music Fest", results.get(0).getTitle());
        }

        @Test
        void searchEvents_shouldBeCaseInsensitive() {
                Event event = createTestEvent("MUSIC FEST", "Uppercase title", "Club",
                                "Social", "Hall", LocalDateTime.now().plusDays(5), true, "user1");
                eventRepository.saveEvent(event);

                List<Event> results = eventRepository.searchEvents("music", null, null);

                assertEquals(1, results.size());
                assertEquals("MUSIC FEST", results.get(0).getTitle());
        }

        @Test
        void searchEvents_shouldFilterByCategory() {
                Event academic = createTestEvent("Lecture", "Talk", "Science Club",
                                "Academic", "Room A", LocalDateTime.now().plusDays(2), true, "user1");
                Event social = createTestEvent("Party", "Fun night", "Music Club",
                                "Social", "Hall", LocalDateTime.now().plusDays(2), true, "user1");
                eventRepository.saveEvent(academic);
                eventRepository.saveEvent(social);

                List<Event> results = eventRepository.searchEvents(null, "Academic", null);

                assertEquals(1, results.size());
                assertEquals("Lecture", results.get(0).getTitle());
        }

        @Test
        void searchEvents_shouldFilterByDate() {
                LocalDateTime date1 = LocalDateTime.of(2026, 12, 25, 14, 30);
                LocalDateTime date2 = LocalDateTime.of(2026, 12, 26, 14, 30);

                Event e1 = createTestEvent("Christmas", "Xmas Party", "Club",
                                "Social", "Hall", date1, true, "user1");
                Event e2 = createTestEvent("Boxing Day", "Shopping", "Club",
                                "Social", "Mall", date2, true, "user1");
                eventRepository.saveEvent(e1);
                eventRepository.saveEvent(e2);

                List<Event> results = eventRepository.searchEvents(null, null, date1.toLocalDate());

                assertEquals(1, results.size());
                assertEquals("Christmas", results.get(0).getTitle());
        }

        @Test
        void searchEvents_shouldFilterByCategoryAndDateTogether() {
                LocalDateTime date = LocalDateTime.of(2026, 12, 25, 14, 30);

                Event academic = createTestEvent("Tech Workshop", "Learn", "Tech Club",
                                "Academic", "Lab", date, true, "user1");
                Event social = createTestEvent("Christmas Party", "Celebrate", "Club",
                                "Social", "Hall", date, true, "user1");
                eventRepository.saveEvent(academic);
                eventRepository.saveEvent(social);

                List<Event> results = eventRepository.searchEvents(null, "Academic", date.toLocalDate());

                assertEquals(1, results.size());
                assertEquals("Tech Workshop", results.get(0).getTitle());
        }

        @Test
        void searchEvents_shouldReturnEmptyList_whenNoMatch() {
                Event event = createTestEvent("General Meeting", "Weekly sync", "Club",
                                "Academic", "Room", LocalDateTime.now().plusDays(1), true, "user1");
                eventRepository.saveEvent(event);

                List<Event> results = eventRepository.searchEvents("nonexistent", "Sports",
                                LocalDate.now().plusDays(10));

                assertTrue(results.isEmpty());
        }

        @Test
        void searchEvents_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws Exception {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.searchEvents("music", null, null);
                });

                assertEquals("Error searching events", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
        }

        // Acceptance Criteria: Admin should be able to mark event as deleted with
        // reason
        @Test
        void deleteEventAsAdmin_shouldMarkEventAsDeleted_whenSuccessful() throws Exception {
                // Create admin user first
                try (Connection conn = dataSource.getConnection();
                                PreparedStatement stmt = conn.prepareStatement(
                                                "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {
                        stmt.setString(1, "admin");
                        stmt.setString(2, "admin@example.com");
                        stmt.setString(3, "adminpass");
                        stmt.setString(4, "ADMIN");
                        stmt.executeUpdate();
                }

                Event event = createTestEvent("Event to Admin Delete", "Description",
                                "Test Club", "Academic", "Test Location",
                                LocalDateTime.now().plusDays(5), true, "user1");
                Event saved = eventRepository.saveEvent(event);

                boolean result = eventRepository.deleteEventAsAdmin(saved.getId(), "admin", "Violates policy");

                assertTrue(result);
                // Event should still exist but marked as deleted
                Event found = eventRepository.findByIdIncludingDeleted(saved.getId());
                assertNotNull(found);
                assertTrue(found.getDeleted());
                assertEquals("admin", found.getDeletedBy());
                assertEquals("Violates policy", found.getDeletionReason());
        }

        // Acceptance Criteria: Admin should be able to delete event without providing
        // reason
        @Test
        void deleteEventAsAdmin_shouldMarkEventAsDeleted_whenNoReasonProvided() throws Exception {
                // Create admin user first
                try (Connection conn = dataSource.getConnection();
                                PreparedStatement stmt = conn.prepareStatement(
                                                "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {
                        stmt.setString(1, "admin");
                        stmt.setString(2, "admin@example.com");
                        stmt.setString(3, "adminpass");
                        stmt.setString(4, "ADMIN");
                        stmt.executeUpdate();
                }

                Event event = createTestEvent("Event to Admin Delete", "Description",
                                "Test Club", "Academic", "Test Location",
                                LocalDateTime.now().plusDays(5), true, "user1");
                Event saved = eventRepository.saveEvent(event);

                boolean result = eventRepository.deleteEventAsAdmin(saved.getId(), "admin", null);

                assertTrue(result);
                Event found = eventRepository.findByIdIncludingDeleted(saved.getId());
                assertNotNull(found);
                assertTrue(found.getDeleted());
                assertEquals("admin", found.getDeletedBy());
                assertNull(found.getDeletionReason());
        }

        // Acceptance Criteria: Should return false when event does not exist
        @Test
        void deleteEventAsAdmin_shouldReturnFalse_whenEventNotExists() throws Exception {
                // Create admin user first
                try (Connection conn = dataSource.getConnection();
                                PreparedStatement stmt = conn.prepareStatement(
                                                "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {
                        stmt.setString(1, "admin");
                        stmt.setString(2, "admin@example.com");
                        stmt.setString(3, "adminpass");
                        stmt.setString(4, "ADMIN");
                        stmt.executeUpdate();
                }

                boolean result = eventRepository.deleteEventAsAdmin(999L, "admin", "Reason");

                assertFalse(result);
        }

        // Acceptance Criteria: Should throw RuntimeException when SQLException occurs
        @Test
        void deleteEventAsAdmin_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.deleteEventAsAdmin(1L, "admin", "Reason");
                        });

                        assertEquals("Error marking event 1 as deleted by admin admin", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                        assertEquals("Connection failed", exception.getCause().getMessage());
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        // Acceptance Criteria: Should return all published events including admin
        // deleted ones
        @Test
        void findAllIncludingAdminDeleted_shouldReturnAllPublishedEvents() throws Exception {
                // Create admin user first
                try (Connection conn = dataSource.getConnection();
                                PreparedStatement stmt = conn.prepareStatement(
                                                "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {
                        stmt.setString(1, "admin");
                        stmt.setString(2, "admin@example.com");
                        stmt.setString(3, "adminpass");
                        stmt.setString(4, "ADMIN");
                        stmt.executeUpdate();
                }

                Event published = createTestEvent("Published Event", "desc",
                                "Club", "Academic", "Location",
                                LocalDateTime.now().plusDays(1), true, "user1");
                Event unpublished = createTestEvent("Unpublished Event", "desc",
                                "Club", "Social", "Location",
                                LocalDateTime.now().plusDays(2), false, "user1");

                Event saved1 = eventRepository.saveEvent(published);
                eventRepository.saveEvent(unpublished);

                // Mark one as admin deleted
                eventRepository.deleteEventAsAdmin(saved1.getId(), "admin", "Test deletion");

                List<Event> results = eventRepository.findAllIncludingAdminDeleted();

                // Should include the admin-deleted event since it's still published
                assertEquals(1, results.size());
                assertEquals("Published Event", results.get(0).getTitle());
        }

        // Acceptance Criteria: Should return empty list when no published events exist
        @Test
        void findAllIncludingAdminDeleted_shouldReturnEmptyList_whenNoPublishedEvents() {
                Event unpublished = createTestEvent("Unpublished Event", "desc",
                                "Club", "Academic", "Location",
                                LocalDateTime.now().plusDays(1), false, "user1");
                eventRepository.saveEvent(unpublished);

                List<Event> results = eventRepository.findAllIncludingAdminDeleted();

                assertTrue(results.isEmpty());
        }

        // Acceptance Criteria: Should return events ordered by date ascending
        @Test
        void findAllIncludingAdminDeleted_shouldReturnEventsOrderedByDate() {
                LocalDateTime date1 = LocalDateTime.of(2026, 12, 25, 14, 30);
                LocalDateTime date2 = LocalDateTime.of(2026, 12, 20, 14, 30);
                LocalDateTime date3 = LocalDateTime.of(2026, 12, 30, 14, 30);

                Event event1 = createTestEvent("Event 1", "desc", "Club", "Academic",
                                "Location", date1, true, "user1");
                Event event2 = createTestEvent("Event 2", "desc", "Club", "Social",
                                "Location", date2, true, "user1");
                Event event3 = createTestEvent("Event 3", "desc", "Club", "Workshop",
                                "Location", date3, true, "user1");

                eventRepository.saveEvent(event1);
                eventRepository.saveEvent(event2);
                eventRepository.saveEvent(event3);

                List<Event> results = eventRepository.findAllIncludingAdminDeleted();

                assertEquals(3, results.size());
                assertEquals("Event 2", results.get(0).getTitle()); // Earliest date
                assertEquals("Event 1", results.get(1).getTitle());
                assertEquals("Event 3", results.get(2).getTitle()); // Latest date
        }

        // Acceptance Criteria: Should throw RuntimeException when SQLException occurs
        @Test
        void findAllIncludingAdminDeleted_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
                DataSource mockDataSource = mock(DataSource.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                try {
                        when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

                        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                                repository.findAllIncludingAdminDeleted();
                        });

                        assertEquals("Error fetching all events", exception.getMessage());
                        assertTrue(exception.getCause() instanceof SQLException);
                        assertEquals("Connection failed", exception.getCause().getMessage());
                } catch (SQLException e) {
                        fail("Setup failed");
                }
        }

        @Test
        void findAllIncludingAdminDeleted_shouldThrowRuntimeException_whenSQLExceptionOnPrepareStatement()
                        throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findAllIncludingAdminDeleted();
                });

                assertEquals("Error fetching all events", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement", exception.getCause().getMessage());
        }

        @Test
        void findAllIncludingAdminDeleted_shouldThrowRuntimeException_whenSQLExceptionOnExecuteQuery()
                        throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                PreparedStatement mockStatement = mock(PreparedStatement.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
                when(mockStatement.executeQuery()).thenThrow(new SQLException("Query execution failed"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findAllIncludingAdminDeleted();
                });

                assertEquals("Error fetching all events", exception.getMessage());
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Query execution failed", exception.getCause().getMessage());
        }

        @Test
        void findByIdIncludingDeleted_shouldReturnNull_whenIdIsNull() {
                Event result = eventRepository.findByIdIncludingDeleted(null);
                assertNull(result, "Expected null when id is null");
        }

        @Test
        void findByIdIncludingDeleted_shouldThrowRuntimeException_whenSqlFails() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                when(mockDataSource.getConnection()).thenThrow(new SQLException("DB not reachable"));

                EventRepositoryImpl faultyRepo = new EventRepositoryImpl(mockDataSource);

                RuntimeException exception = assertThrows(RuntimeException.class,
                                () -> faultyRepo.findByIdIncludingDeleted(1L));

                assertTrue(exception.getMessage().contains("Error finding event (including deleted)"),
                                "Expected RuntimeException with proper error message");
        }

        @Test
        void testFindByIdIncludingDeleted_ReturnsNull_WhenNoResult() throws Exception {
                // Arrange
                DataSource dataSource = mock(DataSource.class);
                Connection connection = mock(Connection.class);
                PreparedStatement statement = mock(PreparedStatement.class);
                ResultSet resultSet = mock(ResultSet.class);

                when(dataSource.getConnection()).thenReturn(connection);
                when(connection.prepareStatement(anyString())).thenReturn(statement);
                when(statement.executeQuery()).thenReturn(resultSet);

                // simulate no rows found
                when(resultSet.next()).thenReturn(false);

                // Create new repository instance with mock datasource
                EventRepository eventRepository = new EventRepositoryImpl(dataSource);

                // Act
                Event result = eventRepository.findByIdIncludingDeleted(123L);

                // Assert
                assertNull(result, "Expected null when no event is found");

                // Verify correct interactions
                verify(statement).setLong(1, 123L);
                verify(resultSet).next();
                verify(resultSet, never()).getLong(anyString()); // ensure mapRow not called
        }

        // New tests for tag-related SQLException handling
        @Test
        void findTagsByEventId_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement for tags"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findTagsByEventId(1L);
                });

                assertTrue(!exception.getMessage().contains("Error getting connection for finding tags by event id"));
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement for tags", exception.getCause().getMessage());
        }

        @Test
        void saveTag_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS)))
                                .thenThrow(new SQLException("Failed to prepare statement for saving tag"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.saveTag(new au.edu.rmit.sept.webapp.models.Tag("TestTag"));
                });

                assertTrue(!exception.getMessage().contains("Error getting connection for saving tag"));
        }

        @Test
        void linkTagToEvent_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement for linking tag"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.linkTagToEvent(1L, 1L);
                });

                assertTrue(!exception.getMessage().contains("Error getting connection for linking tag"));
        }

        @Test
        void unlinkAllTagsFromEvent_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement for unlinking tags"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.unlinkAllTagsFromEvent(1L);
                });

                assertTrue(!exception.getMessage().contains("Error getting connection for unlinking tags"));
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement for unlinking tags", exception.getCause().getMessage());
        }

        @Test
        void findTagByName_shouldThrowRuntimeException_whenSQLExceptionOccurs() throws SQLException {
                DataSource mockDataSource = mock(DataSource.class);
                Connection mockConnection = mock(Connection.class);
                EventRepository repository = new EventRepositoryImpl(mockDataSource);

                when(mockDataSource.getConnection()).thenReturn(mockConnection);
                when(mockConnection.prepareStatement(anyString()))
                                .thenThrow(new SQLException("Failed to prepare statement for finding tag by name"));

                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                        repository.findTagByName("TestTag");
                });

                assertTrue(!exception.getMessage().contains("Error getting connection for finding tag by name"));
                assertTrue(exception.getCause() instanceof SQLException);
                assertEquals("Failed to prepare statement for finding tag by name", exception.getCause().getMessage());
        }

        private Feedback createTestFeedback(Long eventId, String userEmail, String comment) {
                Feedback feedback = new Feedback();
                feedback.setEventID(eventId);
                feedback.setUser(userEmail);
                feedback.setComments(comment);
                feedback.setRating(5);
                return feedback;
        }

        private Rsvp createTestRsvp(Long eventId, String attendeeName, String attendeeEmail) {
                Rsvp rsvp = new Rsvp();
                rsvp.setEventId(eventId);
                rsvp.setAttendeeName(attendeeName);
                rsvp.setAttendeeEmail(attendeeEmail);
                rsvp.setRsvpStatus("ATTENDING");
                rsvp.setRsvpAt(LocalDateTime.now());
                return rsvp;
        }

        // ====== New tests for findByCreator(String) and findByCategory(String) ======

        @Test
        void findByCreator_nullOrBlank_returnsEmptyListWithoutQuerying() {
                // null
                assertTrue(eventRepository.findByCreator(null).isEmpty());
                // blank
                assertTrue(eventRepository.findByCreator("   ").isEmpty());
        }

        @Test
        void findByCreator_returnsSortedEventsForCreator() {
                // create events for user1 and user2
                Event a = createTestEvent("Alpha", "d", "c", "Social", "loc", LocalDateTime.now().plusDays(5), true,
                                "user1");
                Event b = createTestEvent("Beta", "d", "c", "Social", "loc", LocalDateTime.now().plusDays(1), true,
                                "user1");
                Event c = createTestEvent("Gamma", "d", "c", "Social", "loc", LocalDateTime.now().plusDays(3), true,
                                "user2");
                eventRepository.saveEvent(a);
                eventRepository.saveEvent(b);
                eventRepository.saveEvent(c);

                // Should return only user1's events, ordered by EVENT_DATE ASC
                var list = eventRepository.findByCreator("user1");
                assertEquals(2, list.size());
                assertEquals("Beta", list.get(0).getTitle()); // earlier date first
                assertEquals("Alpha", list.get(1).getTitle());
        }

        @Test
        void findByCreator_whenSqlException_wrapsRuntimeException() throws Exception {
                // mock datasource to throw when preparing statement
                DataSource broken = mock(DataSource.class);
                Connection conn = mock(Connection.class);
                when(broken.getConnection()).thenReturn(conn);
                when(conn.prepareStatement(anyString())).thenThrow(new SQLException("boom"));

                EventRepositoryImpl bad = new EventRepositoryImpl(broken);
                RuntimeException ex = assertThrows(RuntimeException.class, () -> bad.findByCreator("user1"));
                assertTrue(ex.getMessage().contains("Error fetching events for creator"));
        }

        @Test
        void findByCategory_nullOrBlank_returnsAllPublishedOrdered() {
                // Create mixed events (published/unpublished)
                Event e1 = createTestEvent("M1", "d", "club", "music", "loc", LocalDateTime.now().plusDays(2), true,
                                "user1");
                Event e2 = createTestEvent("M2", "d", "club", "music", "loc", LocalDateTime.now().plusDays(1), true,
                                "user1");
                Event e3 = createTestEvent("U1", "d", "club", "sports", "loc", LocalDateTime.now().plusDays(3), false,
                                "user2");
                eventRepository.saveEvent(e1);
                eventRepository.saveEvent(e2);
                eventRepository.saveEvent(e3);

                // null category -> should ignore filter and only include published, ordered by
                // event_date
                var list = eventRepository.findByCategory(null);
                assertEquals(2, list.size());
                assertEquals("M2", list.get(0).getTitle());
                assertEquals("M1", list.get(1).getTitle());

                // blank category -> same behavior
                var list2 = eventRepository.findByCategory("   ");
                assertEquals(2, list2.size());
                assertEquals("M2", list2.get(0).getTitle());
                assertEquals("M1", list2.get(1).getTitle());
        }

        @Test
        void findByCategory_appliesLowercaseEqualityFilter_caseInsensitive() {
                Event e1 = createTestEvent("Rock", "d", "club", "Music", "loc", LocalDateTime.now().plusDays(2), true,
                                "user1");
                Event e2 = createTestEvent("Jazz", "d", "club", "music", "loc", LocalDateTime.now().plusDays(1), true,
                                "user1");
                Event e3 = createTestEvent("Cricket", "d", "club", "sports", "loc", LocalDateTime.now().plusDays(3),
                                true, "user2");
                eventRepository.saveEvent(e1);
                eventRepository.saveEvent(e2);
                eventRepository.saveEvent(e3);

                var list = eventRepository.findByCategory("MuSiC");
                assertEquals(2, list.size());
                // ordered by date ASC
                assertEquals("Jazz", list.get(0).getTitle());
                assertEquals("Rock", list.get(1).getTitle());
        }

        @Test
        void findByCategory_whenSqlException_wrapsRuntimeException() throws Exception {
                DataSource broken = mock(DataSource.class);
                Connection conn = mock(Connection.class);
                when(broken.getConnection()).thenReturn(conn);
                when(conn.prepareStatement(anyString())).thenThrow(new SQLException("boom"));

                EventRepositoryImpl bad = new EventRepositoryImpl(broken);
                RuntimeException ex = assertThrows(RuntimeException.class, () -> bad.findByCategory("music"));
                // method throws with "Error searching events"
                assertTrue(ex.getMessage().contains("Error searching events"));
        }

}
