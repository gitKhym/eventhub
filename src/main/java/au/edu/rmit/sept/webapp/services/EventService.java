package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;

import au.edu.rmit.sept.webapp.models.RecommendedEvents;

import java.time.LocalDate;
import java.util.List;

public interface EventService {

    public Event getEventById(Long id);

    public Event createEvent(Event event);

    public List<Event> getAllEvents();

    public List<Event> searchEvents(String keyword, String category, LocalDate date);

    public Event editEvent(Event event);

    public boolean deleteEvent(Long id);

    public List<Event> getUnpublishedEvents(String username);

    public List<Event> getEventsByCreator(String username);

    public RecommendedEvents getRecommendedEvents(String username);

    public boolean deleteEventAsAdmin(Long id, String adminUsername, String reason);

    public List<Event> getAllEventsIncludingAdminDeleted();

}
