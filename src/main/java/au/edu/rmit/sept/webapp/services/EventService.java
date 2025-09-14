package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;

import java.time.LocalDate;
import java.util.List;

public interface EventService {

    public Event getEventById(Long id);

    public Event createEvent(Event event);

    public List<Event> getAllEvents();

    List<Event> searchEvents(String keyword, String category, LocalDate date);

    public Event editEvent(Event event);

    public boolean deleteEvent(Long id);

    List<Event> getUpcomingEvents(int limit);

    List<Event> getUnpublishedEvents(String username);
}
