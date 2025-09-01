package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.EventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;

    public EventServiceImpl(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    @Override
    public List<Event> searchEvents(String keyword) {
        return eventRepository.findByNameContainingIgnoreCase(keyword);
    }

    @Override
    public List<Event> getEventsByCategory(String category) {
        return eventRepository.findByCategoryIgnoreCase(category);
    }

    @Override
    public List<Event> searchEventsByCategory(String keyword, String category) {
        return eventRepository.findByNameContainingIgnoreCaseAndCategoryIgnoreCase(keyword, category);
    }
}

