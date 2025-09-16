package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;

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
                "RMIT City", LocalDateTime.now().plusDays(7), true, "tester");

        Rsvp saved = insertRsvp(eventId,
                "Mickey Mouse", "clubhouse@disney.com", "GOING", LocalDateTime.now());

        assertNotNull(saved.getRsvpId());
        assertTrue(saved.getRsvpId() > 0);
    }

    @Test
    void findById_should_returnNull_when_not_available() {
        Rsvp id = this.repo.findById(10L);
        assertNull(id);
    }

    @Test
    void findById_should_returnRSVP_when_available() {
        long eventId = insertDummyEvent(
                "Test Event", "Seeded by test", "RAS", "Trip",
                "RMIT City", LocalDateTime.now().plusDays(7), true, "tester");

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
                LocalDateTime.now().plusDays(1), true, "tester");

        Rsvp r1 = insertRsvp(eventId, "A One", "a@x.com", "GOING", LocalDateTime.now().minusDays(1));
        Rsvp r2 = insertRsvp(eventId, "B Two", "b@x.com", "GOING", LocalDateTime.now());
        Rsvp r3 = insertRsvp(eventId, "C Three", "c@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));

        List<Rsvp> all = repo.findAll();
        assertEquals(3, all.size());
        assertEquals(r2.getRsvpId(), all.get(0).getRsvpId()); 
        assertEquals(r3.getRsvpId(), all.get(1).getRsvpId());
        assertEquals(r1.getRsvpId(), all.get(2).getRsvpId());
    }

    @Test
    void findByFilters_queryOnly_should_matchNameOrEmail_caseInsensitive() {
        long eventId = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");

        insertRsvp(eventId, "Alice Cooper", "alice@x.com", "GOING", LocalDateTime.now());
        insertRsvp(eventId, "Bob Builder", "bob@x.com", "INTERESTED", LocalDateTime.now());

        List<Rsvp> results = repo.findByFilters("ali", null);
        assertEquals(1, results.size());
        assertEquals("Alice Cooper", results.get(0).getAttendeeName());
    }

    @Test
    void findByFilters_statusOnly_should_matchExactStatus() {
        long eventId = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");

        insertRsvp(eventId, "Carl", "carl@x.com", "GOING", LocalDateTime.now());
        insertRsvp(eventId, "Dana", "dana@x.com", "INTERESTED", LocalDateTime.now());

        List<Rsvp> results = repo.findByFilters("", "GOING");
        assertEquals(1, results.size());
        assertEquals("Carl", results.get(0).getAttendeeName());
    }

    private Rsvp insertRsvp(long eventId, String name, String email, String status, LocalDateTime at) {       
         try (var con = source.getConnection();
                var ps = con.prepareStatement(
                        "MERGE INTO users (username, email, password, role) KEY(username) VALUES (?, ?, ?, 'USER')")) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, "testpass");
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to upsert test user for RSVP", e);
        }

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
            boolean published,
            String createdBy) {

        try (var con = source.getConnection();
                var ps = con.prepareStatement(
                        "MERGE INTO users (username, email, password, role) KEY(username) VALUES (?, ?, ?, 'USER')")) {
            ps.setString(1, createdBy);
            ps.setString(2, createdBy + "@test.local");
            ps.setString(3, "testpass");
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("ensure organiser user failed", e);
        }

        String sql = """
                INSERT INTO events
                (title, event_description, club, category, event_location, event_date, published, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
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
            ps.setString(8, createdBy);

            int rows = ps.executeUpdate();
            if (rows == 0)
                throw new SQLException("Failed to insert dummy event");

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next())
                    return keys.getLong(1);
            }
            throw new SQLException("No event_id returned for dummy event");
        } catch (SQLException e) {
            throw new RuntimeException("insertDummyEvent failed", e);
        }
    }

    @Test
    void findByEventId_should_returnOnlyThisEventsRsvps_sortedDesc() {
        long e1 = insertDummyEvent("E1", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        long e2 = insertDummyEvent("E2", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "tester");

        Rsvp a1 = insertRsvp(e1, "Ann", "ann@x.com", "GOING", LocalDateTime.now().minusHours(2));
        Rsvp a2 = insertRsvp(e1, "Ben", "ben@x.com", "INTERESTED", LocalDateTime.now());
        insertRsvp(e2, "Cam", "cam@x.com", "GOING", LocalDateTime.now().minusHours(1)); // other event

        List<Rsvp> list = repo.findByEventId(e1);
        assertEquals(2, list.size());
        assertEquals(a2.getRsvpId(), list.get(0).getRsvpId());
        assertEquals(a1.getRsvpId(), list.get(1).getRsvpId());
    }

    @Test
    void existsRsvp_should_returnTrue_thenFalse_afterDelete() {
        long e = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        insertRsvp(e, "Zed", "zed@x.com", "GOING", LocalDateTime.now());

        assertTrue(repo.existsRsvp(e, "zed@x.com"));

        repo.deleteRsvp(e, "zed@x.com");
        assertTrue(!repo.existsRsvp(e, "zed@x.com"));
    }

    @Test
    void updateRsvp_should_changeStatus_andTimestamp() {
        long e = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        Rsvp r = insertRsvp(e, "Ivy", "ivy@x.com", "INTERESTED", LocalDateTime.now().minusDays(1));

        LocalDateTime newTime = LocalDateTime.now();
        r.setRsvpStatus("GOING");
        r.setRsvpAt(newTime);
        repo.updateRsvp(r);

        Rsvp fetched = repo.findByEventAndEmail(e, "ivy@x.com");
        assertNotNull(fetched);
        assertEquals("GOING", fetched.getRsvpStatus());
        assertEquals(newTime.withNano(0), fetched.getRsvpAt().withNano(0));
    }

    @Test
    void findByEventAndEmail_should_returnNull_when_missing() {
        long e = insertDummyEvent("E", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        insertRsvp(e, "Tom", "tom@x.com", "GOING", LocalDateTime.now());
        Rsvp none = repo.findByEventAndEmail(e, "nope@x.com");
        assertNull(none);
    }

    @Test
    void findByOrganiser_should_returnOnlyRsvps_forTheirEvents_sortedDesc() {
        long e1 = insertDummyEvent("A", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "org1");
        long e2 = insertDummyEvent("B", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "org1");
        long e3 = insertDummyEvent("C", "d", "c", "k", "loc", LocalDateTime.now().plusDays(3), true, "org2");

        Rsvp r1 = insertRsvp(e1, "Al", "al@x.com", "GOING", LocalDateTime.now().minusHours(3));
        Rsvp r2 = insertRsvp(e2, "Bo", "bo@x.com", "INTERESTED", LocalDateTime.now());
        insertRsvp(e3, "Ci", "ci@x.com", "GOING", LocalDateTime.now().minusHours(1)); // different organiser

        List<Rsvp> mine = repo.findByOrganiser("org1");
        assertEquals(2, mine.size());
        assertEquals(r2.getRsvpId(), mine.get(0).getRsvpId());
        assertEquals(r1.getRsvpId(), mine.get(1).getRsvpId());
    }

    @Test
    void findByOrganiserAndFilters_should_apply_q_and_status_caseInsensitive() {
        long e1 = insertDummyEvent("A", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "orgX");
        long e2 = insertDummyEvent("B", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "orgX");

        insertRsvp(e1, "Alice Smith", "alice@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e2, "ALAN Turing", "alan@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));
        insertRsvp(e2, "Bob", "bob@x.com", "GOING", LocalDateTime.now().minusHours(2));

        List<Rsvp> filtered = repo.findByOrganiserAndFilters("orgX", "Al", "GOING");
        assertEquals(1, filtered.size());
        assertEquals("Alice Smith", filtered.get(0).getAttendeeName());
    }
}
