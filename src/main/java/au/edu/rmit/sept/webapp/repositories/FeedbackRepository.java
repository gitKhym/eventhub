package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Feedback;

public interface FeedbackRepository {

    public Feedback createAndSaveEventFeedback(Feedback feedback);

    public boolean userHasSubmittedFeedback(Long eventId, String username);

}
