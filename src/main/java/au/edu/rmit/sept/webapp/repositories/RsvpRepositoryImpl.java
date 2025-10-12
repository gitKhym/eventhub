package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.models.Event;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

import org.springframework.jdbc.datasource.init.UncategorizedScriptException;
import au.edu.rmit.sept.webapp.models.Tag;

@Repository
public class RsvpRepositoryImpl implements RsvpRepository {
    private final DataSource source;

    public RsvpRepositoryImpl(DataSource source) {
        this.source = source;
    }

    @Override
    public List<Rsvp> findAll() {
        List<Rsvp> rsvps = new ArrayList<>();
        String sql = """
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    ORDER BY r.rsvp_at DESC
                """;
        try (Connection connection = this.source.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet res = statement.executeQuery()) {

            while (res.next())
                rsvps.add(mapResultSetToRsvp(res));
            return rsvps;

        } catch (SQLException e) {
            throw new RuntimeException("Error finding all rsvps", e);
        }
    }

    @Override
    public Rsvp findById(Long id) {
        String sql = """
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE r.rsvp_id = ?
                """;
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapResultSetToRsvp(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding rsvp with id " + id, e);
        }
    }

    @Override
    public Rsvp saveRsvp(Rsvp rsvp) {
        if (existsRsvp(rsvp.getEventId(), rsvp.getAttendeeEmail())) {
            return updateRsvp(rsvp);
        }

        String sql = "INSERT INTO rsvps (event_id, attendee_name, attendee_email, rsvp_status, rsvp_at) VALUES (?, ?, ?, ?, ?)";
        try {
            Connection connection = this.source.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);

            statement.setLong(1, rsvp.getEventId());
            statement.setString(2, rsvp.getAttendeeName());
            statement.setString(3, rsvp.getAttendeeEmail());
            statement.setString(4, rsvp.getRsvpStatus());
            statement.setTimestamp(5, Timestamp.valueOf(rsvp.getRsvpAt()));

            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to create RSVP: " + rsvp);
            }

            ResultSet generatedKeys = statement.getGeneratedKeys();
            if (generatedKeys.next()) {
                rsvp.setRsvpId(generatedKeys.getLong(1));
            }

