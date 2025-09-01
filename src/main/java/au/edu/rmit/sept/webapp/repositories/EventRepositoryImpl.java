package au.edu.rmit.sept.webapp.repositories;
import au.edu.rmit.sept.webapp.models.Event;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.util.Date;
import java.util.List;

@Repository
public class EventRepositoryImpl implements EventRepository{
    private final DataSource source;

    public EventRepositoryImpl(DataSource source) {
        this.source = source;
    }

    @Override
    public List<Event> findAll() {
        // TODO: Implement
        return List.of(new Event());
    }

    @Override
    public Event findById(int id) {
        // TODO: Implement
        Event event = new Event();
        event.eventId = id;
        event.title = "Glizzy eating contest";
        event.description = "Watch the best glizzy gobblers compete in the biggest national glizzy gobblin' eating contest in Australia! RSVP Now!";
        event.club = "RMIT";
        event.location = "Glizzy Spot";
        event.categories = List.of("Eating", "Competition");
        event.date = new Date();
        return event;
    }
}
