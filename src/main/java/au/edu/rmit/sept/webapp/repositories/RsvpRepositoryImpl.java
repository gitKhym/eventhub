package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Rsvp;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.datasource.init.UncategorizedScriptException;

@Repository
public class RsvpRepositoryImpl implements RsvpRepository {
    private final DataSource source;
    private static int nextId = 1;

    public RsvpRepositoryImpl(DataSource source) {
        this.source = source;
    }

    @Override
    public List<Rsvp> findAll() {
        List<Rsvp> rsvps = new ArrayList<>();
        String sql = "SELECT * FROM rsvps ORDER BY rsvp_at DESC";
        try (Connection connection = this.source.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet res = statement.executeQuery()) {
            
            while (res.next()) {
                Rsvp rsvp = mapResultSetToRsvp(res);
                rsvps.add(rsvp);
            }
            return rsvps;
            
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all rsvps", e);
        }
    }

    @Override
    public Rsvp findById(Long id) {
        String sql = "SELECT * FROM rsvps WHERE rsvp_id = ?";
        try (Connection connection = this.source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet res = statement.executeQuery()) {
                if (res.next()) {
                    return mapResultSetToRsvp(res);
                } else {
                    return null;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding rsvp with id " + id, e);
        }
    }

    @Override
    public Rsvp saveRsvp(Rsvp rsvp) {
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
        String sql = "SELECT * FROM rsvps WHERE event_id = ?";
        try (Connection connection = this.source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            try (ResultSet res = statement.executeQuery()) {
                while (res.next()) {
                    Rsvp rsvp = mapResultSetToRsvp(res);
                    rsvps.add(rsvp);
                }
                return rsvps;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding rsvps for event id " + eventId, e);
        }
    }

    private Rsvp mapResultSetToRsvp(ResultSet res) throws SQLException {
        Rsvp rsvp = new Rsvp();
        rsvp.setRsvpId(res.getLong("rsvp_id"));
        rsvp.setEventId(res.getLong("event_id"));
        rsvp.setAttendeeName(res.getString("attendee_name"));
        rsvp.setAttendeeEmail(res.getString("attendee_email"));
        rsvp.setRsvpStatus(res.getString("rsvp_status"));
        
        Timestamp timestamp = res.getTimestamp("rsvp_at");
        rsvp.setRsvpAt(timestamp != null ? timestamp.toLocalDateTime() : null);
        
        return rsvp;
    }
}
