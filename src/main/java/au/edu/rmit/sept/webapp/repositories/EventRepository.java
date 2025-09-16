package au.edu.rmit.sept.webapp.repositories;

import java.time.LocalDate;
import java.util.List;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;

public interface EventRepository {
    public List<Event> findAll();

    public Event findById(Long id);

    public Event saveEvent(Event event);

    public List<Event> searchEvents(String keyword, String category, LocalDate date);

    public Event updateEvent(Event event);

    public boolean deleteEvent(Long id);

    public List<Event> findUpcomingEvents(int limit);

    public List<Event> findUnpublishedEvents(String username);

    public Feedback createAndSaveEventFeedback(Feedback feedback);

    public boolean userHasSubmittedFeedback(Long eventId, String username);
}