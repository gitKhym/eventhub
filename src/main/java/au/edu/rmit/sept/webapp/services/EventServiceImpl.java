package au.edu.rmit.sept.webapp.services;

import java.util.Collection;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.EventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class EventServiceImpl implements EventService {
    private EventRepository repository;

    @Autowired
    public EventServiceImpl(EventRepository repository) {
        this.repository = repository;
    }

    @Override
    public Collection<Event> getEvents() {
        return repository.findAll();
    }

    @Override
    public Event getEventById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Event createEvent(Event event) {
        return repository.saveEvent(event);
    }
}
