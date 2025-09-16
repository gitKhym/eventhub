package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Feedback;

public interface FeedbackService {

    public Feedback createAndSaveFeedback(Feedback feedback);

    public boolean userHasSubmittedFeedback(Long eventId, String username);

}
