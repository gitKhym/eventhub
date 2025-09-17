package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;

@SpringBootTest
public class FeedbackRepositoryImplTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    DataSource dataSource;

    FeedbackRepository feedbackRepository;
    EventRepository eventRepository;

    @BeforeEach
    void setUp() throws Exception {
        flyway.migrate();
        feedbackRepository = new FeedbackRepositoryImpl(dataSource);
        eventRepository = new EventRepositoryImpl(dataSource);

        // Insert test users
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

            stmt.setString(1, "admin");
            stmt.setString(2, "admin@example.com");
            stmt.setString(3, "adminpass");
            stmt.setString(4, "ADMIN");
            stmt.executeUpdate();
        }
    }

    @AfterEach
    void tearDown() {
        flyway.clean();
    }

    @Test
    void createAndSaveEventFeedback_shouldSaveFeedbackToDatabase() {
        // Create and save an event first
        Event event = createTestEvent("Test Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        // Create feedback
        Feedback feedback = createTestFeedback("user1@example.com", savedEvent.getId(), 5, "Great event!");

        Feedback result = feedbackRepository.createAndSaveEventFeedback(feedback);

        assertNotNull(result);
        assertEquals("user1@example.com", result.getUser());
        assertEquals(savedEvent.getId(), result.getEventID());
        assertEquals(5, result.getRating());
        assertEquals("Great event!", result.getComments());
    }

    @Test
    void createAndSaveEventFeedback_shouldSaveFeedbackWithMinimumRating() {
        Event event = createTestEvent("Low Rating Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        Feedback feedback = createTestFeedback("user1@example.com", savedEvent.getId(), 1, "Could be better");

        Feedback result = feedbackRepository.createAndSaveEventFeedback(feedback);

        assertNotNull(result);
        assertEquals(1, result.getRating());
        assertEquals("Could be better", result.getComments());
    }

    @Test
    void createAndSaveEventFeedback_shouldSaveFeedbackWithMaximumRating() {
        Event event = createTestEvent("High Rating Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        Feedback feedback = createTestFeedback("user2@example.com", savedEvent.getId(), 5, "Excellent event!");

        Feedback result = feedbackRepository.createAndSaveEventFeedback(feedback);

        assertNotNull(result);
        assertEquals(5, result.getRating());
        assertEquals("Excellent event!", result.getComments());
    }

    @Test
    void createAndSaveEventFeedback_shouldSaveFeedbackWithLongComments() {
        Event event = createTestEvent("Detailed Feedback Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        String longComment = "This was an amazing event with great speakers, excellent networking opportunities, " +
                "and wonderful organization. I learned so much and met many interesting people.";
        Feedback feedback = createTestFeedback("user1@example.com", savedEvent.getId(), 4, longComment);

        Feedback result = feedbackRepository.createAndSaveEventFeedback(feedback);

        assertNotNull(result);
        assertEquals(longComment, result.getComments());
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnTrue_whenUserHasSubmittedFeedback() {
        Event event = createTestEvent("Test Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        Feedback feedback = createTestFeedback("user1@example.com", savedEvent.getId(), 5, "Great event!");
        feedbackRepository.createAndSaveEventFeedback(feedback);

        boolean result = feedbackRepository.userHasSubmittedFeedback(savedEvent.getId(), "user1@example.com");

        assertTrue(result);
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnFalse_whenUserHasNotSubmittedFeedback() {
        Event event = createTestEvent("Test Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        boolean result = feedbackRepository.userHasSubmittedFeedback(savedEvent.getId(), "user1@example.com");

        assertFalse(result);
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnFalse_whenDifferentUserHasSubmittedFeedback() {
        Event event = createTestEvent("Test Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        // User1 submits feedback
        Feedback feedback = createTestFeedback("user1@example.com", savedEvent.getId(), 5, "Great event!");
        feedbackRepository.createAndSaveEventFeedback(feedback);

        // Check if user2 has submitted feedback (should be false)
        boolean result = feedbackRepository.userHasSubmittedFeedback(savedEvent.getId(), "user2@example.com");

        assertFalse(result);
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnFalse_whenDifferentEventHasFeedback() {
        Event event1 = createTestEvent("Event 1", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent1 = eventRepository.saveEvent(event1);

        Event event2 = createTestEvent("Event 2", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(2), true, "superadmin");
        Event savedEvent2 = eventRepository.saveEvent(event2);

        // User submits feedback for event1
        Feedback feedback = createTestFeedback("user1@example.com", savedEvent1.getId(), 5, "Great event!");
        feedbackRepository.createAndSaveEventFeedback(feedback);

        // Check if user has submitted feedback for event2 (should be false)
        boolean result = feedbackRepository.userHasSubmittedFeedback(savedEvent2.getId(), "user1@example.com");

        assertFalse(result);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleMultipleFeedbacksForSameEvent() {
        Event event = createTestEvent("Multi-Feedback Event", "Description",
                "Club", "Academic", "Location",
                LocalDateTime.now().plusDays(1), true, "superadmin");
        Event savedEvent = eventRepository.saveEvent(event);

        // Multiple users submit feedback for the same event
        Feedback feedback1 = createTestFeedback("user1@example.com", savedEvent.getId(), 5, "Great event!");
        Feedback feedback2 = createTestFeedback("user2@example.com", savedEvent.getId(), 4, "Good event!");

        feedbackRepository.createAndSaveEventFeedback(feedback1);
        feedbackRepository.createAndSaveEventFeedback(feedback2);

        // Both users should have submitted feedback
        assertTrue(feedbackRepository.userHasSubmittedFeedback(savedEvent.getId(), "user1@example.com"));
        assertTrue(feedbackRepository.userHasSubmittedFeedback(savedEvent.getId(), "user2@example.com"));
    }

    @Test
    void constructor_shouldInitializeWithDataSource() {
        FeedbackRepository repository = new FeedbackRepositoryImpl(dataSource);
        assertNotNull(repository);
    }

    // Exception handling tests
    @Test
    void createAndSaveEventFeedback_shouldThrowRuntimeException_whenSQLExceptionOnConnection() {
        DataSource mockDataSource = mock(DataSource.class);
        FeedbackRepository repository = new FeedbackRepositoryImpl(mockDataSource);

        Feedback feedback = createTestFeedback("test@example.com", 1L, 5, "Test comment");

        try {
            when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.createAndSaveEventFeedback(feedback);
            });

            assertEquals("Error saving event feedback", exception.getMessage());
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed");
        }
    }

    @Test
    void createAndSaveEventFeedback_shouldThrowSQLException_whenInsertFails() throws Exception {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        FeedbackRepository repository = new FeedbackRepositoryImpl(mockDataSource);

        Feedback feedback = createTestFeedback("test@example.com", 1L, 5, "Test comment");

        try {
            when(mockDataSource.getConnection()).thenReturn(mockConnection);
            when(mockConnection.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS)))
                    .thenReturn(mockStatement);
            when(mockStatement.executeUpdate()).thenReturn(0); // Simulate no rows inserted

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.createAndSaveEventFeedback(feedback);
            });

            assertEquals("Error saving event feedback", exception.getMessage());
            assertTrue(exception.getCause() instanceof SQLException);
            assertTrue(exception.getCause().getMessage().contains("Failed to save event feedback: " + feedback));
        } catch (SQLException e) {
            fail("Setup failed");
        }
    }

    @Test
    void userHasSubmittedFeedback_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = mock(DataSource.class);
        FeedbackRepository repository = new FeedbackRepositoryImpl(mockDataSource);

        try {
            when(mockDataSource.getConnection()).thenThrow(new SQLException("Database connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.userHasSubmittedFeedback(1L, "test@example.com");
            });

            assertEquals("Error checking if user has submitted feedback", exception.getMessage());
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed");
        }
    }

    @Test
    void userHasSubmittedFeedback_shouldThrowRuntimeException_whenPreparedStatementFails() throws Exception {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        FeedbackRepository repository = new FeedbackRepositoryImpl(mockDataSource);

        try {
            when(mockDataSource.getConnection()).thenReturn(mockConnection);
            when(mockConnection.prepareStatement(anyString()))
                    .thenThrow(new SQLException("Statement preparation failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.userHasSubmittedFeedback(1L, "test@example.com");
            });

            assertEquals("Error checking if user has submitted feedback", exception.getMessage());
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed");
        }
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnFalse_whenResultSetIsEmpty() throws Exception {
        DataSource mockDataSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);
        FeedbackRepository repository = new FeedbackRepositoryImpl(mockDataSource);

        try {
            when(mockDataSource.getConnection()).thenReturn(mockConnection);
            when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(false); // Empty result set

            boolean result = repository.userHasSubmittedFeedback(1L, "test@example.com");

            assertFalse(result);
        } catch (SQLException e) {
            fail("Setup failed");
        }
    }

    private Feedback createTestFeedback(String user, Long eventID, int rating, String comments) {
        Feedback feedback = new Feedback();
        feedback.setUser(user);
        feedback.setEventID(eventID);
        feedback.setRating(rating);
        feedback.setComments(comments);
        return feedback;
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