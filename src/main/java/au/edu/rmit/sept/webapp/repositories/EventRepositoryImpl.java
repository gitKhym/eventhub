package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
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
        if (id == null) {
            return null;
        }
        String sql = "SELECT * FROM events WHERE event_id = ?";
        try (Connection connection = this.source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet res = statement.executeQuery()) {
                if (res.next()) {
                    Event event = new Event();
                    event.setId(res.getLong("event_id"));
                    event.setTitle(res.getString("title"));
                    event.setDescription(res.getString("event_description"));
                    event.setClub(res.getString("club"));
                    event.setLocation(res.getString("event_location"));
                    event.setCategory(res.getString("category"));
                    event.setDate(res.getTimestamp("event_date").toLocalDateTime());
                    event.setPublished(res.getBoolean("published"));
                    return event;
                } else {
                    return null;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding event with id " + id, e);
        }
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
