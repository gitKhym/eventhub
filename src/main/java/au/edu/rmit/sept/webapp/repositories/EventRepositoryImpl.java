/* package au.edu.rmit.sept.webapp.repositories;
import au.edu.rmit.sept.webapp.models.Event;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.util.List;

@Repository
public class EventRepositoryImpl implements EventRepository{
    private final DataSource source;

    public EventRepositoryImpl(DataSource source) {
        this.source = source;
    }

    @Override
    public List<Event> findAll() {
        return List.of(new Event());
    }
} */