            connection.close();
            return rsvp;

        } catch (SQLException e) {
            throw new UncategorizedScriptException("Error saving rsvp", e);
        }
    }

    public List<Rsvp> findByEventId(Long eventId) {
        List<Rsvp> rsvps = new ArrayList<>();
        String sql = """
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE r.event_id = ?
                    ORDER BY r.rsvp_at DESC
                """;
        try (Connection connection = this.source.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            try (ResultSet res = statement.executeQuery()) {
                while (res.next())
                    rsvps.add(mapResultSetToRsvp(res));
                return rsvps;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding rsvps for event id " + eventId, e);
        }
    }

    @Override
    public List<Rsvp> findByFilters(String q, String status) {
        StringBuilder sql = new StringBuilder("""
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(r.attendee_name) LIKE ? OR LOWER(r.attendee_email) LIKE ?) ");
            String like = "%" + q.toLowerCase().trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.rsvp_status = ? ");
            params.add(status.trim());
        }
        sql.append(" ORDER BY r.rsvp_at DESC");

        try (Connection c = this.source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                List<Rsvp> rsvps = new ArrayList<>();
                while (rs.next())
                    rsvps.add(mapResultSetToRsvp(rs));
                return rsvps;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error filtering rsvps", e);
        }
    }

    private Rsvp mapResultSetToRsvp(ResultSet res) throws SQLException {
        Rsvp rsvp = new Rsvp();
        rsvp.setRsvpId(res.getLong("rsvp_id"));
        rsvp.setEventId(res.getLong("event_id"));
        rsvp.setAttendeeName(res.getString("attendee_name"));
        rsvp.setAttendeeEmail(res.getString("attendee_email"));
        rsvp.setRsvpStatus(res.getString("rsvp_status"));
        rsvp.setQrCode(res.getBytes("qr_code"));
        rsvp.setAttended(res.getBoolean("attended"));

        Timestamp ts = res.getTimestamp("rsvp_at");
        rsvp.setRsvpAt(ts != null ? ts.toLocalDateTime() : null);

        try {
            rsvp.setEventTitle(res.getString("event_title"));
        } catch (SQLException ignore) {
        }

        return rsvp;
    }

    @Override

    public boolean existsRsvp(Long eventId, String email) {
        String sql = "SELECT COUNT(*) FROM rsvps WHERE event_id = ? AND attendee_email = ?";
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setString(2, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error checking RSVP for event " + eventId, e);
        }
        return false;
    }

    @Override
    public void deleteRsvp(Long eventId, String email) {
        String deleteTicketsSql = "DELETE FROM tickets WHERE event_id = ? AND username = ?";
        String deleteRsvpSql = "DELETE FROM rsvps WHERE event_id = ? AND attendee_email = ?";

        try (Connection connection = source.getConnection()) {
            // Start transaction
            connection.setAutoCommit(false);

            try {
                // 1. Delete tickets for this RSVP
                try (PreparedStatement ticketStmt = connection.prepareStatement(deleteTicketsSql)) {
                    ticketStmt.setLong(1, eventId);
                    ticketStmt.setString(2, email);
                    ticketStmt.executeUpdate();
                }

                // 2. Delete the RSVP itself
                try (PreparedStatement rsvpStmt = connection.prepareStatement(deleteRsvpSql)) {
                    rsvpStmt.setLong(1, eventId);
                    rsvpStmt.setString(2, email);
                    rsvpStmt.executeUpdate();
                }

                // Commit transaction
                connection.commit();

            } catch (SQLException e) {
                // Rollback if anything fails
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error deleting RSVP and associated tickets for event " + eventId, e);
        }
    }

    @Override
    public Rsvp findByEventAndEmail(Long eventId, String email) {
        String sql = """
                SELECT r.*, e.title AS event_title
                FROM rsvps r
                JOIN events e ON e.event_id = r.event_id
                WHERE r.event_id = ? AND r.attendee_email = ?
                """;
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setString(2, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapResultSetToRsvp(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding RSVP for event " + eventId, e);
        }
    }

    @Override
    public Rsvp updateRsvp(Rsvp rsvp) {
        String sql = "UPDATE rsvps SET rsvp_status = ?, rsvp_at = ?, qr_code = ?, attended = ? WHERE rsvp_id = ?";
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, rsvp.getRsvpStatus());
            ps.setTimestamp(2, Timestamp.valueOf(rsvp.getRsvpAt()));
            ps.setBytes(3, rsvp.getQrCode());
            ps.setBoolean(4, rsvp.isAttended());
            ps.setLong(5, rsvp.getRsvpId());

            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new SQLException("No RSVP found to update with id " + rsvp.getRsvpId());
            }
            return rsvp;
        } catch (SQLException e) {
            throw new RuntimeException("No RSVP found to update with id " + rsvp.getRsvpId(), e);
        }
    }

    @Override
    public List<Rsvp> findByOrganiser(String organiserUsername) {
        String sql = """
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE e.created_by = ?
                    ORDER BY r.rsvp_at DESC
                """;
        List<Rsvp> out = new ArrayList<>();
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, organiserUsername);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    out.add(mapResultSetToRsvp(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new RuntimeException("Error finding RSVPs for organiser " + organiserUsername, e);
        }
    }

    @Override
    public List<Rsvp> findByOrganiserAndFilters(String organiserUsername, String q, String status) {
        StringBuilder sql = new StringBuilder("""
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE e.created_by = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(organiserUsername);

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(r.attendee_name) LIKE ? OR LOWER(r.attendee_email) LIKE ?) ");
            String like = "%" + q.toLowerCase().trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.rsvp_status = ? ");
            params.add(status.trim());
        }
        sql.append(" ORDER BY r.rsvp_at DESC");

        try (Connection c = this.source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++)
                ps.setObject(i + 1, params.get(i));
            List<Rsvp> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    out.add(mapResultSetToRsvp(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new RuntimeException("Error filtering RSVPs for organiser " + organiserUsername, e);
        }
    }

    @Override
    public List<Rsvp> findByOrganiserAndEventIdAndFilters(String organiserUsername, Long eventId, String q,
            String status) {
        StringBuilder sql = new StringBuilder("""
                    SELECT r.*, e.title AS event_title
                    FROM rsvps r
                    JOIN events e ON e.event_id = r.event_id
                    WHERE e.created_by = ? AND r.event_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(organiserUsername);
        params.add(eventId);

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(r.attendee_name) LIKE ? OR LOWER(r.attendee_email) LIKE ?) ");
            String like = "%" + q.toLowerCase().trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.rsvp_status = ? ");
            params.add(status.trim());
        }
        sql.append(" ORDER BY r.rsvp_at DESC");

        try (Connection c = this.source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++)
                ps.setObject(i + 1, params.get(i));
            List<Rsvp> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    out.add(mapResultSetToRsvp(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new RuntimeException("Error filtering RSVPs for organiser " + organiserUsername, e);
        }
    }

    @Override
    public List<Event> findByUserEmail(String email) {
        String sql = """
                    SELECT DISTINCT e.*
                    FROM events e
                    INNER JOIN rsvps r ON e.event_id = r.event_id
                    WHERE LOWER(r.attendee_email) = LOWER(?)
                    AND e.deleted = FALSE
                    ORDER BY e.event_date ASC
                """;

        List<Event> events = new ArrayList<>();

        try (Connection connection = source.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email.trim());

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Event event = mapRow(rs);
                    fetchTagsForEvent(connection, event);
                    events.add(event);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error fetching RSVPed events for: " + email, e);
        }

        return events;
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

    private void fetchTagsForEvent(Connection connection, Event event) throws SQLException {
        String sql = """
                    SELECT t.id, t.name
                    FROM tags t
                    INNER JOIN event_tags et ON t.id = et.tag_id
                    WHERE et.event_id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, event.getId());
            try (ResultSet rs = statement.executeQuery()) {
                Set<Tag> tags = new HashSet<>();
                while (rs.next()) {
                    Tag tag = new Tag();
                    tag.setId(rs.getLong("id"));
                    tag.setName(rs.getString("name"));
                    tags.add(tag);
                }
                event.setTags(tags);
            }
        }
    }

    @Override
    public int countByEventIdAndAttended(Long eventId, boolean attended) {
        String sql = "SELECT count(*) FROM rsvps WHERE event_id = ? AND attended = ?";
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setBoolean(2, attended);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error counting attended RSVPs for event " + eventId, e);
        }
        return 0;
    }

    @Override
    public int countTotalRsvpsByOrganiser(String organiserUsername) {
        String sql = """
            SELECT COUNT(*)
            FROM rsvps r
            JOIN events e ON e.event_id = r.event_id
            WHERE e.created_by = ?
        """;

        try (Connection c = source.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, organiserUsername);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error counting RSVPs for organiser " + organiserUsername, e);
        }

        return 0;
    }
                                              
    @Override
    public void updateAttended(Long eventId, String attendeeEmail, boolean attended) {
        String sql = "UPDATE rsvps SET attended = ? WHERE event_id = ? AND attendee_email = ?";
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, attended);
            ps.setLong(2, eventId);
            ps.setString(3, attendeeEmail);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error updating RSVP.attended for event " + eventId + " and " + attendeeEmail,
                    e);
        }
    }

}
