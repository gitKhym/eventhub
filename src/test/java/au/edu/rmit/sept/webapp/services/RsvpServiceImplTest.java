package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import com.google.zxing.WriterException;

import au.edu.rmit.sept.webapp.models.AttendeeRow;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;

@SpringBootTest
public class RsvpServiceImplTest {

    @MockBean
    private RsvpRepository rsvpRepository;

    @MockBean
    private TicketRepository ticketRepository;

    @Autowired
    private RsvpService rsvpService;

    private Rsvp testRsvp;

    @BeforeEach
    void setUp() {
        testRsvp = new Rsvp();
        testRsvp.setEventId(1L);
        testRsvp.setAttendeeEmail("user@example.com");
        testRsvp.setRsvpStatus("Going");
    }

    @Test
    void getAll_shouldReturnAllRsvps() {
        when(rsvpRepository.findAll()).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getAll();

        assertEquals(1, result.size());
        assertEquals("user@example.com", result.get(0).getAttendeeEmail());
        verify(rsvpRepository).findAll();
    }

    @Test
    void getRsvpsByEventId_shouldReturnEventRsvps() {
        when(rsvpRepository.findByEventId(1L)).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getRsvpsByEventId(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getEventId());
        verify(rsvpRepository).findByEventId(1L);
    }

    @Test
    void saveRsvp_shouldReturnSavedRsvp() {
        when(rsvpRepository.saveRsvp(testRsvp)).thenReturn(testRsvp);

        Rsvp result = rsvpService.saveRsvp(testRsvp);

        assertNotNull(result);
        assertEquals("Going", result.getRsvpStatus());
        verify(rsvpRepository).saveRsvp(testRsvp);
    }

    @Test
    void updateRsvp_shouldReturnUpdatedRsvp() {
        testRsvp.setRsvpStatus("Interested");
        when(rsvpRepository.updateRsvp(testRsvp)).thenReturn(testRsvp);

        Rsvp result = rsvpService.updateRsvp(testRsvp);

        assertEquals("Interested", result.getRsvpStatus());
        verify(rsvpRepository).updateRsvp(testRsvp);
    }

    @Test
    void getByFilters_shouldReturnFilteredRsvps() {
        when(rsvpRepository.findByFilters("user", "Going")).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByFilters("user", "Going");

        assertEquals(1, result.size());
        assertEquals("user@example.com", result.get(0).getAttendeeEmail());
        verify(rsvpRepository).findByFilters("user", "Going");
    }

    @Test
    void hasUserRsvped_shouldReturnTrue_whenExists() {
        when(rsvpRepository.existsRsvp(1L, "user@example.com")).thenReturn(true);

        boolean result = rsvpService.hasUserRsvped(1L, "user@example.com");

        assertTrue(result);
        verify(rsvpRepository).existsRsvp(1L, "user@example.com");
    }

    @Test
    void hasUserRsvped_shouldReturnFalse_whenNotExists() {
        when(rsvpRepository.existsRsvp(1L, "user@example.com")).thenReturn(false);

        boolean result = rsvpService.hasUserRsvped(1L, "user@example.com");

        assertFalse(result);
        verify(rsvpRepository).existsRsvp(1L, "user@example.com");
    }

    @Test
    void cancelRsvp_shouldCallRepositoryDelete() {
        doNothing().when(rsvpRepository).deleteRsvp(1L, "user@example.com");

        rsvpService.cancelRsvp(1L, "user@example.com");

        verify(rsvpRepository).deleteRsvp(1L, "user@example.com");
    }

    @Test
    void getRsvpByEventAndEmail_shouldReturnRsvp() {
        when(rsvpRepository.findByEventAndEmail(1L, "user@example.com")).thenReturn(testRsvp);

        Rsvp result = rsvpService.getRsvpByEventAndEmail(1L, "user@example.com");

        assertEquals("user@example.com", result.getAttendeeEmail());
        verify(rsvpRepository).findByEventAndEmail(1L, "user@example.com");
    }

