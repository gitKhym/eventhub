package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.datasource.init.UncategorizedScriptException;

@Repository
public class EventRepositoryImpl implements EventRepository {
    private final DataSource source;
    private static int nextId = 1;

    public EventRepositoryImpl(DataSource source) {
        this.source = source;
    }

    @Override
    public List<Event> findAll() {
        // TODO: Implement
        return List.of(new Event());
    }

    @Override
    public Event findById(Long id) {
        // TODO: Implement
        Event event = new Event();
        event.setId(id);
        event.setTitle("Glizzy eating contest");
        event.setDescription(
                "Watch the best glizzy gobblers compete in the biggest national glizzy gobblin' eating contest in Australia! RSVP Now!");
        event.setClub("RMIT");
        event.setLocation("Glizzy Spot");
        event.setCategory("Eating");
        event.setDate(LocalDateTime.now());
        return event;
    }

    @Override
    public Event saveEvent(Event event) {
        String sql = "INSERT INTO events (title, event_description, club, category, event_location, event_date, published) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection connection = this.source.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);

            statement.setString(1, event.getTitle());
            statement.setString(2, event.getDescription());
            statement.setString(3, event.getClub());
            statement.setString(4, event.getCategory());
            statement.setString(5, event.getLocation());
            statement.setTimestamp(6, Timestamp.valueOf(event.getDate()));
            statement.setBoolean(7, Boolean.TRUE.equals(event.isPublished()));

            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to create Event: " + event);
            }

            ResultSet generatedKeys = statement.getGeneratedKeys();
            if (generatedKeys.next()) {
                event.setId(generatedKeys.getLong(1));
            }

            connection.close();
            return event;

        } catch (SQLException e) {
            throw new UncategorizedScriptException("Error saving event", e);
        }
    }

}
