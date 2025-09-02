package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import java.util.List;

public interface EventService {
    public List<Event> getEvents();

    public Event getEventById(Long id);

    public Event createEvent(Event event);

    List<Event> getAllEvents();

    List<Event> searchEvents(String keyword);

    List<Event> getEventsByCategory(String category);

    List<Event> searchEventsByCategory(String keyword, String category);
}
