package au.edu.rmit.sept.webapp.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class FeedbackModelTest {
    private Feedback feedback;

    @BeforeEach
    void setUp() {
        feedback = new Feedback();
    }

    @Test
    void newFeedback_shouldHaveEmptyFields() {
        Feedback newFeedback = new Feedback();

        assertNull(newFeedback.getUser());
        assertEquals(0, newFeedback.getRating());
        assertNull(newFeedback.getEventID());
        assertNull(newFeedback.getComments());
    }

    @Test
    void feedback_shouldStoreMandatoryFields() {
        String expectedUser = "testuser@example.com";
        Long expectedEventID = 123L;
        int expectedRating = 5;
        String expectedComments = "Great event!";

        feedback.setUser(expectedUser);
        feedback.setEventID(expectedEventID);
        feedback.setRating(expectedRating);
        feedback.setComments(expectedComments);

        assertEquals(expectedUser, feedback.getUser());
        assertEquals(expectedEventID, feedback.getEventID());
        assertEquals(expectedRating, feedback.getRating());
        assertEquals(expectedComments, feedback.getComments());
    }

    @Test
    void feedback_constructorWithParameters_shouldSetValues() {
        String expectedUser = "john.doe@example.com";
        Long expectedEventID = 456L;
        int expectedRating = 4;
        String expectedComments = "Good presentation";

        Feedback feedbackWithParams = new Feedback(expectedUser, expectedEventID, expectedRating, expectedComments);

        assertEquals(expectedUser, feedbackWithParams.getUser());
        assertEquals(expectedEventID, feedbackWithParams.getEventID());
        assertEquals(expectedRating, feedbackWithParams.getRating());
        assertEquals(expectedComments, feedbackWithParams.getComments());
    }

    @Test
    void feedback_shouldStoreUserCorrectly() {
        String user = "testuser@university.edu";
        feedback.setUser(user);

        assertEquals(user, feedback.getUser());
    }

    @Test
    void feedback_shouldStoreEventIDCorrectly() {
        Long eventID = 789L;
        feedback.setEventID(eventID);

        assertEquals(eventID, feedback.getEventID());
    }

    @Test
    void feedback_shouldStoreRatingCorrectly() {
        int rating = 3;
        feedback.setRating(rating);

        assertEquals(rating, feedback.getRating());
    }

    @Test
    void feedback_shouldStoreCommentsCorrectly() {
        String comments = "This was an amazing event with great speakers!";
        feedback.setComments(comments);

        assertEquals(comments, feedback.getComments());
    }

    @Test
    void feedback_shouldHandleTypicalRatingRange() {
        for (int rating = 1; rating <= 5; rating++) {
            feedback.setRating(rating);
            assertEquals(rating, feedback.getRating());
        }
    }

    @Test
    void feedback_shouldHandleLongComments() {
        String longComment = "This is a very long comment that goes on and on about the event. ".repeat(5);
        feedback.setComments(longComment);

        assertEquals(longComment, feedback.getComments());
    }

    @Test
    void feedback_shouldHandleSpecialCharactersInComments() {
        String commentsWithSpecialChars = "Great event! 🎉 Loved the Q&A session & the networking. 5/5 stars ⭐";
        feedback.setComments(commentsWithSpecialChars);

        assertEquals(commentsWithSpecialChars, feedback.getComments());
    }

    @Test
    void feedback_shouldHandleSpecialCharactersInUser() {
        String userWithSpecialChars = "user@domain-name.com";
        feedback.setUser(userWithSpecialChars);

        assertEquals(userWithSpecialChars, feedback.getUser());
    }

    @Test
    void feedback_shouldHandleTypicalFeedbackScenario() {
        // Create feedback for a specific event
        Long eventId = 12345L;
        String username = "john.doe@university.edu";
        int rating = 4;
        String comments = "Great presentation, learned a lot!";

        feedback.setUser(username);
        feedback.setEventID(eventId);
        feedback.setRating(rating);
        feedback.setComments(comments);

        // Verify all fields are set correctly
        assertEquals(username, feedback.getUser());
        assertEquals(eventId, feedback.getEventID());
        assertEquals(rating, feedback.getRating());
        assertEquals(comments, feedback.getComments());

        // Update rating after reconsideration
        feedback.setRating(5);
        feedback.setComments(comments + " Definitely would recommend.");

        assertEquals(5, feedback.getRating());
        assertTrue(feedback.getComments().contains("Definitely would recommend."));
    }

}
