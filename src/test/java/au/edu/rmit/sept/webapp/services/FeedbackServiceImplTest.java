package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.repositories.FeedbackRepository;

@SpringBootTest
public class FeedbackServiceImplTest {

    @MockBean
    private FeedbackRepository feedbackRepository;

    @Autowired
    private FeedbackService feedbackService;

    private Feedback feedback;

    @BeforeEach
    void setUp() {
        feedback = createTestFeedback("test@example.com", 1L, 5, "Great event!");
    }

    @Test
    void createAndSaveFeedback_shouldReturnSavedFeedback() {
        when(feedbackRepository.createAndSaveEventFeedback(feedback)).thenReturn(feedback);

        Feedback result = feedbackService.createAndSaveFeedback(feedback);

        assertNotNull(result);
        assertEquals(feedback.getUser(), result.getUser());
        verify(feedbackRepository).createAndSaveEventFeedback(feedback);
    }

    @Test
    void createAndSaveFeedback_shouldHandleNullFeedback() {
        when(feedbackRepository.createAndSaveEventFeedback(null)).thenReturn(null);

        Feedback result = feedbackService.createAndSaveFeedback(null);

        assertNull(result);
        verify(feedbackRepository).createAndSaveEventFeedback(null);
    }

    @Test
    void createAndSaveFeedback_shouldPassThroughFeedbackWithAllFields() {
        Feedback detailedFeedback = createTestFeedback("user@university.edu", 123L, 4,
                "Amazing presentation with great speakers and networking opportunities!");

        when(feedbackRepository.createAndSaveEventFeedback(detailedFeedback)).thenReturn(detailedFeedback);

        Feedback result = feedbackService.createAndSaveFeedback(detailedFeedback);

        assertNotNull(result);
        assertEquals("user@university.edu", result.getUser());
        assertEquals(123L, result.getEventID());
        assertEquals(4, result.getRating());
        assertEquals("Amazing presentation with great speakers and networking opportunities!", result.getComments());
        verify(feedbackRepository).createAndSaveEventFeedback(detailedFeedback);
    }

    @Test
    void createAndSaveFeedback_shouldHandleFeedbackWithMinimumRating() {
        Feedback minRatingFeedback = createTestFeedback("test@example.com", 1L, 1, "Could be better");

        when(feedbackRepository.createAndSaveEventFeedback(minRatingFeedback)).thenReturn(minRatingFeedback);

        Feedback result = feedbackService.createAndSaveFeedback(minRatingFeedback);

        assertNotNull(result);
        assertEquals(1, result.getRating());
        verify(feedbackRepository).createAndSaveEventFeedback(minRatingFeedback);
    }

    @Test
    void createAndSaveFeedback_shouldHandleFeedbackWithMaximumRating() {
        Feedback maxRatingFeedback = createTestFeedback("test@example.com", 1L, 5, "Excellent event!");

        when(feedbackRepository.createAndSaveEventFeedback(maxRatingFeedback)).thenReturn(maxRatingFeedback);

        Feedback result = feedbackService.createAndSaveFeedback(maxRatingFeedback);

        assertNotNull(result);
        assertEquals(5, result.getRating());
        verify(feedbackRepository).createAndSaveEventFeedback(maxRatingFeedback);
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnTrue_whenUserHasSubmittedFeedback() {
        Long eventId = 1L;
        String username = "test@example.com";

        when(feedbackRepository.userHasSubmittedFeedback(eventId, username)).thenReturn(true);

        boolean result = feedbackService.userHasSubmittedFeedback(eventId, username);

        assertTrue(result);
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, username);
    }

    @Test
    void userHasSubmittedFeedback_shouldReturnFalse_whenUserHasNotSubmittedFeedback() {
        Long eventId = 1L;
        String username = "test@example.com";

        when(feedbackRepository.userHasSubmittedFeedback(eventId, username)).thenReturn(false);

        boolean result = feedbackService.userHasSubmittedFeedback(eventId, username);

        assertFalse(result);
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, username);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleNullEventId() {
        String username = "test@example.com";

        when(feedbackRepository.userHasSubmittedFeedback(null, username)).thenReturn(false);

        boolean result = feedbackService.userHasSubmittedFeedback(null, username);

        assertFalse(result);
        verify(feedbackRepository).userHasSubmittedFeedback(null, username);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleNullUsername() {
        Long eventId = 1L;

        when(feedbackRepository.userHasSubmittedFeedback(eventId, null)).thenReturn(false);

        boolean result = feedbackService.userHasSubmittedFeedback(eventId, null);

        assertFalse(result);
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, null);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleBothNullParameters() {
        when(feedbackRepository.userHasSubmittedFeedback(null, null)).thenReturn(false);

        boolean result = feedbackService.userHasSubmittedFeedback(null, null);

        assertFalse(result);
        verify(feedbackRepository).userHasSubmittedFeedback(null, null);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleEmptyUsername() {
        Long eventId = 1L;
        String emptyUsername = "";

        when(feedbackRepository.userHasSubmittedFeedback(eventId, emptyUsername)).thenReturn(false);

        boolean result = feedbackService.userHasSubmittedFeedback(eventId, emptyUsername);

        assertFalse(result);
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, emptyUsername);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleDifferentEventIds() {
        String username = "test@example.com";

        // Test different event IDs
        when(feedbackRepository.userHasSubmittedFeedback(1L, username)).thenReturn(true);
        when(feedbackRepository.userHasSubmittedFeedback(2L, username)).thenReturn(false);
        when(feedbackRepository.userHasSubmittedFeedback(999L, username)).thenReturn(false);

        assertTrue(feedbackService.userHasSubmittedFeedback(1L, username));
        assertFalse(feedbackService.userHasSubmittedFeedback(2L, username));
        assertFalse(feedbackService.userHasSubmittedFeedback(999L, username));

        verify(feedbackRepository).userHasSubmittedFeedback(1L, username);
        verify(feedbackRepository).userHasSubmittedFeedback(2L, username);
        verify(feedbackRepository).userHasSubmittedFeedback(999L, username);
    }

    @Test
    void userHasSubmittedFeedback_shouldHandleDifferentUsernames() {
        Long eventId = 1L;

        when(feedbackRepository.userHasSubmittedFeedback(eventId, "user1@example.com")).thenReturn(true);
        when(feedbackRepository.userHasSubmittedFeedback(eventId, "user2@example.com")).thenReturn(false);
        when(feedbackRepository.userHasSubmittedFeedback(eventId, "user3@university.edu")).thenReturn(true);

        assertTrue(feedbackService.userHasSubmittedFeedback(eventId, "user1@example.com"));
        assertFalse(feedbackService.userHasSubmittedFeedback(eventId, "user2@example.com"));
        assertTrue(feedbackService.userHasSubmittedFeedback(eventId, "user3@university.edu"));

        verify(feedbackRepository).userHasSubmittedFeedback(eventId, "user1@example.com");
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, "user2@example.com");
        verify(feedbackRepository).userHasSubmittedFeedback(eventId, "user3@university.edu");
    }

    private Feedback createTestFeedback(String user, Long eventID, int rating, String comments) {
        Feedback feedback = new Feedback();
        feedback.setUser(user);
        feedback.setEventID(eventID);
        feedback.setRating(rating);
        feedback.setComments(comments);
        return feedback;
    }

}
