package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Tag;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class EventRepositoryImpl implements EventRepository {

    private final DataSource dataSource;

    public EventRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Event> findAll() {
        String sql = "SELECT * FROM events WHERE published = TRUE AND deleted = FALSE ORDER BY event_date ASC";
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
        String sql = "SELECT * FROM events WHERE event_id = ? AND deleted = FALSE";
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
    public Event findByIdIncludingDeleted(Long id) {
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
            throw new RuntimeException("Error finding event (including deleted) with id " + id, e);
        }
        return null;
    }

    @Override
    public Event saveEvent(Event event) {
        String sql = """
                INSERT INTO events
                (title, event_description, club, category, event_location, event_date, published, created_by, is_restricted, cost, deleted, deleted_by, deletion_reason)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, event.getTitle());
                    statement.setString(2, event.getDescription());
                    statement.setString(3, event.getClub());
                    statement.setString(4, event.getCategory());
                    statement.setString(5, event.getLocation());
                    statement.setTimestamp(6, Timestamp.valueOf(event.getDate()));
                    statement.setBoolean(7, Boolean.TRUE.equals(event.getPublished()));
                    statement.setString(8, event.getCreatedBy());
                    statement.setBoolean(9, event.isRestricted());
                    statement.setBigDecimal(10, event.getCost());
                    statement.setBoolean(11, event.getDeleted());
                    statement.setString(12, event.getDeletedBy());
                    statement.setString(13, event.getDeletionReason());

                    int rowsInserted = statement.executeUpdate();
                    if (rowsInserted == 0) {
                        throw new SQLException("Failed to create event: " + event);
                    }

                    try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            event.setId(generatedKeys.getLong(1));
                        }
                    }
                }

                if (event.getTags() != null) {
                    for (Tag tag : event.getTags()) {
                        Tag savedTag = saveTag(connection, tag);
                        linkTagToEvent(connection, event.getId(), savedTag.getId());
                    }
                }
                connection.commit();
                return event;

            } catch (SQLException e) {
                connection.rollback();
                throw new RuntimeException("Error saving event", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for saving event", e);
        }
    }

    @Override
    public List<Event> searchEvents(String keyword, String category, LocalDate date) {
        StringBuilder sql = new StringBuilder("SELECT * FROM events WHERE published = TRUE AND deleted = FALSE");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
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
        event.setRestricted(rs.getBoolean("is_restricted"));
        event.setDeleted(rs.getBoolean("deleted"));
        event.setDeletedBy(rs.getString("deleted_by"));
        event.setDeletionReason(rs.getString("deletion_reason"));

        BigDecimal cost = rs.getBigDecimal("cost");
        if (rs.wasNull()) {
            cost = BigDecimal.ZERO;
        }
        event.setCost(cost);
        event.setTags(findTagsByEventId(event.getId()));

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
                    published = ?,
                    is_restricted = ?,
                    cost = ?,
                    deleted = ?,
                    deleted_by = ?,
                    deletion_reason = ?
                WHERE event_id = ?
                """;

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {

                    statement.setString(1, event.getTitle());
                    statement.setString(2, event.getDescription());
                    statement.setString(3, event.getClub());
                    statement.setString(4, event.getCategory());
                    statement.setString(5, event.getLocation());
                    statement.setTimestamp(6, Timestamp.valueOf(event.getDate()));
                    statement.setBoolean(7, Boolean.TRUE.equals(event.getPublished()));
                    statement.setBoolean(8, event.isRestricted());
                    statement.setBigDecimal(9, event.getCost());
                    statement.setBoolean(10, event.getDeleted());
                    statement.setString(11, event.getDeletedBy());
                    statement.setString(12, event.getDeletionReason());
                    statement.setLong(13, event.getId());

                    int rowsUpdated = statement.executeUpdate();
                    if (rowsUpdated == 0) {
                        throw new SQLException("Failed to update event: " + event);
                    }
                }

                unlinkAllTagsFromEvent(connection, event.getId());
                if (event.getTags() != null) {
                    for (Tag tag : event.getTags()) {
                        Tag savedTag = saveTag(connection, tag);
                        linkTagToEvent(connection, event.getId(), savedTag.getId());
                    }
                }
                connection.commit();
                return event;

            } catch (SQLException e) {
                connection.rollback();
                throw new RuntimeException("Error updating event", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for updating event", e);
        }
    }

    @Override
    public boolean deleteEvent(Long id) {
        String deleteFeedbackSql = "DELETE FROM feedback WHERE event_id = ?";
        String deleteRsvpSql = "DELETE from rsvps WHERE event_id = ?";
        String deleteTagsSql = "DELETE from event_tags WHERE event_id = ?";
        String deleteEventSql = "DELETE FROM events WHERE event_id = ?";

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement feedbackStatement = connection.prepareStatement(deleteFeedbackSql)) {
                    feedbackStatement.setLong(1, id);
                    feedbackStatement.executeUpdate();
                }
                try (PreparedStatement rsvpsStatement = connection.prepareStatement(deleteRsvpSql)) {
                    rsvpsStatement.setLong(1, id);
                    rsvpsStatement.executeUpdate();
                }
                try (PreparedStatement tagsStatement = connection.prepareStatement(deleteTagsSql)) {
                    tagsStatement.setLong(1, id);
                    tagsStatement.executeUpdate();
                }
                try (PreparedStatement eventStatement = connection.prepareStatement(deleteEventSql)) {
                    eventStatement.setLong(1, id);
                    int rowsDeleted = eventStatement.executeUpdate();
                    if (rowsDeleted == 0) {
                        throw new SQLException("Failed to delete event: " + id);
                    }
                }
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting event and associated data", e);
        }
    }

    @Override
    public List<Event> findUnpublishedEvents(String username) {
        if (username == null || username.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String sql = "SELECT * FROM events WHERE PUBLISHED = false and deleted = FALSE and CREATED_BY = ? ORDER BY EVENT_DATE ASC";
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
    public List<Event> findByCreator(String username) {
        if (username == null || username.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String sql = "SELECT * FROM events WHERE CREATED_BY = ? ORDER BY EVENT_DATE ASC";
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
            throw new RuntimeException("Error fetching events for creator: " + username, e);
        }
        return events;
    }

    @Override
    public List<Event> findByCategory(String category) {
        StringBuilder sql = new StringBuilder("SELECT * FROM events WHERE published = TRUE");
        List<Object> params = new ArrayList<>();
        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(category) = ?");
            params.add(category.toLowerCase());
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

    @Override
    public boolean deleteEventAsAdmin(Long id, String adminUsername, String reason) {
        String sql = "UPDATE events SET deleted = TRUE, deleted_by = ?, deletion_reason = ? WHERE event_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, adminUsername);
            statement.setString(2, reason);
            statement.setLong(3, id);
            int rowsUpdated = statement.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error marking event " + id + " as deleted by admin " + adminUsername, e);
        }
    }

    @Override
    public List<Event> findAllIncludingAdminDeleted() {
        String sql = "SELECT * FROM events WHERE published = true ORDER BY event_date ASC";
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
    public Set<Tag> findTagsByEventId(Long eventId) {
        try (Connection connection = dataSource.getConnection()) {
            return findTagsByEventId(connection, eventId);
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for finding tags by event id", e);
        }
    }

    private Set<Tag> findTagsByEventId(Connection connection, Long eventId) {
        String sql = "SELECT t.id, t.name FROM tags t JOIN event_tags et ON t.id = et.tag_id WHERE et.event_id = ?";
        Set<Tag> tags = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tags.add(mapTagRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding tags for event: " + eventId, e);
        }
        return tags;
    }

    @Override
    public Tag saveTag(Tag tag) {
        try (Connection connection = dataSource.getConnection()) {
            return saveTag(connection, tag);
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for saving tag", e);
        }
    }

    private Tag saveTag(Connection connection, Tag tag) {
        Tag existingTag = findTagByName(connection, tag.getName());
        if (existingTag != null) {
            return existingTag;
        }
        String sql = "INSERT INTO tags (name) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, tag.getName());
            statement.executeUpdate();
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    tag.setId(generatedKeys.getLong(1));
                }
            }
            return tag;
        } catch (SQLException e) {
            throw new RuntimeException("Error saving tag", e);
        }
    }

    @Override
    public void linkTagToEvent(Long eventId, Long tagId) {
        try (Connection connection = dataSource.getConnection()) {
            linkTagToEvent(connection, eventId, tagId);
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for linking tag", e);
        }
    }

    private void linkTagToEvent(Connection connection, Long eventId, Long tagId) {
        String sql = "INSERT INTO event_tags (event_id, tag_id) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            statement.setLong(2, tagId);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (!e.getMessage().contains("Duplicate entry")) {
                throw new RuntimeException("Error linking tag to event", e);
            }
        }
    }

    @Override
    public void unlinkAllTagsFromEvent(Long eventId) {
        try (Connection connection = dataSource.getConnection()) {
            unlinkAllTagsFromEvent(connection, eventId);
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for unlinking tags", e);
        }
    }

    private void unlinkAllTagsFromEvent(Connection connection, Long eventId) {
        String sql = "DELETE FROM event_tags WHERE event_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error unlinking tags from event", e);
        }
    }

    @Override
    public Tag findTagByName(String name) {
        try (Connection connection = dataSource.getConnection()) {
            return findTagByName(connection, name);
        } catch (SQLException e) {
            throw new RuntimeException("Error getting connection for finding tag by name", e);
        }
    }

    private Tag findTagByName(Connection connection, String name) {
        String sql = "SELECT * FROM tags WHERE name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapTagRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding tag by name: " + name, e);
        }
        return null;
    }

    @Override
    public List<Event> findEventsByTagIds(Set<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return new ArrayList<>();
        }

        String sql = "SELECT * FROM events WHERE event_id IN (SELECT DISTINCT event_id FROM event_tags WHERE tag_id IN (";
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < tagIds.size(); i++) {
            placeholders.append("?");
            if (i < tagIds.size() - 1) {
                placeholders.append(",");
            }
        }
        sql += placeholders.toString() + "))";

        List<Event> events = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            int i = 1;
            for (Long tagId : tagIds) {
                statement.setLong(i++, tagId);
            }

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding events by tag ids", e);
        }
        return events;
    }

    private Tag mapTagRow(ResultSet rs) throws SQLException {
        Tag tag = new Tag();
        tag.setId(rs.getLong("id"));
        tag.setName(rs.getString("name"));
        return tag;
    }
}
