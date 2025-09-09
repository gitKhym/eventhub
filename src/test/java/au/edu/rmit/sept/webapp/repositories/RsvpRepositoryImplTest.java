package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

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
    void saveRsvp_returns_id() {
        long eventId = insertDummyEvent(
                "Test Event", "Seeded by test", "RAS", "Trip",
                "RMIT City", LocalDateTime.now().plusDays(7), true);

        Rsvp saved = insertRsvp(eventId,
                "Mickey Mouse", "clubhouse@disney.com", "GOING", LocalDateTime.now());

        assertNotNull(saved.getRsvpId());
        assertTrue(saved.getRsvpId() > 0);
    }


    @Test
    void findById_should_returnNull_when_not_available(){
        Rsvp id = this.repo.findById(10L);
        assertNull(id);
    }

    @Test
    void findById_should_returnRSVP_when_available() {
        long eventId = insertDummyEvent(
                "Test Event", "Seeded by test", "RAS", "Trip",
                "RMIT City", LocalDateTime.now().plusDays(7), true);

        insertRsvp(eventId, "Mickey Mouse", "clubhouse@disney.com", "GOING", LocalDateTime.now());

        Rsvp donald = insertRsvp(eventId, "Donald Duck", "donald@disney.com", "INTERESTED", LocalDateTime.now());

        Rsvp found = repo.findById(donald.getRsvpId());
        assertNotNull(found);
        assertEquals(donald.getRsvpId(), found.getRsvpId());
        assertEquals("Donald Duck", found.getAttendeeName());
    }

    @Test
    void findAll_should_returnAll_andBeSortedByTimeDesc() {
        long eventId = insertDummyEvent(
                "T1", "desc", "Club", "Cat", "Loc",
                LocalDateTime.now().plusDays(1), true);

        Rsvp r1 = insertRsvp(eventId, "A One", "a@x.com", "GOING", LocalDateTime.now().minusDays(1));
        Rsvp r2 = insertRsvp(eventId, "B Two", "b@x.com", "GOING", LocalDateTime.now());
        Rsvp r3 = insertRsvp(eventId, "C Three", "c@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));

        List<Rsvp> all = repo.findAll();
        assertEquals(3, all.size());
        assertEquals(r2.getRsvpId(), all.get(0).getRsvpId()); // newest first
        assertEquals(r3.getRsvpId(), all.get(1).getRsvpId());
        assertEquals(r1.getRsvpId(), all.get(2).getRsvpId());
}

    @Test
    void findByFilters_queryOnly_should_matchNameOrEmail_caseInsensitive() {
    long eventId = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true);

    insertRsvp(eventId, "Alice Cooper", "alice@x.com", "GOING", LocalDateTime.now());
    insertRsvp(eventId, "Bob Builder", "bob@x.com", "INTERESTED", LocalDateTime.now());

    
    List<Rsvp> results = repo.findByFilters("ali", null);
    assertEquals(1, results.size());
    assertEquals("Alice Cooper", results.get(0).getAttendeeName());
}
    
    @Test
    void findByFilters_statusOnly_should_matchExactStatus() {
    long eventId = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true);

    insertRsvp(eventId, "Carl", "carl@x.com", "GOING", LocalDateTime.now());
    insertRsvp(eventId, "Dana", "dana@x.com", "INTERESTED", LocalDateTime.now());

    List<Rsvp> results = repo.findByFilters("", "GOING");
    assertEquals(1, results.size());
    assertEquals("Carl", results.get(0).getAttendeeName());
}
    
    private Rsvp insertRsvp(long eventId, String name, String email, String status, LocalDateTime at) {
        Rsvp r = new Rsvp();
        r.setEventId(eventId);
        r.setAttendeeName(name);
        r.setAttendeeEmail(email);
        r.setRsvpStatus(status);
        r.setRsvpAt(at);
        return repo.saveRsvp(r);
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

}