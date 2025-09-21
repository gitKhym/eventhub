package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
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
import org.springframework.transaction.annotation.Transactional;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;

@SpringBootTest
@Transactional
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

    // ========= NEW TESTS START =========

    // --- findByOrganiser ---

    @Test
    void findByOrganiser_shouldReturnAllFeedbackForOrganiser_sortedAndMapped() {
        String organiser = "admin"; // already seeded in @BeforeEach

        Event e1 = eventRepository.saveEvent(createTestEvent(
                "Event A", "d", "Club", "Academic", "L1",
                LocalDateTime.now().plusDays(1), true, organiser));

        Event e2 = eventRepository.saveEvent(createTestEvent(
                "Event B", "d", "Club", "Academic", "L2",
                LocalDateTime.now().plusDays(2), true, organiser));

        // Event by another organiser (excluded). Your Flyway seeds already let
        // "superadmin" exist.
        Event other = eventRepository.saveEvent(createTestEvent(
                "Other Event", "d", "Club", "Academic", "L3",
                LocalDateTime.now().plusDays(3), true, "superadmin"));

        // Feedback for admin's events (included) – sorted by (event_id, user_email)
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user2@example.com", e1.getId(), 4, "nice"));
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e1.getId(), 5, "great"));
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e2.getId(), 3, "ok"));

        // Feedback for other organiser (excluded)
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user2@example.com", other.getId(), 5, "ignore"));

        var out = feedbackRepository.findByOrganiser(organiser);

        // Expect 3 rows ordered by (event_id, user_email)
        assertEquals(3, out.size());

        assertEquals(e1.getId(), out.get(0).getEventID());
        assertEquals("user1@example.com", out.get(0).getUser());
        assertEquals("Event A", out.get(0).getEventTitle());

        assertEquals(e1.getId(), out.get(1).getEventID());
        assertEquals("user2@example.com", out.get(1).getUser());

        assertEquals(e2.getId(), out.get(2).getEventID());
        assertEquals("user1@example.com", out.get(2).getUser());
        assertEquals("Event B", out.get(2).getEventTitle());
    }

    @Test
    void findByOrganiser_shouldReturnEmpty_whenNoFeedback() {
        String organiser = "admin";
        eventRepository.saveEvent(createTestEvent(
                "Lonely Event", "d", "Club", "Academic", "L",
                LocalDateTime.now().plusDays(1), true, organiser));

        var out = feedbackRepository.findByOrganiser(organiser);
        assertTrue(out.isEmpty());
    }

    @Test
    void findByOrganiser_shouldThrowRuntimeException_onSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("boom"));
        FeedbackRepository repo = new FeedbackRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.findByOrganiser("admin"));
        assertEquals("Error loading organiser feedback", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
    }

    // --- findByOrganiserAndFilters ---

    @Test
    void findByOrganiserAndFilters_noFilters_behavesLikeFindByOrganiser() {
        String organiser = "admin";
        Event e = eventRepository.saveEvent(createTestEvent(
                "Event X", "d", "Club", "Academic", "L",
                LocalDateTime.now().plusDays(1), true, organiser));

        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e.getId(), 4, "good"));

        var out = feedbackRepository.findByOrganiserAndFilters(organiser, null, null);
        assertEquals(1, out.size());
        assertEquals("Event X", out.get(0).getEventTitle());
    }

    @Test
    void findByOrganiserAndFilters_withQueryOnly_matchesEmailOrComments_caseInsensitive() {
        String organiser = "admin";
        Event e = eventRepository.saveEvent(createTestEvent(
                "Event Q", "d", "Club", "Academic", "L",
                LocalDateTime.now().plusDays(1), true, organiser));

        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e.getId(), 5, "GREAT speakers"));
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user2@example.com", e.getId(), 3, "meh"));

        // match by comments ("great")
        var byComment = feedbackRepository.findByOrganiserAndFilters(organiser, "great", null);
        assertEquals(1, byComment.size());
        assertEquals("user1@example.com", byComment.get(0).getUser());

        // match by email ("user2")
        var byEmail = feedbackRepository.findByOrganiserAndFilters(organiser, "USER2@", null);
        assertEquals(1, byEmail.size());
        assertEquals("user2@example.com", byEmail.get(0).getUser());
    }

    @Test
    void findByOrganiserAndFilters_withRatingOnly_matchesExactRating() {
        String organiser = "admin";
        Event e = eventRepository.saveEvent(createTestEvent(
                "Event R", "d", "Club", "Academic", "L",
                LocalDateTime.now().plusDays(1), true, organiser));

        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e.getId(), 5, "nice"));
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user2@example.com", e.getId(), 4, "ok"));

        var out = feedbackRepository.findByOrganiserAndFilters(organiser, null, 5);
        assertEquals(1, out.size());
        assertEquals("user1@example.com", out.get(0).getUser());
        assertEquals(5, out.get(0).getRating());
    }

    @Test
    void findByOrganiserAndFilters_withQueryAndRating_combinesFilters() {
        String organiser = "admin";
        Event e = eventRepository.saveEvent(createTestEvent(
                "Event S", "d", "Club", "Academic", "L",
                LocalDateTime.now().plusDays(1), true, organiser));

        // user1: rating 5, matches query and rating
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user1@example.com", e.getId(), 5, "great food"));
        // user2: rating 4, matches query but not rating
        feedbackRepository.createAndSaveEventFeedback(
                createTestFeedback("user2@example.com", e.getId(), 4, "great venue"));

        var out = feedbackRepository.findByOrganiserAndFilters(organiser, "great", 5);

        assertEquals(1, out.size());
        assertEquals("user1@example.com", out.get(0).getUser());
        assertEquals(5, out.get(0).getRating());
        assertTrue(out.get(0).getComments().toLowerCase().contains("great"));
    }

    @Test
    void findByOrganiserAndFilters_shouldThrowRuntimeException_onSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("kaboom"));
        FeedbackRepository repo = new FeedbackRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.findByOrganiserAndFilters("admin", "q", 5));
        assertEquals("Error filtering organiser feedback", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
    }

    @Test
    void mapRow_shouldIgnoreMissingEventTitle() throws Exception {
        FeedbackRepositoryImpl repo = new FeedbackRepositoryImpl(mock(DataSource.class));
        ResultSet rs = mock(ResultSet.class);
        when(rs.getLong("event_id")).thenReturn(42L);
        when(rs.getString("user_email")).thenReturn("user1@example.com");
        when(rs.getString("comments")).thenReturn("great");
        when(rs.getInt("rating")).thenReturn(5);
        when(rs.getString("event_title")).thenThrow(new SQLException("no column"));

        Method m = FeedbackRepositoryImpl.class.getDeclaredMethod("mapRow", ResultSet.class);
        m.setAccessible(true);
        Feedback f = (Feedback) m.invoke(repo, rs);

        assertEquals(42L, f.getEventID());
        assertEquals("user1@example.com", f.getUser());
        assertEquals("great", f.getComments());
        assertEquals(5, f.getRating());
        assertNull(f.getEventTitle());
    }

    // ========= NEW TESTS END =========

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