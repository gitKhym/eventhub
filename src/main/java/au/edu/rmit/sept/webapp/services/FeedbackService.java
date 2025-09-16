package au.edu.rmit.sept.webapp.services;

import java.util.List;

import au.edu.rmit.sept.webapp.models.Feedback;

public interface FeedbackService {

    public Feedback createAndSaveFeedback(Feedback feedback);

    public boolean userHasSubmittedFeedback(Long eventId, String username);

    List<Feedback> findByOrganiser(String organiserUsername);
    List<Feedback> findByOrganiserAndFilters(String organiserUsername, String q, Integer rating);

}
