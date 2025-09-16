package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.repositories.EventRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;

    @Autowired
    public EventServiceImpl(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    @Override
    public Event getEventById(Long id) {
        return eventRepository.findById(id);
    }

    @Override
    public Event createEvent(Event event) {
        return eventRepository.saveEvent(event);
    }

    @Override
    public List<Event> searchEvents(String keyword, String category, LocalDate date) {
        return eventRepository.searchEvents(keyword, category, date);
    }

    @Override
    public Event editEvent(Event event) {
        return eventRepository.updateEvent(event);
    }

    @Override
    public boolean deleteEvent(Long id) {
        return eventRepository.deleteEvent(id);
    }

    @Override
    public List<Event> getUpcomingEvents(int limit) {
        return eventRepository.findUpcomingEvents(limit);
    }

    @Override
    public List<Event> getUnpublishedEvents(String username) {
        return eventRepository.findUnpublishedEvents(username);
    }

    @Override
    public Feedback createAndSaveFeedback(Feedback feedback) {
        return eventRepository.createAndSaveEventFeedback(feedback);
    }

    @Override
    public boolean userHasSubmittedFeedback(Long eventId, String username) {
        return eventRepository.userHasSubmittedFeedback(eventId, username);
    }

}