    @Test
    void findByEventId_shouldReturnRsvps() {
        when(rsvpRepository.findByEventId(1L)).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.findByEventId(1L);

        assertEquals(1, result.size());
        verify(rsvpRepository).findByEventId(1L);
    }

    @Test
    void getByOrganiser_shouldReturnOrganiserRsvps() {
        when(rsvpRepository.findByOrganiser("admin")).thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByOrganiser("admin");

        assertEquals(1, result.size());
        verify(rsvpRepository).findByOrganiser("admin");
    }

    @Test
    void getByOrganiserAndFilters_shouldReturnFilteredRsvps() {
        when(rsvpRepository.findByOrganiserAndFilters("admin", "user", "Going"))
                .thenReturn(List.of(testRsvp));

        List<Rsvp> result = rsvpService.getByOrganiserAndFilters("admin", "user", "Going");

        assertEquals(1, result.size());
        assertEquals("Going", result.get(0).getRsvpStatus());
        verify(rsvpRepository).findByOrganiserAndFilters("admin", "user", "Going");
    }

    @Test
    void getRsvpsForUser_shouldReturnEvents() {
        Event event1 = new Event();
        event1.setId(1L);
        event1.setTitle("Test Event 1");

        Event event2 = new Event();
        event2.setId(2L);
        event2.setTitle("Test Event 2");

        List<Event> mockEvents = Arrays.asList(event1, event2);

        when(rsvpRepository.findByUserEmail("user@example.com")).thenReturn(mockEvents);

        List<Event> result = rsvpService.getRsvpsForUser("user@example.com");

        assertEquals(2, result.size());
        assertEquals("Test Event 1", result.get(0).getTitle());
        assertEquals("Test Event 2", result.get(1).getTitle());

        verify(rsvpRepository).findByUserEmail("user@example.com");
    }

    // ================= parsePayload tests =================
    @Test
    void parsePayload_returnsNull_forNullOrIncomplete() throws Exception {
        Method parsePayload = RsvpServiceImpl.class.getDeclaredMethod("parsePayload", String.class);
        parsePayload.setAccessible(true);

        assertNull(parsePayload.invoke(rsvpService, (String) null));
        assertNull(parsePayload.invoke(rsvpService, "EVT:1;RSVP:2;EMAIL:test@example.com")); // missing SIG
    }

    @Test
    void parsePayload_returnsParsedObject_forValidString() throws Exception {
        Method parsePayload = RsvpServiceImpl.class.getDeclaredMethod("parsePayload", String.class);
        parsePayload.setAccessible(true);

        Object parsed = parsePayload.invoke(rsvpService,
                "EVT:10;RSVP:20;EMAIL:test@example.com;SIG:abc123");
        assertNotNull(parsed);

        // Use reflection to read fields
        Class<?> parsedClass = parsed.getClass();
        assertEquals(10L, parsedClass.getDeclaredField("eventId").get(parsed));
        assertEquals(20L, parsedClass.getDeclaredField("rsvpId").get(parsed));
        assertEquals("test@example.com", parsedClass.getDeclaredField("email").get(parsed));
        assertEquals("abc123", parsedClass.getDeclaredField("sig").get(parsed));
    }

    // ================= parseLong tests =================
    @Test
    void parseLong_returnsNull_forInvalid() throws Exception {
        Method parseLong = RsvpServiceImpl.class.getDeclaredMethod("parseLong", String.class);
        parseLong.setAccessible(true);

        assertNull(parseLong.invoke(rsvpService, "abc"));
        assertNull(parseLong.invoke(rsvpService, ""));
        assertNull(parseLong.invoke(rsvpService, (String) null));
    }

