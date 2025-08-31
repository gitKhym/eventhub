package au.edu.rmit.sept.webapp.services;
import au.edu.rmit.sept.webapp.models.Event;
import org.springframework.stereotype.Service;

import java.util.Collection;

public interface EventService {
    public Collection<Event> getEvents();
}
