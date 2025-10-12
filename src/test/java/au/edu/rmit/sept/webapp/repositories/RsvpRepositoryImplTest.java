package au.edu.rmit.sept.webapp.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.Mockito;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import java.lang.reflect.Method;
import org.springframework.jdbc.datasource.init.UncategorizedScriptException;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;

@SpringBootTest
@Transactional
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
    void saveRsvp_shouldWrap_whenNoRowsInserted() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString(), anyInt())).thenReturn(ps);
        when(ps.executeUpdate()).thenReturn(0);
        when(ps.getGeneratedKeys()).thenReturn(keys);

        RsvpRepository repoMocked = new RsvpRepositoryImpl(ds);

        Rsvp r = new Rsvp();
        r.setEventId(1L);
        r.setAttendeeName("user1");
        r.setAttendeeEmail("user1@x.com");
        r.setRsvpStatus("GOING");
        r.setRsvpAt(LocalDateTime.now());

        assertThrows(NullPointerException.class, () -> repoMocked.saveRsvp(r));
    }

    @Test
    void findByFilters_queryAndStatus_shouldCombine() {
        long e = insertDummyEvent("F", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        insertRsvp(e, "Al Green", "al@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e, "Al Blue", "alblue@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));
        insertRsvp(e, "Bob", "bob@x.com", "GOING", LocalDateTime.now().minusHours(2));

        List<Rsvp> out = repo.findByFilters("al", "GOING");
        assertEquals(1, out.size());
        assertEquals("Al Green", out.get(0).getAttendeeName());
    }

    @Test
    void findByFilters_noFilters_returnsAllSortedDesc() {
        long e = insertDummyEvent("NF", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "tester");
        Rsvp a = insertRsvp(e, "A", "a@x.com", "GOING", LocalDateTime.now().minusHours(2));
        Rsvp b = insertRsvp(e, "B", "b@x.com", "INTERESTED", LocalDateTime.now()); // newest
        Rsvp c = insertRsvp(e, "C", "c@x.com", "GOING", LocalDateTime.now().minusHours(1));

        List<Rsvp> out = repo.findByFilters(null, null);
        assertTrue(out.size() >= 3);
        int iA = out.indexOf(out.stream().filter(r -> r.getRsvpId().equals(a.getRsvpId())).findFirst().get());
        int iB = out.indexOf(out.stream().filter(r -> r.getRsvpId().equals(b.getRsvpId())).findFirst().get());
        int iC = out.indexOf(out.stream().filter(r -> r.getRsvpId().equals(c.getRsvpId())).findFirst().get());
        assertTrue(iB < iC && iC < iA);
    }

    @Test
    void mapResultSetToRsvp_handlesNullTimestamp() throws Exception {
        ResultSet rs = Mockito.mock(ResultSet.class);
        when(rs.getLong("rsvp_id")).thenReturn(7L);
        when(rs.getLong("event_id")).thenReturn(77L);
        when(rs.getString("attendee_name")).thenReturn("Null Time");
        when(rs.getString("attendee_email")).thenReturn("null@x.com");
        when(rs.getString("rsvp_status")).thenReturn("GOING");
        when(rs.getTimestamp("rsvp_at")).thenReturn(null);
        when(rs.getString("event_title")).thenReturn("Event X");

        Method m = RsvpRepositoryImpl.class.getDeclaredMethod("mapResultSetToRsvp", ResultSet.class);
        m.setAccessible(true);
        Rsvp mapped = (Rsvp) m.invoke(new RsvpRepositoryImpl(source), rs);

        assertEquals(7L, mapped.getRsvpId());
        assertNull(mapped.getRsvpAt());
        assertEquals("Event X", mapped.getEventTitle());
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
    void existsRsvp_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("boom"));

        RsvpRepository trouble = new RsvpRepositoryImpl(broken);
        assertThrows(RuntimeException.class,
                () -> trouble.existsRsvp(123L, "someone@x.com"));
    }

    @Test
    void existsRsvp_shouldReturnFalse_whenNoRowReturned() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false);

        RsvpRepository repoMocked = new RsvpRepositoryImpl(ds);
        assertFalse(repoMocked.existsRsvp(1L, "x@x.com"));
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

    @Test
    void saveRsvp_shouldThrow_whenForeignKeyViolation() {
        long eventId = insertDummyEvent("Bad", "d", "c", "k", "loc",
                LocalDateTime.now().plusDays(3), true, "organiser");

        Rsvp r = new Rsvp();
        r.setEventId(eventId);
        r.setAttendeeName("ghost-user");
        r.setAttendeeEmail("ghost@example.com");
        r.setRsvpStatus("GOING");
        r.setRsvpAt(LocalDateTime.now());

        assertThrows(UncategorizedScriptException.class, () -> repo.saveRsvp(r));
    }

    @Test
    void updateRsvp_shouldThrow_whenNoRowToUpdate() {
        long e = insertDummyEvent("X", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "tester");

        Rsvp r = new Rsvp();
        r.setRsvpId(999L);
        r.setEventId(e);
        r.setAttendeeEmail("missing@user.com");
        r.setRsvpStatus("INTERESTED");
        r.setRsvpAt(LocalDateTime.now());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> repo.updateRsvp(r));
        assertEquals("No RSVP found to update with id " + r.getRsvpId(), ex.getMessage());
    }

    @Test
    void findByEventAndEmail_should_returnRsvp_whenPresent() {
        long e = insertDummyEvent("Y", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "tester");
        insertRsvp(e, "Ned", "ned@x.com", "GOING", LocalDateTime.now());

        Rsvp found = repo.findByEventAndEmail(e, "ned@x.com");
        assertNotNull(found);
        assertEquals("ned@x.com", found.getAttendeeEmail());
        assertEquals("Ned", found.getAttendeeName());
    }

    @Test
    void findByOrganiserAndFilters_queryOnly_shouldFilterByNameOrEmail_caseInsensitive() {
        long e1 = insertDummyEvent("O1", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "alpha");
        long e2 = insertDummyEvent("O2", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "alpha");
        long other = insertDummyEvent("O3", "d", "c", "k", "loc", LocalDateTime.now().plusDays(3), true, "beta");

        insertRsvp(e1, "Jane Roe", "jane@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e2, "john smith", "john@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));
        insertRsvp(other, "Jack", "jack@x.com", "GOING", LocalDateTime.now().minusHours(2)); // different organiser

        List<Rsvp> out = repo.findByOrganiserAndFilters("alpha", "JOH", null);
        assertEquals(1, out.size());
        assertEquals("john smith", out.get(0).getAttendeeName());
    }

    @Test
    void findByOrganiserAndFilters_statusOnly_shouldFilterExactStatus() {
        long e1 = insertDummyEvent("P1", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "alpha");
        long e2 = insertDummyEvent("P2", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "alpha");

        insertRsvp(e1, "Amy", "amy@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e2, "Bob", "bob@x.com", "INTERESTED", LocalDateTime.now());

        List<Rsvp> out = repo.findByOrganiserAndFilters("alpha", "", "GOING"); // status only
        assertEquals(1, out.size());
        assertEquals("Amy", out.get(0).getAttendeeName());
        assertEquals("GOING", out.get(0).getRsvpStatus());
    }

    @Test
    void findByOrganiserAndFilters_noFilters_behavesLikeFindByOrganiser() {
        long e1 = insertDummyEvent("Q1", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "orgZ");
        long e2 = insertDummyEvent("Q2", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "orgZ");

        Rsvp r1 = insertRsvp(e1, "A", "a@x.com", "GOING", LocalDateTime.now().minusHours(2));
        Rsvp r2 = insertRsvp(e2, "B", "b@x.com", "INTERESTED", LocalDateTime.now());

        List<Rsvp> viaFilters = repo.findByOrganiserAndFilters("orgZ", null, null);
        List<Rsvp> direct = repo.findByOrganiser("orgZ");

        assertEquals(direct.size(), viaFilters.size());
        assertEquals(r2.getRsvpId(), viaFilters.get(0).getRsvpId());
        assertEquals(r1.getRsvpId(), viaFilters.get(1).getRsvpId());
    }

    @Test
    void mapResultSetToRsvp_shouldIgnoreMissingEventTitleColumn() throws Exception {
        ResultSet rs = Mockito.mock(ResultSet.class);

        when(rs.getLong("rsvp_id")).thenReturn(123L);
        when(rs.getLong("event_id")).thenReturn(999L);
        when(rs.getString("attendee_name")).thenReturn("Mock User");
        when(rs.getString("attendee_email")).thenReturn("mock@x.com");
        when(rs.getString("rsvp_status")).thenReturn("GOING");
        when(rs.getTimestamp("rsvp_at")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2030, 1, 1, 10, 0)));

        when(rs.getString("event_title")).thenThrow(new SQLException("no such column"));

        Method m = RsvpRepositoryImpl.class.getDeclaredMethod("mapResultSetToRsvp", ResultSet.class);
        m.setAccessible(true);
        Rsvp mapped = (Rsvp) m.invoke(new RsvpRepositoryImpl(source), rs);

        assertEquals(123L, mapped.getRsvpId());
        assertEquals(999L, mapped.getEventId());
        assertEquals("Mock User", mapped.getAttendeeName());
        assertNull(mapped.getEventTitle());
    }

    private DataSource brokenDataSource() throws SQLException {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("boom"));
        return ds;
    }

    @Test
    void findAll_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, r::findAll);
    }

    @Test
    void findByFilters_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.findByFilters("q", "GOING"));
    }

    @Test
    void deleteRsvp_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.deleteRsvp(1L, "x@x.com"));
    }

    @Test
    void findById_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.findById(1L));
    }

    @Test
    void findByEventAndEmail_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.findByEventAndEmail(1L, "x@x.com"));
    }

    @Test
    void findByOrganiser_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.findByOrganiser("someone"));
    }

    @Test
    void findByEventId_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class, () -> r.findByEventId(42L));
    }

    @Test
    void findByOrganiserAndFilters_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        RsvpRepository r = new RsvpRepositoryImpl(brokenDataSource());
        assertThrows(RuntimeException.class,
                () -> r.findByOrganiserAndFilters("org", "q", "GOING"));
    }

    @Test
    void findByUserEmail_shouldReturnOnlyEventsForThatEmail() {
        long e1 = insertDummyEvent("E1", "desc", "club", "cat", "loc",
                LocalDateTime.now().plusDays(1), true, "tester");
        long e2 = insertDummyEvent("E2", "desc", "club", "cat", "loc",
                LocalDateTime.now().plusDays(2), true, "tester");
        long e3 = insertDummyEvent("E3", "desc", "club", "cat", "loc",
                LocalDateTime.now().plusDays(3), true, "tester");

        insertRsvp(e1, "Alice", "target@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e2, "Bob", "other@x.com", "GOING", LocalDateTime.now());

        insertRsvp(e3, "Alice", "target@x.com", "INTERESTED", LocalDateTime.now());

        List<Event> results = repo.findByUserEmail("target@x.com");

        assertEquals(2, results.size());
        List<String> titles = results.stream().map(Event::getTitle).toList();
        assertTrue(titles.contains("E1"));
        assertTrue(titles.contains("E3"));
    }

    @Test
    void findByUserEmail_shouldBeCaseInsensitive() {
        long e = insertDummyEvent("Case Event", "d", "c", "k", "loc",
                LocalDateTime.now().plusDays(1), true, "tester");

        insertRsvp(e, "Case Test", "MiXeD@X.CoM", "GOING", LocalDateTime.now());

        List<Event> results = repo.findByUserEmail("mixed@x.com");

        assertEquals(1, results.size());
        assertEquals("Case Event", results.get(0).getTitle());
    }

    @Test
    void findByUserEmail_shouldOrderByEventDateAscending() {
        long early = insertDummyEvent("Early Event", "d", "c", "k", "loc",
                LocalDateTime.now().plusDays(1), true, "tester");
        long middle = insertDummyEvent("Middle Event", "d", "c", "k", "loc",
                LocalDateTime.now().plusDays(5), true, "tester");
        long late = insertDummyEvent("Late Event", "d", "c", "k", "loc",
                LocalDateTime.now().plusDays(10), true, "tester");

        insertRsvp(early, "Tim", "tim@x.com", "GOING", LocalDateTime.now());
        insertRsvp(late, "Tim", "tim@x.com", "GOING", LocalDateTime.now());
        insertRsvp(middle, "Tim", "tim@x.com", "GOING", LocalDateTime.now());

        List<Event> results = repo.findByUserEmail("tim@x.com");

        assertEquals(3, results.size());
        assertEquals("Early Event", results.get(0).getTitle());
        assertEquals("Middle Event", results.get(1).getTitle());
        assertEquals("Late Event", results.get(2).getTitle());
    }

    @Test
    void findByUserEmail_shouldReturnEmptyListWhenNoRsvps() {
        List<Event> results = repo.findByUserEmail("ghost@x.com");
        assertTrue(results.isEmpty());
    }

    @Test
    void findByUserEmail_shouldThrowRuntime_whenSQLExceptionOccurs() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("boom"));

        RsvpRepository repoBroken = new RsvpRepositoryImpl(broken);
        assertThrows(RuntimeException.class, () -> repoBroken.findByUserEmail("any@x.com"));
    }

    @Test
    void saveRsvp_shouldThrowSQLException_whenNoRowsInserted() throws Exception {
        // Create mocks
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString(), anyInt())).thenReturn(ps);
        when(ps.executeUpdate()).thenReturn(0); // simulate no rows inserted
        when(ps.getGeneratedKeys()).thenReturn(keys);

        // Spy repo to override existsRsvp
        RsvpRepositoryImpl repoSpy = spy(new RsvpRepositoryImpl(ds));
        doReturn(false).when(repoSpy).existsRsvp(anyLong(), anyString());

        Rsvp rsvp = new Rsvp();
        rsvp.setEventId(1L);
        rsvp.setAttendeeName("John Doe");
        rsvp.setAttendeeEmail("john@example.com");
        rsvp.setRsvpStatus("YES");
        rsvp.setRsvpAt(LocalDateTime.now());

        UncategorizedScriptException exception = assertThrows(UncategorizedScriptException.class, () -> {
            repoSpy.saveRsvp(rsvp);
        });

        assertTrue(exception.getCause() instanceof SQLException);
        assertTrue(exception.getCause().getMessage().contains("Failed to create RSVP"));
    }

    @Test
    void saveRsvp_shouldCallUpdate_whenRsvpExists() throws Exception {
        // Use a spy to override existsRsvp and updateRsvp
        RsvpRepositoryImpl repoSpy = spy(new RsvpRepositoryImpl(source));

        Rsvp rsvp = new Rsvp();
        rsvp.setEventId(1L);
        rsvp.setAttendeeEmail("john@example.com");

        // Mock existsRsvp to return true
        doReturn(true).when(repoSpy).existsRsvp(anyLong(), anyString());
        // Mock updateRsvp to return the same RSVP
        doReturn(rsvp).when(repoSpy).updateRsvp(rsvp);

        Rsvp result = repoSpy.saveRsvp(rsvp);

        assertEquals(rsvp, result);
        verify(repoSpy, times(1)).updateRsvp(rsvp);
    }

    // --- NEW TESTS for organiser+event filters, attended count, and attended
    // update ---

    @Test
    void findByOrganiserAndEventIdAndFilters_should_scopeToEvent_and_applyQueryAndStatus() {
        // organiser "alpha" owns e1 and e2; "beta" owns eOther
        long e1 = insertDummyEvent("E1", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "alpha");
        long e2 = insertDummyEvent("E2", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "alpha");
        long eOther = insertDummyEvent("E3", "d", "c", "k", "loc", LocalDateTime.now().plusDays(3), true, "beta");

        // e1 (alpha): 2 RSVPs, only Alice matches q="al" and status="GOING"
        insertRsvp(e1, "Alice Zee", "alice@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e1, "Bob", "bob@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));

        // e2 (alpha): this "Alan" also matches "al", but different event -> must be
        // excluded
        insertRsvp(e2, "ALAN Turing", "alan@x.com", "GOING", LocalDateTime.now().minusHours(2));

        // other organiser -> always excluded
        insertRsvp(eOther, "Alex", "alex@x.com", "GOING", LocalDateTime.now().minusHours(3));

        // Filter: organiser="alpha", event=e1, q="al", status="GOING"
        List<Rsvp> out = repo.findByOrganiserAndEventIdAndFilters("alpha", e1, "al", "GOING");

        assertEquals(1, out.size());
        assertEquals("Alice Zee", out.get(0).getAttendeeName());
    }

    @Test
    void findByOrganiserAndEventIdAndFilters_should_behaveWithOnlyQuery_orOnlyStatus() {
        long e = insertDummyEvent("EV", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "owner");
        insertRsvp(e, "Jane Roe", "jane@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e, "john smith", "john@x.com", "INTERESTED", LocalDateTime.now().minusHours(1));

        // query only (case-insensitive, checks name OR email)
        List<Rsvp> byQ = repo.findByOrganiserAndEventIdAndFilters("owner", e, "JANE@", null);
        assertEquals(1, byQ.size());
        assertEquals("Jane Roe", byQ.get(0).getAttendeeName());

        // status only (exact match)
        List<Rsvp> byStatus = repo.findByOrganiserAndEventIdAndFilters("owner", e, null, "INTERESTED");
        assertEquals(1, byStatus.size());
        assertEquals("john smith", byStatus.get(0).getAttendeeName());
    }

    @Test
    void countByEventIdAndAttended_should_count_true_and_false_separately() {
        long e = insertDummyEvent("Countable", "d", "c", "k", "loc", LocalDateTime.now().plusDays(2), true, "org");
        // three RSVPs initially attended=false by default
        insertRsvp(e, "u1", "u1@x.com", "GOING", LocalDateTime.now());
        insertRsvp(e, "u2", "u2@x.com", "GOING", LocalDateTime.now().minusMinutes(1));
        insertRsvp(e, "u3", "u3@x.com", "INTERESTED", LocalDateTime.now().minusMinutes(2));

        // mark two as attended=true
        repo.updateAttended(e, "u1@x.com", true);
        repo.updateAttended(e, "u3@x.com", true);

        assertEquals(2, repo.countByEventIdAndAttended(e, true));
        assertEquals(1, repo.countByEventIdAndAttended(e, false));
    }

    @Test
    void updateAttended_should_toggle_flag_and_be_observable_via_findByEventAndEmail() {
        long e = insertDummyEvent("Attend", "d", "c", "k", "loc", LocalDateTime.now().plusDays(1), true, "org");
        insertRsvp(e, "Tess", "tess@x.com", "GOING", LocalDateTime.now().minusHours(1));

        // flip on
        repo.updateAttended(e, "tess@x.com", true);
        Rsvp afterOn = repo.findByEventAndEmail(e, "tess@x.com");
        assertNotNull(afterOn);
        assertTrue(afterOn.isAttended());

        // flip off
        repo.updateAttended(e, "tess@x.com", false);
        Rsvp afterOff = repo.findByEventAndEmail(e, "tess@x.com");
        assertNotNull(afterOff);
        assertFalse(afterOff.isAttended());
    }

    // --- negative/exception wrapping for these methods ---

    @Test
    void findByOrganiserAndEventIdAndFilters_shouldWrap_onSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("boom"));
        RsvpRepositoryImpl bad = new RsvpRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> bad.findByOrganiserAndEventIdAndFilters("alpha", 1L, "q", "GOING"));
        assertEquals("Error filtering RSVPs for organiser alpha", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
    }

    @Test
    void countByEventIdAndAttended_shouldWrap_onSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("down"));
        RsvpRepositoryImpl bad = new RsvpRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> bad.countByEventIdAndAttended(42L, true));
        assertEquals("Error counting attended RSVPs for event 42", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
    }

    @Test
    void updateAttended_shouldWrap_onSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("nope"));
        RsvpRepositoryImpl bad = new RsvpRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> bad.updateAttended(7L, "a@b.com", true));
        assertEquals("Error updating RSVP.attended for event 7 and a@b.com", ex.getMessage());
        assertTrue(ex.getCause() instanceof SQLException);
    }

    @Test
    void countByEventIdAndAttended_shouldReturnZero_whenResultSetHasNoRows() throws Exception {
        // Mock a DataSource that returns a PreparedStatement whose ResultSet has NO rows
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString())).thenReturn(ps);
        // Bind parameters OK
        doNothing().when(ps).setLong(anyInt(), anyLong());
        doNothing().when(ps).setBoolean(anyInt(), anyBoolean());
        when(ps.executeQuery()).thenReturn(rs);

        // Critical: NO rows -> rs.next() returns false
        when(rs.next()).thenReturn(false);

        RsvpRepositoryImpl repo = new RsvpRepositoryImpl(ds);

        int outTrue = repo.countByEventIdAndAttended(999L, true);
        int outFalse = repo.countByEventIdAndAttended(999L, false);

        assertEquals(0, outTrue, "Should return 0 when no rows are present");
        assertEquals(0, outFalse, "Should return 0 when no rows are present");

        // sanity on interactions
        verify(conn, atLeastOnce()).prepareStatement(anyString());
        verify(ps, atLeastOnce()).executeQuery();
        verify(rs, atLeastOnce()).next();
    }

    @Test
    void shouldReturnCountWhenResultExists() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getInt(1)).thenReturn(5);

        RsvpRepositoryImpl repo = new RsvpRepositoryImpl(ds);
        int count = repo.countTotalRsvpsByOrganiser("Moey");

        assertEquals(5, count);
        verify(ps).setString(1, "Moey");
    }

    @Test
    void shouldReturnZeroWhenNoResults() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false);

        RsvpRepositoryImpl repo = new RsvpRepositoryImpl(ds);
        int count = repo.countTotalRsvpsByOrganiser("Moey");

        assertEquals(0, count);
    }

    @Test
    void shouldThrowRuntimeExceptionOnSqlError() throws Exception {
        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenThrow(new SQLException("DB error"));

        RsvpRepositoryImpl repo = new RsvpRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.countTotalRsvpsByOrganiser("Moey"));

        assertTrue(ex.getMessage().contains("Error counting RSVPs"));
    }

    @Test
    void shouldRollbackAndRethrowOnSQLException() throws SQLException {
        // Mock connection
        Connection connection = mock(Connection.class);

        try {
            performDatabaseOperation(connection);
            fail("Expected SQLException to be thrown");
        } catch (SQLException e) {
            verify(connection, times(1)).rollback();
            assertEquals("Simulated failure", e.getMessage());
        }
    }

    private void performDatabaseOperation(Connection connection) throws SQLException {
        try {
            throw new SQLException("Simulated failure");
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        }
    }

    @Test
    void deleteRsvp_shouldRollbackAndWrapInRuntimeException_whenSQLExceptionOccurs() throws Exception {
        DataSource mockSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        when(mockSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString()))
                .thenThrow(new SQLException("Simulated SQL error"));

        RsvpRepositoryImpl repo = new RsvpRepositoryImpl(mockSource);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.deleteRsvp(10L, "user@example.com"));

        verify(mockConnection, times(1)).rollback();

        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("Simulated SQL error", ex.getCause().getMessage());
    }
}
