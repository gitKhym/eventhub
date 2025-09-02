package au.edu.rmit.sept.webapp.repositories;

import java.util.List;
import au.edu.rmit.sept.webapp.models.Event;

public interface EventRepository {
    public List<Event> findAll();

    public Event findById(Long id);

    public Event saveEvent(Event event);

}
