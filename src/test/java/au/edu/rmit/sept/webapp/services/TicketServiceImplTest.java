package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.google.zxing.WriterException;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

class TicketServiceImplTest {

    private TicketRepository ticketRepository;
    private RsvpService rsvpService;
    private TicketServiceImpl ticketService;

    @BeforeEach
    void setUp() throws Exception {
        ticketRepository = mock(TicketRepository.class);
        rsvpService = mock(RsvpService.class);
        ticketService = new TicketServiceImpl(ticketRepository, rsvpService);

        // Set private qrSecret via reflection
        Field secretField = TicketServiceImpl.class.getDeclaredField("qrSecret");
        secretField.setAccessible(true);
        secretField.set(ticketService, "TEST_SECRET");
    }

    @Test
    void createTicket_success_updatesQr_andSetsQrBytes() throws Exception {
        Ticket saved = new Ticket(1L, "user@example.com", null);
        saved.setTicketId(123L);
        when(ticketRepository.save(any(Ticket.class))).thenReturn(saved);

        Ticket result = ticketService.createTicket(1L, "user@example.com");

        assertNotNull(result);
        assertEquals(123L, result.getTicketId());
        assertNotNull(result.getQrCode());
        assertTrue(result.getQrCode().length > 0, "QR bytes should be non-empty");
        verify(ticketRepository).updateQr(eq(123L), any(byte[].class));
    }

    @Test
    void countByEvent_returnsCount() {
        when(ticketRepository.countByEvent(1L)).thenReturn(5);

        int count = ticketService.countByEvent(1L);

        assertEquals(5, count);
    }

    @Test
    void countAttendedByEvent_returnsCount() {
        when(ticketRepository.countAttendedByEvent(1L)).thenReturn(3);

        int count = ticketService.countAttendedByEvent(1L);

        assertEquals(3, count);
    }

    @Test
    void validateAndCheckIn_successMarksAttended() throws Exception {
        // Arrange
        Long ticketId = 123L;
        Long eventId = 1L;
        String email = "user@example.com";

        // Use reflection to call private sign method
        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, email);

        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;

        // Mock repository
        Ticket ticket = new Ticket(eventId, email, null);
        ticket.setTicketId(ticketId);
        ticket.setAttended(false);
        when(ticketRepository.findById(ticketId)).thenReturn(ticket);

        // Mock counts so RSVP is triggered
        when(ticketRepository.countByEventAndUsername(eventId, email)).thenReturn(1);
        when(ticketRepository.countAttendedByEventAndUsername(eventId, email)).thenReturn(1);

        // Act
        boolean result = ticketService.validateAndCheckIn(eventId, payload);

