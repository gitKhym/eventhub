
package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Ticket;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import javax.sql.DataSource;
import java.sql.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

/**
 * Tests for TicketRepositoryImpl aligned with current method signatures.
 */
public class TicketRepositoryImplTest {

    private DataSource ds;
    private TicketRepositoryImpl repo;

    @BeforeEach
    void setUp() throws Exception {
        JdbcDataSource h2 = new JdbcDataSource();
        h2.setURL("jdbc:h2:mem:tickets;MODE=MySQL;DB_CLOSE_DELAY=-1");
        h2.setUser("sa");
        h2.setPassword("");

        try (Connection c = h2.getConnection();
                Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS tickets");
            st.execute("CREATE TABLE tickets (" +
                    "ticket_id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                    "event_id BIGINT NOT NULL, " +
                    "username VARCHAR(255) NOT NULL, " +
                    "qr_code BLOB, " +
                    "attended BOOLEAN DEFAULT FALSE)");
        }

        this.ds = h2;
        this.repo = new TicketRepositoryImpl(ds);
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection c = ds.getConnection();
                Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS tickets");
        }
    }

    // ---------- helpers ----------

    private long insertTicket(long eventId, String username, boolean attended, byte[] qr) {
        try (Connection c = ds.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO tickets(event_id, username, qr_code, attended) VALUES(?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, eventId);
            ps.setString(2, username);
            ps.setBytes(3, qr);
            ps.setBoolean(4, attended);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next())
                    return rs.getLong(1);
            }
            throw new IllegalStateException("No key generated");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Ticket makeTicket(Long eventId, String username, boolean attended, byte[] qr) {
        Ticket t = new Ticket();
        t.setEventId(eventId);
        t.setUsername(username);
        t.setAttended(attended);
        t.setQrCode(qr);
        return t;
    }

    // ---------- save / findById ----------

    @Test
    void save_shouldInsertAndReturnTicketWithId() {
        Ticket t = makeTicket(100L, "alice", false, "QR1".getBytes());
        Ticket saved = repo.save(t);

        assertNotNull(saved);
        assertNotNull(saved.getTicketId());
        assertTrue(saved.getTicketId() > 0);

        Ticket fetched = repo.findById(saved.getTicketId());
        assertNotNull(fetched);
        assertEquals(100L, fetched.getEventId());
        assertEquals("alice", fetched.getUsername());
        assertArrayEquals("QR1".getBytes(), fetched.getQrCode());
        assertFalse(fetched.isAttended());
    }

    @Test
    void findById_whenNotFound_returnsNull() {
        Ticket t = repo.findById(999L);
        assertNull(t);
    }

    // ---------- finders ----------

    @Test
    void findByUsername_returnsAllForUser() {
        long t1 = insertTicket(1L, "bob", false, "A".getBytes());
        long t2 = insertTicket(2L, "bob", true, "B".getBytes());
        insertTicket(3L, "charlie", false, null);

        List<Ticket> list = repo.findByUsername("bob");
        assertEquals(2, list.size());
        assertTrue(list.stream().anyMatch(t -> t.getTicketId().equals(t1)));
        assertTrue(list.stream().anyMatch(t -> t.getTicketId().equals(t2)));
    }

    @Test
    void findByEventId_returnsAllForEvent() {
        long e = 77L;
        long t1 = insertTicket(e, "u1", false, "X".getBytes());
        long t2 = insertTicket(e, "u2", true, "Y".getBytes());
        insertTicket(88L, "other", false, null);

        List<Ticket> list = repo.findByEventId(e);
        assertEquals(2, list.size());
        assertTrue(list.stream().anyMatch(t -> t.getTicketId().equals(t1)));
        assertTrue(list.stream().anyMatch(t -> t.getTicketId().equals(t2)));
    }

    @Test
    void findByEventIdAndUsername_ordersByTicketIdAsc() {
        long e = 5L;
        long t1 = insertTicket(e, "dana", false, "1".getBytes());
        long t2 = insertTicket(e, "dana", true, "2".getBytes());
        insertTicket(e, "other", false, "3".getBytes());

        List<Ticket> list = repo.findByEventIdAndUsername(e, "dana");
        assertEquals(2, list.size());
        assertEquals(t1, list.get(0).getTicketId());
        assertEquals(t2, list.get(1).getTicketId());
    }

    // ---------- updates ----------

    @Test
    void markAsAttended_shouldFlipToTrue() {
        long id = insertTicket(9L, "eva", false, "Z".getBytes());
        repo.markAsAttended(id); // void

        Ticket after = repo.findById(id);
        assertNotNull(after);
        assertTrue(after.isAttended());
    }

    @Test
    void updateQr_shouldUpdateBlob() {
        long id = insertTicket(10L, "frank", false, "OLD".getBytes());
        repo.updateQr(id, "NEW".getBytes()); // void

        Ticket after = repo.findById(id);
        assertNotNull(after);
        assertArrayEquals("NEW".getBytes(), after.getQrCode());
    }

    // ---------- counts ----------

    @Test
    void countByEvent_onlyCountsMatchingEvent() {
        long e = 42L;
        insertTicket(e, "g1", false, null);
        insertTicket(e, "g2", true, null);
        insertTicket(99L, "x", true, null);
        assertEquals(2, repo.countByEvent(e));
    }

    @Test
    void countAttendedByEvent_onlyCountsAttendedForEvent() {
        long e = 123L;
        insertTicket(e, "a", true, null);
        insertTicket(e, "b", false, null);
        insertTicket(e, "c", true, null);
        assertEquals(2, repo.countAttendedByEvent(e));
    }

    @Test
    void countByEventAndUsername_countsOnlyUserForEvent() {
        long e = 7L;
        insertTicket(e, "kim", true, null);
        insertTicket(e, "kim", false, null);
        insertTicket(e, "lee", true, null);
        assertEquals(2, repo.countByEventAndUsername(e, "kim"));
        assertEquals(1, repo.countByEventAndUsername(e, "lee"));
    }

    @Test
    void countAttendedByEventAndUsername_countsAttendedForUserAndEvent() {
        long e = 8L;
        insertTicket(e, "kim", true, null);
        insertTicket(e, "kim", false, null);
        insertTicket(e, "kim", true, null);
        insertTicket(999L, "kim", true, null);
        assertEquals(2, repo.countAttendedByEventAndUsername(e, "kim"));
    }

    // ---------- error branches ----------

    @Test
    void allMethods_wrapSqlExceptionWithInformativeMessage() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("boom"));

        TicketRepositoryImpl bad = new TicketRepositoryImpl(broken);

        Ticket t = makeTicket(1L, "z", false, "Q".getBytes());

        RuntimeException saveEx = assertThrows(RuntimeException.class, () -> bad.save(t));
        assertTrue(saveEx.getMessage().toLowerCase().contains("error saving ticket"));

        assertThrows(RuntimeException.class, () -> bad.findById(1L));
        assertThrows(RuntimeException.class, () -> bad.findByUsername("u"));
        assertThrows(RuntimeException.class, () -> bad.findByEventId(1L));
        assertThrows(RuntimeException.class, () -> bad.findByEventIdAndUsername(1L, "u"));
        assertThrows(RuntimeException.class, () -> bad.updateQr(1L, new byte[] { 1 }));
        assertThrows(RuntimeException.class, () -> bad.markAsAttended(1L));
        RuntimeException c1 = assertThrows(RuntimeException.class, () -> bad.countByEvent(1L));
        assertTrue(c1.getMessage().contains("Error counting tickets for event"));
        RuntimeException c2 = assertThrows(RuntimeException.class, () -> bad.countAttendedByEvent(1L));
        assertTrue(c2.getMessage().contains("Error counting attended tickets for event"));
        RuntimeException c3 = assertThrows(RuntimeException.class, () -> bad.countByEventAndUsername(1L, "u"));
        assertTrue(c3.getMessage().contains("Error counting tickets for event"));
        RuntimeException c4 = assertThrows(RuntimeException.class, () -> bad.countAttendedByEventAndUsername(1L, "u"));
        assertTrue(c4.getMessage().contains("Error counting attended tickets for event"));
    }

    @Test
    void updateQr_nullBytes_setsNullAndPersists() {
        long id = insertTicket(55L, "nullqr", false, "OLD".getBytes());
        repo.updateQr(id, null); // should call setNull

        Ticket after = repo.findById(id);
        assertNotNull(after);
        assertNull(after.getQrCode());
    }

    @Test
    void updateQr_nonExistingId_throwsRuntimeException() {
        assertThrows(RuntimeException.class, () -> repo.updateQr(999999L, "X".getBytes()));
    }

    @Test
    void markAsAttended_nonExistingId_throwsRuntimeException() {
        assertThrows(RuntimeException.class, () -> repo.markAsAttended(999999L));
    }

    @Test
    void countQueries_whenNoRows_shouldReturnZero() {
        long e = 1234567L; // no rows for this event
        assertEquals(0, repo.countByEvent(e));
        assertEquals(0, repo.countAttendedByEvent(e));
        assertEquals(0, repo.countByEventAndUsername(e, "nobody"));
        assertEquals(0, repo.countAttendedByEventAndUsername(e, "nobody"));
    }

    @Test
    void save_whenExecuteUpdateReturnsZero_rows_shouldThrow() throws Exception {
        // Build a mock chain to make executeUpdate() return 0
        DataSource ds = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);

        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString(), anyInt())).thenReturn(ps);
        when(ps.executeUpdate()).thenReturn(0); // trigger the branch

        TicketRepositoryImpl bad = new TicketRepositoryImpl(ds);

        Ticket t = new Ticket();
        t.setEventId(1L);
        t.setUsername("x");
        t.setQrCode(null);
        t.setAttended(false);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> bad.save(t));
        // The repository wraps the specific SQLException with a RuntimeException
        assertTrue(ex.getMessage().toLowerCase().contains("error saving ticket"));
        assertNotNull(ex.getCause());
        assertTrue(ex.getCause().getMessage().toLowerCase().contains("failed to create ticket"));
    }

    @Test
    void countByEvent_whenResultSetIsEmpty_returnsZero_viaFallbackReturn() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(startsWith("SELECT COUNT(*) FROM tickets WHERE event_id"))).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false); // force the unreachable branch

        TicketRepositoryImpl repo = new TicketRepositoryImpl(ds);
        int count = repo.countByEvent(123L);
        assertEquals(0, count);
    }

    @Test
    void countAttendedByEvent_whenResultSetIsEmpty_returnsZero_viaFallbackReturn() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(startsWith("SELECT COUNT(*) FROM tickets WHERE event_id = ? AND attended = TRUE")))
                .thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false); // force the unreachable branch

        TicketRepositoryImpl repo = new TicketRepositoryImpl(ds);
        int count = repo.countAttendedByEvent(123L);
        assertEquals(0, count);
    }

    @Test
    void countByEventAndUsername_whenExecuteQueryThrows_wrapsRuntimeException() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);

        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(startsWith("SELECT COUNT(*) FROM tickets WHERE event_id = ? AND username = ?")))
                .thenReturn(ps);
        when(ps.executeQuery()).thenThrow(new SQLException("boom"));

        TicketRepositoryImpl repo = new TicketRepositoryImpl(ds);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.countByEventAndUsername(1L, "u"));
        assertTrue(ex.getMessage().contains("Error counting tickets for event"));
    }

    @Test
    void countAttendedByEventAndUsername_whenExecuteQueryThrows_wrapsRuntimeException() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);

        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(startsWith("SELECT COUNT(*) FROM tickets WHERE event_id = ? AND username = ? AND attended = TRUE")))
                .thenReturn(ps);
        when(ps.executeQuery()).thenThrow(new SQLException("boom"));

        TicketRepositoryImpl repo = new TicketRepositoryImpl(ds);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> repo.countAttendedByEventAndUsername(1L, "u"));
        assertTrue(ex.getMessage().contains("Error counting attended tickets for event"));
    }

    @Test
    void countByEventAndUsername_returnsZero_whenNoResult() throws Exception {
        DataSource mockSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);

        when(mockSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockResultSet.next()).thenReturn(false); // No results

        TicketRepositoryImpl repo = new TicketRepositoryImpl(mockSource);

        int count = repo.countByEventAndUsername(1L, "user@example.com");

        assertEquals(0, count);
    }

    @Test
    void countAttendedByEventAndUsername_returnsZero_whenNoResult() throws Exception {
        DataSource mockSource = mock(DataSource.class);
        Connection mockConnection = mock(Connection.class);
        PreparedStatement mockStatement = mock(PreparedStatement.class);
        ResultSet mockResultSet = mock(ResultSet.class);

        when(mockSource.getConnection()).thenReturn(mockConnection);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockResultSet.next()).thenReturn(false); // simulate no rows

        TicketRepositoryImpl repo = new TicketRepositoryImpl(mockSource);

        int result = repo.countAttendedByEventAndUsername(1L, "user@example.com");

        assertEquals(0, result); // expected zero since no rows found
    }
}
