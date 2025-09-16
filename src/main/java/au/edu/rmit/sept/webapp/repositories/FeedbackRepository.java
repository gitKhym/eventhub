package au.edu.rmit.sept.webapp.repositories;

import java.util.List;

import au.edu.rmit.sept.webapp.models.Feedback;

public interface FeedbackRepository {

    public Feedback createAndSaveEventFeedback(Feedback feedback);

    public boolean userHasSubmittedFeedback(Long eventId, String username);

    List<Feedback> findByOrganiser(String organiserUsername);
    List<Feedback> findByOrganiserAndFilters(String organiserUsername, String q, Integer rating);

}
