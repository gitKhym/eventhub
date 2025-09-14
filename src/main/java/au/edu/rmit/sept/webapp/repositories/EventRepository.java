package au.edu.rmit.sept.webapp.repositories;

import java.time.LocalDate;
import java.util.List;
import au.edu.rmit.sept.webapp.models.Event;

public interface EventRepository {
    public List<Event> findAll();

    public Event findById(Long id);

    public Event saveEvent(Event event);

    List<Event> searchEvents(String keyword, String category, LocalDate date);

    public Event updateEvent(Event event);

    public boolean deleteEvent(Long id);

    List<Event> findUpcomingEvents(int limit);

    List<Event> findUnpublishedEvents(String username);
}