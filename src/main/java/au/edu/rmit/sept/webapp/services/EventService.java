package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;

import java.util.Collection;

public interface EventService {
    public Collection<Event> getEvents();

    public Event getEventById(Long id);

    public Event createEvent(Event event);
}
