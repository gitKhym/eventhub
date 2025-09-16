package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Feedback;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class EventRepositoryImpl implements EventRepository {

    private final DataSource dataSource;

    public EventRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Event> findAll() {
        String sql = "SELECT * FROM events WHERE published = TRUE ORDER BY event_date ASC";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rs = statement.executeQuery()) {

            List<Event> events = new ArrayList<>();
            while (rs.next()) {
                events.add(mapRow(rs));
            }
            return events;

        } catch (SQLException e) {
            throw new RuntimeException("Error fetching all events", e);
        }
    }

    @Override
    public Event findById(Long id) {
        if (id == null) {
            return null;
        }
        String sql = "SELECT * FROM events WHERE event_id = ?";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error finding event with id " + id, e);
        }
        return null;
    }

    @Override
    public Event saveEvent(Event event) {
        String sql = """
                INSERT INTO events
                (title, event_description, club, category, event_location, event_date, published, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, event.getTitle());
            statement.setString(2, event.getDescription());
            statement.setString(3, event.getClub());
            statement.setString(4, event.getCategory());
            statement.setString(5, event.getLocation());
            statement.setTimestamp(6, Timestamp.valueOf(event.getDate()));
            statement.setBoolean(7, Boolean.TRUE.equals(event.getPublished()));
            statement.setString(8, event.getCreatedBy());

            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to create event: " + event);
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    event.setId(generatedKeys.getLong(1));
                }
            }

            return event;

        } catch (SQLException e) {
            throw new RuntimeException("Error saving event", e);
        }
    }

    @Override
    public List<Event> searchEvents(String keyword, String category, LocalDate date) {
        StringBuilder sql = new StringBuilder("SELECT * FROM events WHERE published = TRUE");
        List<Object> params = new ArrayList<>();

        if (keyword != null && keyword.trim().length() >= 3) {
            sql.append(" AND (LOWER(title) LIKE ? OR LOWER(event_description) LIKE ? OR LOWER(club) LIKE ?)");
            String pattern = "%" + keyword.toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(category) = ?");
            params.add(category.toLowerCase());
        }

        if (date != null) {
            sql.append(" AND CAST(event_date AS DATE) = ?");
            params.add(Date.valueOf(date));
        }

        sql.append(" ORDER BY event_date ASC");

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = statement.executeQuery()) {
                List<Event> events = new ArrayList<>();
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
                return events;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error searching events", e);
        }
    }

    private Event mapRow(ResultSet rs) throws SQLException {
        Event event = new Event();
        event.setId(rs.getLong("event_id"));
        event.setTitle(rs.getString("title"));
        event.setDescription(rs.getString("event_description"));
        event.setClub(rs.getString("club"));
        event.setCategory(rs.getString("category"));
        event.setLocation(rs.getString("event_location"));
        event.setDate(rs.getTimestamp("event_date").toLocalDateTime());
        event.setPublished(rs.getBoolean("published"));
        event.setCreatedBy(rs.getString("created_by"));
        return event;
    }

    @Override
    public Event updateEvent(Event event) {
        String sql = """
                UPDATE events SET
                    title = ?,
                    event_description = ?,
                    club = ?,
                    category = ?,
                    event_location = ?,
                    event_date = ?,
                    published = ?
                WHERE event_id = ?
                """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, event.getTitle());
            statement.setString(2, event.getDescription());
            statement.setString(3, event.getClub());
            statement.setString(4, event.getCategory());
            statement.setString(5, event.getLocation());
            statement.setTimestamp(6, Timestamp.valueOf(event.getDate()));
            statement.setBoolean(7, Boolean.TRUE.equals(event.getPublished()));
            statement.setLong(8, event.getId());

            int rowsUpdated = statement.executeUpdate();
            if (rowsUpdated == 0) {
                throw new SQLException("Failed to update event: " + event);
            }

            return event;

        } catch (SQLException e) {
            throw new RuntimeException("Error updating event", e);
        }
    }

    @Override
    public boolean deleteEvent(Long id) {
        String deleteFeedbackSql = """
                DELETE FROM feedback WHERE event_id = ?
                """;

        String deleteEventSql = """
                DELETE FROM events WHERE event_id = ?
                """;

        try (Connection connection = dataSource.getConnection()) {
            // Start a transaction to ensure both operations succeed or fail together
            connection.setAutoCommit(false);

            try {
                // First, delete all feedback for this event
                try (PreparedStatement feedbackStatement = connection.prepareStatement(deleteFeedbackSql)) {
                    feedbackStatement.setLong(1, id);
                    feedbackStatement.executeUpdate();
                }

                // Then, delete the event
                try (PreparedStatement eventStatement = connection.prepareStatement(deleteEventSql)) {
                    eventStatement.setLong(1, id);

                    int rowsDeleted = eventStatement.executeUpdate();
                    if (rowsDeleted == 0) {
                        throw new SQLException("Failed to delete event: " + id);
                    }
                }

                // Commit the transaction if both operations succeeded
                connection.commit();
                return true;

            } catch (SQLException e) {
                // Rollback the transaction if anything went wrong
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error deleting event and associated feedback", e);
        }
    }

    @Override
    public List<Event> findUpcomingEvents(int limit) {
        String sql = """
                    SELECT *
                    FROM events
                    WHERE event_date >= CURRENT_TIMESTAMP AND published = TRUE
                    ORDER BY event_date ASC
                    LIMIT ?
                """;

        List<Event> events = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, limit);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error fetching upcoming events (limit=" + limit + ")", e);
        }

        return events;
    }

    @Override
    public List<Event> findUnpublishedEvents(String username) {
        if (username == null || username.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String sql = """
                    SELECT * FROM EVENTS
                    WHERE PUBLISHED = false and CREATED_BY = ?
                    ORDER BY EVENT_DATE ASC
                """;

        List<Event> events = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error fetching unpublished events for: " + username, e);
        }

        return events;
    }

    @Override
    public Feedback createAndSaveEventFeedback(Feedback feedback) {
        String sql = """
                INSERT INTO feedback
                (event_id, username, comments, rating)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, feedback.getEventID());
            statement.setString(2, feedback.getUser());
            statement.setString(3, feedback.getComments());
            statement.setInt(4, feedback.getRating());

            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to save event feedback: " + feedback);
            }

            return feedback;

        } catch (SQLException e) {
            throw new RuntimeException("Error saving event feedback", e);
        }
    }

    @Override
    public boolean userHasSubmittedFeedback(Long eventId, String username) {
        String sql = "SELECT COUNT(*) FROM feedback WHERE event_id = ? AND username = ?";

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            statement.setString(2, username);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error checking if user has submitted feedback", e);
        }

        return false;
    }
}