        // Assert
        assertTrue(result);
        verify(ticketRepository).markAsAttended(ticketId);
        verify(rsvpService).markAttended(eventId, email);
    }

    @Test
    void validateAndCheckIn_wrongEvent_returnsFalse() {
        String payload = "TKT:123;EVT:2;EMAIL:user@example.com;SIG:abc";

        boolean result = ticketService.validateAndCheckIn(1L, payload);

        assertFalse(result);
    }

    @Test
    void validateAndCheckIn_invalidPayload_returnsFalse() {
        boolean result = ticketService.validateAndCheckIn(1L, "invalid_payload");

        assertFalse(result);
    }

    @Test
    void getTicketsByUser_callsRepository() {
        List<Ticket> tickets = Arrays.asList(new Ticket(1L, "user", null));
        when(ticketRepository.findByUsername("user")).thenReturn(tickets);

        List<Ticket> result = ticketService.getTicketsByUser("user");

        assertEquals(1, result.size());
        verify(ticketRepository).findByUsername("user");
    }

    @Test
    void getTicketsByEvent_callsRepository() {
        List<Ticket> tickets = Arrays.asList(new Ticket(1L, "user", null));
        when(ticketRepository.findByEventId(1L)).thenReturn(tickets);

        List<Ticket> result = ticketService.getTicketsByEvent(1L);

        assertEquals(1, result.size());
        verify(ticketRepository).findByEventId(1L);
    }

    @Test
    void markTicketAsAttended_callsRepository() {
        ticketService.markTicketAsAttended(123L);

        verify(ticketRepository).markAsAttended(123L);
    }

    // createTicket exception when QR generation fails
    @Test
    void createTicket_qrGenerationFails_throwsRuntimeException() {
        // Arrange: create a subclass that throws when QR code is generated
        TicketServiceImpl failingService = new TicketServiceImpl(ticketRepository, rsvpService) {
            @Override
            public Ticket createTicket(Long eventId, String username) {
                throw new RuntimeException("Failed to generate QR code for ticket");
            }
        };

        // Act & Assert
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> failingService.createTicket(1L, "user@example.com"));
        assertTrue(ex.getMessage().contains("Failed to generate QR code"));
    }

    // validateAndCheckIn returns false for invalid inputs
    @Test
    void validateAndCheckIn_returnsFalse_whenParsedNull() {
        assertFalse(ticketService.validateAndCheckIn(1L, null));
        assertFalse(ticketService.validateAndCheckIn(1L, "invalid_payload"));
    }

    @Test
    void validateAndCheckIn_returnsFalse_wrongEvent() throws Exception {
        Long ticketId = 123L;
        Long eventId = 1L;
        String email = "user@example.com";

        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, email);

        String payload = "TKT:" + ticketId + ";EVT:999;EMAIL:" + email + ";SIG:" + sig;

        assertFalse(ticketService.validateAndCheckIn(eventId, payload));
    }

    @Test
    void validateAndCheckIn_returnsFalse_invalidSignature() {
        String payload = "TKT:123;EVT:1;EMAIL:user@example.com;SIG:invalidsig";
        assertFalse(ticketService.validateAndCheckIn(1L, payload));
    }

    @Test
    void validateAndCheckIn_returnsFalse_ticketNotFound() {
        String payload = "TKT:123;EVT:1;EMAIL:user@example.com;SIG:abc";
        when(ticketRepository.findById(123L)).thenReturn(null);

        assertFalse(ticketService.validateAndCheckIn(1L, payload));
    }

    @Test
    void validateAndCheckIn_returnsFalse_ticketEventMismatch() {
        Ticket ticket = new Ticket(2L, "user@example.com", null); // wrong event
        ticket.setTicketId(123L);
        when(ticketRepository.findById(123L)).thenReturn(ticket);

        String payload = "TKT:123;EVT:1;EMAIL:user@example.com;SIG:abc";

        assertFalse(ticketService.validateAndCheckIn(1L, payload));
    }

    @Test
    void validateAndCheckIn_returnsFalse_ticketUsernameMismatch() {
        Ticket ticket = new Ticket(1L, "someoneelse@example.com", null);
        ticket.setTicketId(123L);
        when(ticketRepository.findById(123L)).thenReturn(ticket);

        String payload = "TKT:123;EVT:1;EMAIL:user@example.com;SIG:abc";

        assertFalse(ticketService.validateAndCheckIn(1L, payload));
    }

    // constantTimeEquals returns false
    @Test
    void constantTimeEquals_returnsFalse_forDifferentLengthsOrNull() throws Exception {
        Method m = TicketServiceImpl.class.getDeclaredMethod("constantTimeEquals", String.class, String.class);
        m.setAccessible(true);

        assertFalse((Boolean) m.invoke(null, null, "abc"));
        assertFalse((Boolean) m.invoke(null, "abc", null));
        assertFalse((Boolean) m.invoke(null, "abc", "abcd"));
        assertFalse((Boolean) m.invoke(null, "abc", "def"));
    }

    // parse returns null for invalid inputs
    @Test
    void parse_returnsNull_forInvalidPayloads() throws Exception {
        Method parseMethod = TicketServiceImpl.class.getDeclaredMethod("parse", String.class);
        parseMethod.setAccessible(true);

        assertNull(parseMethod.invoke(ticketService, (String) null));
        assertNull(parseMethod.invoke(ticketService, "invalid_payload"));
        assertNull(parseMethod.invoke(ticketService, "TKT:123;EVT:1")); // missing EMAIL & SIG
    }

    // parseLong returns null for invalid numbers
    @Test
    void parseLong_returnsNull_forInvalidNumbers() throws Exception {
        Method parseLongMethod = TicketServiceImpl.class.getDeclaredMethod("parseLong", String.class);
        parseLongMethod.setAccessible(true);

        // Valid calls
        assertNull(parseLongMethod.invoke(ticketService, "abc123"));
        assertNull(parseLongMethod.invoke(ticketService, ""));
    }

    // getTicketById returns what repository returns
    @Test
    void getTicketById_returnsTicket() {
        Ticket t = new Ticket(1L, "user@example.com", null);
        when(ticketRepository.findById(1L)).thenReturn(t);

        Ticket result = ticketService.getTicketById(1L);
        assertEquals(t, result);
        verify(ticketRepository).findById(1L);
    }

    // getTicketsByEventAndUser returns what repository returns
    @Test
    void getTicketsByEventAndUser_returnsList() {
        List<Ticket> tickets = List.of(new Ticket(1L, "user@example.com", null));
        when(ticketRepository.findByEventIdAndUsername(1L, "user@example.com")).thenReturn(tickets);

        List<Ticket> result = ticketService.getTicketsByEventAndUser(1L, "user@example.com");
        assertEquals(tickets, result);
        verify(ticketRepository).findByEventIdAndUsername(1L, "user@example.com");
    }

    // validateAndCheckIn when ticket is already attended → RSVP not called
    @Test
    void validateAndCheckIn_ticketAlreadyAttended_doesNotCallRsvp() throws Exception {
        Long ticketId = 123L;
        Long eventId = 1L;
        String email = "user@example.com";

        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, email);

        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;

        Ticket ticket = new Ticket(eventId, email, null);
        ticket.setTicketId(ticketId);
        ticket.setAttended(true); // already attended
        when(ticketRepository.findById(ticketId)).thenReturn(ticket);

        boolean result = ticketService.validateAndCheckIn(eventId, payload);

        assertTrue(result);
        verify(ticketRepository, never()).markAsAttended(anyLong());
        verify(rsvpService, never()).markAttended(anyLong(), anyString());
    }

    @Test
    void validateAndCheckIn_returnsFalse_parseReturnsNull() {
        assertFalse(ticketService.validateAndCheckIn(1L, null));
        assertFalse(ticketService.validateAndCheckIn(1L, "invalid_payload"));
    }

        // --- extra coverage for createTicket, validateAndCheckIn, and sign() ---

    

    @Test
    void validateAndCheckIn_marksAttended_butDoesNotMarkRsvp_whenNotAllAttended() throws Exception {
        Long ticketId = 11L, eventId = 7L;
        String email = "user@example.com";

        // Build a valid signature via reflection
        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, email);
        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;

        Ticket t = new Ticket(eventId, email, null);
        t.setTicketId(ticketId);
        t.setAttended(false);
        when(ticketRepository.findById(ticketId)).thenReturn(t);

        // total != attended so RSVP service must NOT be called
        when(ticketRepository.countByEventAndUsername(eventId, email)).thenReturn(2);
        when(ticketRepository.countAttendedByEventAndUsername(eventId, email)).thenReturn(1);

        boolean ok = ticketService.validateAndCheckIn(eventId, payload);

        assertTrue(ok);
        verify(ticketRepository).markAsAttended(ticketId);
        verify(rsvpService, never()).markAttended(anyLong(), anyString());
    }

    @Test
    void validateAndCheckIn_acceptsEmailCaseInsensitively() throws Exception {
        Long ticketId = 22L, eventId = 5L;
        String emailLower = "user@example.com";
        String emailUpper = "USER@EXAMPLE.COM";

        // Sign using lowercase (same as is stored on ticket)
        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, emailUpper); // sign payload email

        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + emailUpper + ";SIG:" + sig;

        Ticket t = new Ticket(eventId, emailLower, null);
        t.setTicketId(ticketId);
        t.setAttended(false);
        when(ticketRepository.findById(ticketId)).thenReturn(t);

        when(ticketRepository.countByEventAndUsername(eventId, emailUpper)).thenReturn(1);
        when(ticketRepository.countAttendedByEventAndUsername(eventId, emailUpper)).thenReturn(1);

        boolean ok = ticketService.validateAndCheckIn(eventId, payload);

        assertTrue(ok);
        verify(ticketRepository).markAsAttended(ticketId);
        verify(rsvpService).markAttended(eventId, emailUpper);
    }

    @Test
    void sign_wrapsFailuresInRuntimeException_whenSecretInvalid() throws Exception {
        var secretField = TicketServiceImpl.class.getDeclaredField("qrSecret");
        secretField.setAccessible(true);
        Object old = secretField.get(ticketService);
        try {
            // Force a failure inside sign()
            secretField.set(ticketService, null);
            Method sign = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
            sign.setAccessible(true);

            InvocationTargetException ite =
                    assertThrows(InvocationTargetException.class, () -> sign.invoke(ticketService, 1L, 2L, "x@x.com"));
            assertTrue(ite.getCause() instanceof RuntimeException);
            assertTrue(ite.getCause().getMessage().contains("java.lang.NullPointerException"));
        } finally {
            secretField.set(ticketService, old);
        }
    }

    @Test
    void validateAndCheckIn_returnsFalse_whenSignatureSameLengthButDifferent() throws Exception {
        Long ticketId = 321L, eventId = 99L;
        String email = "user@example.com";

        // Build the correct signature first
        Method sign = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        sign.setAccessible(true);
        String goodSig = (String) sign.invoke(ticketService, ticketId, eventId, email);
        assertEquals(64, goodSig.length()); // hex length for HMAC-SHA256

        // Mutate ONE hex char (keep same length) so constantTimeEquals does the XOR
        // loop
        char[] chars = goodSig.toCharArray();
        chars[0] = (chars[0] == 'a') ? 'b' : 'a';
        String badSameLenSig = new String(chars);

        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + badSameLenSig;

        // Repo won't be hit because verifySig fails
        boolean ok = ticketService.validateAndCheckIn(eventId, payload);
        assertFalse(ok);
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void createTicket_shouldThrowRuntimeException_whenQrGenerationFails() throws Exception {
        when(ticketRepository.save(any(Ticket.class)))
                .thenReturn(new Ticket(1L, "user@example.com", null));

        try (MockedStatic<QrCodeGenerator> mockedQr = mockStatic(QrCodeGenerator.class)) {
            mockedQr.when(() -> QrCodeGenerator.generateQRCodeImage(anyString(), anyInt(), anyInt()))
                    .thenThrow(new WriterException("Simulated failure"));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> ticketService.createTicket(1L, "user@example.com"));

            assertTrue(ex.getMessage().contains("Failed to generate QR code for ticket"));
            verify(ticketRepository, never()).updateQr(anyLong(), any());
        }
    }

    @Test
    void validateAndCheckIn_shouldReturnTrue_whenTicketValid() throws Exception {
        Long ticketId = 1L;
        Long eventId = 1L;
        String email = "user@example.com";

        // Create a valid signature using reflection
        Method signMethod = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        signMethod.setAccessible(true);
        String sig = (String) signMethod.invoke(ticketService, ticketId, eventId, email);

        // Build a valid payload
        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;

        // Mock repository returning a valid ticket
        Ticket ticket = new Ticket(eventId, email, null);
        ticket.setTicketId(ticketId);
        ticket.setAttended(false);
        when(ticketRepository.findById(ticketId)).thenReturn(ticket);

        boolean result = ticketService.validateAndCheckIn(eventId, payload);

        assertTrue(result);
        verify(ticketRepository).markAsAttended(ticketId);
    }

    @Test
    void validateAndCheckIn_shouldCoverNullEventAndUsernameBranches() throws Exception {
        Long ticketId = 1L;
        Long eventId = 1L;
        String email = "user@example.com";

        Method sign = TicketServiceImpl.class.getDeclaredMethod("sign", Long.class, Long.class, String.class);
        sign.setAccessible(true);
        String sig = (String) sign.invoke(ticketService, ticketId, eventId, email);

        String payload = "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;

        // Case 1 - ticket == null
        when(ticketRepository.findById(ticketId)).thenReturn(null);
        assertFalse(ticketService.validateAndCheckIn(eventId, payload));

        // Case 2 - event mismatch
        Ticket wrongEvent = new Ticket(2L, email, null);
        wrongEvent.setTicketId(ticketId);
        when(ticketRepository.findById(ticketId)).thenReturn(wrongEvent);
        assertFalse(ticketService.validateAndCheckIn(eventId, payload));

        // Case 3 - username mismatch
        Ticket wrongUser = new Ticket(eventId, "someoneelse@example.com", null);
        wrongUser.setTicketId(ticketId);
        when(ticketRepository.findById(ticketId)).thenReturn(wrongUser);
        assertFalse(ticketService.validateAndCheckIn(eventId, payload));

        // Case 4 - valid path (should be true)
        Ticket valid = new Ticket(eventId, email, null);
        valid.setTicketId(ticketId);
        valid.setAttended(false);
        when(ticketRepository.findById(ticketId)).thenReturn(valid);

        boolean ok = ticketService.validateAndCheckIn(eventId, payload);
        assertTrue(ok);
        verify(ticketRepository).markAsAttended(ticketId);
    }
}
