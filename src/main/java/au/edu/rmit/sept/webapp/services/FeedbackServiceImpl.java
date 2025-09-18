package au.edu.rmit.sept.webapp.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.repositories.FeedbackRepository;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;

    @Autowired
    public FeedbackServiceImpl(FeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    @Override
    public Feedback createAndSaveFeedback(Feedback feedback) {
        return feedbackRepository.createAndSaveEventFeedback(feedback);
    }

    @Override
    public boolean userHasSubmittedFeedback(Long eventId, String username) {
        return feedbackRepository.userHasSubmittedFeedback(eventId, username);
    }

 
    @Override
    public List<Feedback> findByOrganiser(String organiserUsername) {
        return feedbackRepository.findByOrganiser(organiserUsername);
    }

    @Override
    public List<Feedback> findByOrganiserAndFilters(String organiserUsername, String q, Integer rating) {
        return feedbackRepository.findByOrganiserAndFilters(organiserUsername, q, rating);
    }
}
