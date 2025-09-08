package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import au.edu.rmit.sept.webapp.models.Rsvp;

@SpringBootTest
public class RsvpRepositoryImplTest {
    
    @Autowired
    private Flyway flyway;

    @Autowired
    DataSource source;

    RsvpRepository repo;

    @BeforeEach
    private void setUp() {
        flyway.migrate();
        repo = new RsvpRepositoryImpl(source);
    }

    @AfterEach
    private void tearDown() {
        flyway.clean();
    }

    @Test
    void saveRsvp_should_persist_and_return_generated_id() {
        long eventId = insertDummyEvent(
                "Test Event",
                "Seeded by test",
                "RAS",
                "Trip",
                "RMIT City",
                LocalDateTime.now().plusDays(7),
                true);

        int before = countRsvps();

        Rsvp r = new Rsvp();
        r.setEventId(eventId);
        r.setAttendeeName("Mickey Mouse");
        r.setAttendeeEmail("clubhouse@disney.com");
        r.setRsvpStatus("GOING");
        r.setRsvpAt(LocalDateTime.now()); 

        Rsvp saved = repo.saveRsvp(r);

        assertNotNull(saved.getRsvpId(), "Expected generated rsvp_id to be set");
        assertTrue(saved.getRsvpId() > 0, "Generated rsvp_id should be positive");

        assertEquals(before + 1, countRsvps());

        var dbRow = findById(saved.getRsvpId());
        assertNotNull(dbRow, "Row not found after insert");

        assertEquals(eventId, dbRow.eventId);
        assertEquals("Mickey Mouse", dbRow.attendeeName);
        assertEquals("clubhouse@disney.com", dbRow.attendeeEmail);
        assertEquals("GOING", dbRow.rsvpStatus);
    }


    private long insertDummyEvent(String title,
            String description,
            String club,
            String category,
            String location,
            LocalDateTime date,
            boolean published) {
        String sql = """
                INSERT INTO events
                (title, event_description, club, category, event_location, event_date, published)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (var con = source.getConnection();
                var ps = con.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, title);
            ps.setString(2, description);
            ps.setString(3, club);
            ps.setString(4, category);
            ps.setString(5, location);
            ps.setTimestamp(6, Timestamp.valueOf(date));
            ps.setBoolean(7, published);

            int rows = ps.executeUpdate();
            if (rows == 0)
                throw new SQLException("Failed to insert dummy event");

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1); 
                }
            }
            throw new SQLException("No event_id returned for dummy event");
        } catch (SQLException e) {
            throw new RuntimeException("insertDummyEvent failed", e);
        }
    }

    private int countRsvps() {
        String sql = "SELECT COUNT(*) FROM rsvps";
        try (var con = source.getConnection();
                var ps = con.prepareStatement(sql);
                var rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new RuntimeException("countRsvps failed", e);
        }
    }

    private static class RsvpRow {
        long eventId;
        String attendeeName;
        String attendeeEmail;
        String rsvpStatus;
    }

    private RsvpRow findById(Long rsvpId) {
        String sql = """
                SELECT event_id, attendee_name, attendee_email, rsvp_status
                FROM rsvps WHERE rsvp_id = ?
                """;
        try (var con = source.getConnection();
                var ps = con.prepareStatement(sql)) {
            ps.setLong(1, rsvpId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next())
                    return null;
                RsvpRow row = new RsvpRow();
                row.eventId = rs.getLong("event_id");
                row.attendeeName = rs.getString("attendee_name");
                row.attendeeEmail = rs.getString("attendee_email");
                row.rsvpStatus = rs.getString("rsvp_status");
                return row;
            }
        } catch (SQLException e) {
            throw new RuntimeException("findById failed", e);
        }
    }
}