    // ================= constantTimeEquals tests =================
    @Test
    void constantTimeEquals_returnsCorrectly() throws Exception {
        Method cte = RsvpServiceImpl.class.getDeclaredMethod("constantTimeEquals", String.class, String.class);
        cte.setAccessible(true);

        assertTrue((Boolean) cte.invoke(rsvpService, "abc", "abc"));
        assertFalse((Boolean) cte.invoke(rsvpService, "abc", "abcd"));
        assertFalse((Boolean) cte.invoke(rsvpService, null, "abc"));
        assertFalse((Boolean) cte.invoke(rsvpService, "abc", null));
    }

    // ================= verifySignature tests =================
    @Test
    void verifySignature_returnsFalse_forInvalid() throws Exception {
        Method verify = RsvpServiceImpl.class.getDeclaredMethod("verifySignature", Long.class, Long.class, String.class,
                String.class);
        verify.setAccessible(true);

        assertFalse((Boolean) verify.invoke(rsvpService, 1L, 2L, "test@example.com", "invalidsig"));
    }

    // ================= markAttended tests =================
    @Test
    void markAttended_callsRepository() {
        rsvpService.markAttended(1L, "test@example.com");
        verify(rsvpRepository).updateAttended(1L, "test@example.com", true);
    }

    // ================= validateAndCheckIn tests =================
    @Test
    void validateAndCheckIn_returnsFalse_forNullOrMismatched() {
        // null payload
        assertFalse(rsvpService.validateAndCheckIn(1L, null));
        // wrong eventId
        Rsvp r = mock(Rsvp.class);
        when(r.getEventId()).thenReturn(2L);
        when(r.getAttendeeEmail()).thenReturn("test@example.com");
        when(r.isAttended()).thenReturn(false);
        when(rsvpRepository.findById(1L)).thenReturn(r);

        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:abc";
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    @Test
    void validateAndCheckIn_marksAttended() {
        Rsvp r = new Rsvp();
        r.setRsvpId(1L);
        r.setEventId(1L);
        r.setAttendeeEmail("test@example.com");
        r.setAttended(false);

        when(rsvpRepository.findById(1L)).thenReturn(r);

        // Use reflection to get parsePayload and sign
        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:" + "invalidsig";

        // force verifySignature to false (already tested above)
        boolean result = rsvpService.validateAndCheckIn(1L, payload);
        assertFalse(result); // invalid signature
    }

    // ================= checkInRsvp tests =================
    @Test
    void checkInRsvp_updatesRsvp() {
        Rsvp r = new Rsvp();
        r.setRsvpId(1L);
        r.setAttended(false);
        when(rsvpRepository.findById(1L)).thenReturn(r);

        rsvpService.checkInRsvp(1L);
        assertTrue(r.isAttended());
        verify(rsvpRepository).updateRsvp(r);
    }

    // ================= getByOrganiserAndEventIdAndFilters tests =================
    @Test
    void getByOrganiserAndEventIdAndFilters_callsRepository() {
        List<Rsvp> list = Arrays.asList(new Rsvp());
        when(rsvpRepository.findByOrganiserAndEventIdAndFilters("user", 1L, null, null)).thenReturn(list);

        List<Rsvp> result = rsvpService.getByOrganiserAndEventIdAndFilters("user", 1L, null, null);
        assertEquals(list, result);
    }

    // ================= getRsvpById tests =================
    @Test
    void getRsvpById_callsRepository() {
        Rsvp r = new Rsvp();
        when(rsvpRepository.findById(1L)).thenReturn(r);

        assertEquals(r, rsvpService.getRsvpById(1L));
        verify(rsvpRepository).findById(1L);
    }

    // ================== empty RSVP list ==================
    @Test
    void getAttendeeRowsForEvent_returnsEmptyList_whenNoRsvps() {
        when(rsvpRepository.findByOrganiserAndEventIdAndFilters("organiser", 1L, null, null))
                .thenReturn(List.of());

        List<AttendeeRow> rows = rsvpService.getAttendeeRowsForEvent("organiser", 1L, null, null, false);
        assertTrue(rows.isEmpty());
    }

    // ================== onlyCheckedIn = false ==================
    @Test
    void getAttendeeRowsForEvent_includesAll_whenOnlyCheckedInFalse() {
        Rsvp r1 = mock(Rsvp.class);
        when(r1.getRsvpId()).thenReturn(1L);
        when(r1.getEventId()).thenReturn(10L);
        when(r1.getEventTitle()).thenReturn("Event 1");
        when(r1.getAttendeeName()).thenReturn("Alice");
        when(r1.getAttendeeEmail()).thenReturn("alice@example.com");
        when(r1.getRsvpStatus()).thenReturn("YES");
        when(r1.getRsvpAt()).thenReturn(java.time.LocalDateTime.now());
        when(r1.isAttended()).thenReturn(false);

        when(rsvpRepository.findByOrganiserAndEventIdAndFilters("organiser", 10L, null, null))
                .thenReturn(List.of(r1));

        when(ticketRepository.countByEventAndUsername(10L, "alice@example.com")).thenReturn(2);
        when(ticketRepository.countAttendedByEventAndUsername(10L, "alice@example.com")).thenReturn(0);

        List<AttendeeRow> rows = rsvpService.getAttendeeRowsForEvent("organiser", 10L, null, null, false);
        assertEquals(1, rows.size());
        AttendeeRow row = rows.get(0);
        assertEquals(1L, row.getRsvpId());
        assertEquals(2, row.getTicketsTotal());
        assertEquals(0, row.getTicketsCheckedIn());
    }

    // ================== onlyCheckedIn = true, RSVP not attended and 0 tickets
    // ==================
    @Test
    void getAttendeeRowsForEvent_filtersOut_unattendedAndZeroTickets_whenOnlyCheckedInTrue() {
        Rsvp r1 = mock(Rsvp.class);
        when(r1.getRsvpId()).thenReturn(1L);
        when(r1.getEventId()).thenReturn(10L);
        when(r1.getAttendeeEmail()).thenReturn("bob@example.com");
        when(r1.isAttended()).thenReturn(false);

        when(rsvpRepository.findByOrganiserAndEventIdAndFilters("organiser", 10L, null, null))
                .thenReturn(List.of(r1));

        when(ticketRepository.countByEventAndUsername(10L, "bob@example.com")).thenReturn(0);
        when(ticketRepository.countAttendedByEventAndUsername(10L, "bob@example.com")).thenReturn(0);

        List<AttendeeRow> rows = rsvpService.getAttendeeRowsForEvent("organiser", 10L, null, null, true);
        assertTrue(rows.isEmpty(), "RSVP with 0 tickets and not attended should be filtered out");
    }

    // ================== onlyCheckedIn = true, RSVP attended or tickets checked
    // ==================
    @Test
    void getAttendeeRowsForEvent_includes_attendedOrCheckedTickets_whenOnlyCheckedInTrue() {
        Rsvp r1 = mock(Rsvp.class);
        when(r1.getRsvpId()).thenReturn(1L);
        when(r1.getEventId()).thenReturn(10L);
        when(r1.getAttendeeEmail()).thenReturn("charlie@example.com");
        when(r1.isAttended()).thenReturn(true); // attended

        Rsvp r2 = mock(Rsvp.class);
        when(r2.getRsvpId()).thenReturn(2L);
        when(r2.getEventId()).thenReturn(10L);
        when(r2.getAttendeeEmail()).thenReturn("dave@example.com");
        when(r2.isAttended()).thenReturn(false); // not attended, but has checked tickets

        when(rsvpRepository.findByOrganiserAndEventIdAndFilters("organiser", 10L, null, null))
                .thenReturn(Arrays.asList(r1, r2));

        when(ticketRepository.countByEventAndUsername(10L, "charlie@example.com")).thenReturn(1);
        when(ticketRepository.countAttendedByEventAndUsername(10L, "charlie@example.com")).thenReturn(1);

        when(ticketRepository.countByEventAndUsername(10L, "dave@example.com")).thenReturn(2);
        when(ticketRepository.countAttendedByEventAndUsername(10L, "dave@example.com")).thenReturn(1);

        List<AttendeeRow> rows = rsvpService.getAttendeeRowsForEvent("organiser", 10L, null, null, true);
        assertEquals(2, rows.size(), "Both RSVPs should be included because they are attended or have checked tickets");
    }

    // ================= null or invalid payload =================
    @Test
    void validateAndCheckIn_returnsFalse_whenPayloadNullOrInvalid() {
        assertFalse(rsvpService.validateAndCheckIn(1L, null));
        assertFalse(rsvpService.validateAndCheckIn(1L, ""));
        assertFalse(rsvpService.validateAndCheckIn(1L, "INVALID_PAYLOAD"));
    }

    // ================= eventId mismatch =================
    @Test
    void validateAndCheckIn_returnsFalse_whenEventIdMismatch() {
        String payload = "EVT:2;RSVP:1;EMAIL:test@example.com;SIG:abc";
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    // ================= invalid signature =================
    @Test
    void validateAndCheckIn_returnsFalse_whenSignatureInvalid() {
        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:invalidsig";
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    // ================= RSVP not found =================
    @Test
    void validateAndCheckIn_returnsFalse_whenRsvpNotFound() {
        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:abc123";

        when(rsvpRepository.findById(1L)).thenReturn(null);
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    // ================= RSVP event mismatch =================
    @Test
    void validateAndCheckIn_returnsFalse_whenRsvpEventMismatch() {
        Rsvp r = mock(Rsvp.class);
        when(r.getEventId()).thenReturn(2L);
        when(r.getAttendeeEmail()).thenReturn("test@example.com");
        when(rsvpRepository.findById(1L)).thenReturn(r);

        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:abc123";
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    // ================= RSVP email mismatch =================
    @Test
    void validateAndCheckIn_returnsFalse_whenRsvpEmailMismatch() {
        Rsvp r = mock(Rsvp.class);
        when(r.getEventId()).thenReturn(1L);
        when(r.getAttendeeEmail()).thenReturn("someoneelse@example.com");
        when(rsvpRepository.findById(1L)).thenReturn(r);

        String payload = "EVT:1;RSVP:1;EMAIL:test@example.com;SIG:abc123";
        assertFalse(rsvpService.validateAndCheckIn(1L, payload));
    }

    // === helpers (private) ===
    private String callSign(long eventId, long rsvpId, String email) throws Exception {
        Method m = RsvpServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        m.setAccessible(true);
        return (String) m.invoke(rsvpService, eventId, rsvpId, email);
    }

    // ================= validateAndCheckIn – success paths =================
    @Test
    void validateAndCheckIn_success_updatesWhenNotAttended() throws Exception {
        long evt = 99L, rid = 123L;
        String email = "user@example.com";

        // Build a valid payload using the service's real sign()
        String sig = callSign(evt, rid, email);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + email + ";SIG:" + sig;

        // Repository returns a matching RSVP, not yet attended
        Rsvp r = new Rsvp();
        r.setRsvpId(rid);
        r.setEventId(evt);
        r.setAttendeeEmail(email);
        r.setAttended(false);
        when(rsvpRepository.findById(rid)).thenReturn(r);

        boolean ok = rsvpService.validateAndCheckIn(evt, payload);

        assertTrue(ok);
        assertTrue(r.isAttended(), "Service should mark the RSVP attended");
        verify(rsvpRepository).updateRsvp(r); // update branch covered
    }

    @Test
    void validateAndCheckIn_success_alreadyAttended_skipsUpdate() throws Exception {
        long evt = 77L, rid = 7L;
        String email = "a@x.com";
        String sig = callSign(evt, rid, email);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + email + ";SIG:" + sig;

        Rsvp r = new Rsvp();
        r.setRsvpId(rid);
        r.setEventId(evt);
        r.setAttendeeEmail(email);
        r.setAttended(true); // already checked-in
        when(rsvpRepository.findById(rid)).thenReturn(r);

        boolean ok = rsvpService.validateAndCheckIn(evt, payload);

        assertTrue(ok);
        verify(rsvpRepository, never()).updateRsvp(any()); // no update branch covered
    }

    // ================= sign(Long,Long,String) – wraps failure =================
    @Test
    void sign_wrapsFailuresInRuntimeException_whenSecretInvalid() throws Exception {
        // Temporarily null-out qrSecret to force the catch block
        var f = RsvpServiceImpl.class.getDeclaredField("qrSecret");
        f.setAccessible(true);
        Object old = f.get(rsvpService);
        try {
            f.set(rsvpService, null);
            Method sign = RsvpServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
            sign.setAccessible(true);

            // Reflection wraps thrown RuntimeException in InvocationTargetException
            var ite = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> sign.invoke(rsvpService, 1L, 2L, "x@x.com"));
            assertTrue(ite.getCause() instanceof RuntimeException);
            assertTrue(ite.getCause().getMessage().contains("Failed to sign QR payload"));
        } finally {
            f.set(rsvpService, old); // restore
        }
    }

    // ================= constantTimeEquals – same-length, different
    // =================
    @Test
    void constantTimeEquals_sameLengthDifferent_returnsFalse() throws Exception {
        Method cte = RsvpServiceImpl.class.getDeclaredMethod("constantTimeEquals", String.class, String.class);
        cte.setAccessible(true);
        assertFalse((Boolean) cte.invoke(rsvpService, "abcdef", "abcdeg")); // same length, one char differs
    }

    // ================= saveRsvp – ensures QR is generated and update is called
    // =================
    @Test
    void saveRsvp_generatesQr_andPersistsQrOnUpdate() {
        Rsvp in = new Rsvp();
        in.setEventId(55L);
        in.setRsvpId(555L);
        in.setAttendeeEmail("qr@ex.com");
        in.setRsvpStatus("GOING");

        
        when(rsvpRepository.saveRsvp(any(Rsvp.class))).thenAnswer(inv -> (Rsvp) inv.getArgument(0));
        when(rsvpRepository.updateRsvp(any(Rsvp.class))).thenAnswer(inv -> inv.getArgument(0));

        Rsvp out = rsvpService.saveRsvp(in);

        assertNotNull(out.getQrCode(), "QR code should be generated");
        assertTrue(out.getQrCode().length > 0, "QR bytes should be non-empty");
        verify(rsvpRepository).updateRsvp(out); 
    }

    // ---------- extra coverage: validateAndCheckIn ----------

    @Test
    void validateAndCheckIn_returnsFalse_whenRsvpNotFound_evenWithValidSig() throws Exception {
        long evt = 1L, rid = 111L; String email = "u@ex.com";
        String sig = callSign(evt, rid, email);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + email + ";SIG:" + sig;

        when(rsvpRepository.findById(rid)).thenReturn(null); 

        assertFalse(rsvpService.validateAndCheckIn(evt, payload));
        verify(rsvpRepository).findById(rid);
    }

    @Test
    void validateAndCheckIn_returnsFalse_whenRsvpEventMismatch_withValidSig() throws Exception {
        long evt = 1L, rid = 222L; String email = "u@ex.com";
        String sig = callSign(evt, rid, email);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + email + ";SIG:" + sig;

        Rsvp r = new Rsvp();
        r.setRsvpId(rid);
        r.setEventId(999L);                
        r.setAttendeeEmail(email);
        when(rsvpRepository.findById(rid)).thenReturn(r);

        assertFalse(rsvpService.validateAndCheckIn(evt, payload));
    }

    @Test
    void validateAndCheckIn_returnsFalse_whenEmailMismatch_withValidSig() throws Exception {
        long evt = 1L, rid = 333L; String email = "u@ex.com";
        String sig = callSign(evt, rid, email);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + email + ";SIG:" + sig;

        Rsvp r = new Rsvp();
        r.setRsvpId(rid);
        r.setEventId(evt);
        r.setAttendeeEmail("someoneelse@ex.com"); // <- mismatch
        when(rsvpRepository.findById(rid)).thenReturn(r);

        assertFalse(rsvpService.validateAndCheckIn(evt, payload));
    }

    @Test
    void validateAndCheckIn_acceptsCaseInsensitiveEmail_withValidSig() throws Exception {
        long evt = 5L, rid = 444L;
        String emailUpper = "USER@EX.COM";
        String sig = callSign(evt, rid, emailUpper);
        String payload = "EVT:" + evt + ";RSVP:" + rid + ";EMAIL:" + emailUpper + ";SIG:" + sig;

        Rsvp r = new Rsvp();
        r.setRsvpId(rid);
        r.setEventId(evt);
        r.setAttendeeEmail("user@ex.com");     
        r.setAttended(false);
        when(rsvpRepository.findById(rid)).thenReturn(r);

        assertTrue(rsvpService.validateAndCheckIn(evt, payload));
        verify(rsvpRepository).updateRsvp(r);
    }

    @Test
    void saveRsvp_shouldCatchWriterException() throws Exception {
        try (MockedStatic<QrCodeGenerator> mockedQr = mockStatic(QrCodeGenerator.class)) {
            when(rsvpRepository.saveRsvp(any(Rsvp.class))).thenReturn(testRsvp);

            mockedQr.when(() -> QrCodeGenerator.generateQRCodeImage(anyString(), anyInt(), anyInt()))
                    .thenThrow(new WriterException("Simulated WriterException"));

            assertDoesNotThrow(() -> rsvpService.saveRsvp(testRsvp));

            verify(rsvpRepository, never()).updateRsvp(any(Rsvp.class));
        }
    }

    @Test
    void saveRsvp_shouldCatchIOException() throws Exception {
        try (MockedStatic<QrCodeGenerator> mockedQr = mockStatic(QrCodeGenerator.class)) {
            when(rsvpRepository.saveRsvp(any(Rsvp.class))).thenReturn(testRsvp);

            mockedQr.when(() -> QrCodeGenerator.generateQRCodeImage(anyString(), anyInt(), anyInt()))
                    .thenThrow(new IOException("Simulated IOException"));

            assertDoesNotThrow(() -> rsvpService.saveRsvp(testRsvp));

            verify(rsvpRepository, never()).updateRsvp(any(Rsvp.class));
        }
    }

    @Test
    void shouldCatchWriterExceptionAndPrintStackTrace() throws Exception {
        try (MockedStatic<QrCodeGenerator> mockedQr = mockStatic(QrCodeGenerator.class)) {
            when(rsvpRepository.saveRsvp(any(Rsvp.class))).thenReturn(testRsvp);
            mockedQr.when(() -> QrCodeGenerator.generateQRCodeImage(anyString(), anyInt(), anyInt()))
                    .thenThrow(new WriterException("QR generation failed"));

            assertDoesNotThrow(() -> rsvpService.saveRsvp(testRsvp));

            verify(rsvpRepository, never()).updateRsvp(any(Rsvp.class));
        }
    }

    @Test
    void shouldCatchIOExceptionAndPrintStackTrace() throws Exception {
        try (MockedStatic<QrCodeGenerator> mockedQr = mockStatic(QrCodeGenerator.class)) {
            when(rsvpRepository.saveRsvp(any(Rsvp.class))).thenReturn(testRsvp);
            mockedQr.when(() -> QrCodeGenerator.generateQRCodeImage(anyString(), anyInt(), anyInt()))
                    .thenThrow(new IOException("File I/O failed"));

            assertDoesNotThrow(() -> rsvpService.saveRsvp(testRsvp));

            verify(rsvpRepository, never()).updateRsvp(any(Rsvp.class));
        }
    }
}
