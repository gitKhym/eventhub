package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;
import com.google.zxing.WriterException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import au.edu.rmit.sept.webapp.services.RsvpService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    @Value("${app.qr.secret:CHANGE_ME}")
    private String qrSecret;
    private final RsvpService rsvpService;

    @Autowired
    public TicketServiceImpl(TicketRepository ticketRepository, RsvpService rsvpService) {
        this.ticketRepository = ticketRepository;
        this.rsvpService = rsvpService;
    }

    @Override
    public Ticket createTicket(Long eventId, String username) {
        Ticket t = new Ticket(eventId, username, null);
        t = ticketRepository.save(t);

        String payload = buildSignedTicketPayload(t.getTicketId(), eventId, username);

        try {
            byte[] qr = QrCodeGenerator.generateQRCodeImage(payload, 250, 250);
            t.setQrCode(qr);
            ticketRepository.updateQr(t.getTicketId(), qr);
            return t;
        } catch (WriterException | IOException e) {
            throw new RuntimeException("Failed to generate QR code for ticket", e);
        }
    }

    @Override
    public int countByEvent(Long eventId) {
        return ticketRepository.countByEvent(eventId);
    }

    @Override
    public int countAttendedByEvent(Long eventId) {
        return ticketRepository.countAttendedByEvent(eventId);
    }

    @Override
    public boolean validateAndCheckIn(Long eventId, String qrPayload) {
        Parsed p = parse(qrPayload);
        if (p == null)
            return false;
        if (!p.eventId.equals(eventId))
            return false;
        if (!verifySig(p.ticketId, p.eventId, p.email, p.sig))
            return false;

        Ticket ticket = ticketRepository.findById(p.ticketId);
        if (ticket == null)
            return false;
        if (!ticket.getEventId().equals(eventId))
            return false;
        if (!ticket.getUsername().equalsIgnoreCase(p.email))
            return false;

        if (!ticket.isAttended()) {
            ticketRepository.markAsAttended(p.ticketId);

            int totalForUser = ticketRepository.countByEventAndUsername(eventId, p.email);
            int attendedForUser = ticketRepository.countAttendedByEventAndUsername(eventId, p.email);
            if (totalForUser > 0 && totalForUser == attendedForUser) {
                rsvpService.markAttended(eventId, p.email);
            }
        }
        return true;
    }

    private String buildSignedTicketPayload(Long ticketId, Long eventId, String email) {
        String sig = sign(ticketId, eventId, email);
        return "TKT:" + ticketId + ";EVT:" + eventId + ";EMAIL:" + email + ";SIG:" + sig;
    }

    private String sign(Long ticketId, Long eventId, String email) {
        try {
            String msg = ticketId + "|" + eventId + "|" + email;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(qrSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return toHex(mac.doFinal(msg.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private boolean verifySig(Long ticketId, Long eventId, String email, String providedHex) {
        return constantTimeEquals(sign(ticketId, eventId, email), providedHex);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length())
            return false;
        int res = 0;
        for (int i = 0; i < a.length(); i++)
            res |= a.charAt(i) ^ b.charAt(i);
        return res == 0;
    }

    private static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte x : data)
            sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static final class Parsed {
        final Long ticketId, eventId;
        final String email, sig;

        Parsed(Long t, Long e, String m, String s) {
            ticketId = t;
            eventId = e;
            email = m;
            sig = s;
        }
    }

    private Parsed parse(String s) {
        if (s == null)
            return null;
        Long tkt = null, evt = null;
        String email = null, sig = null;
        for (String part : s.split(";")) {
            String[] kv = part.split(":", 2);
            if (kv.length != 2)
                continue;
            switch (kv[0]) {
                case "TKT":
                    tkt = parseLong(kv[1]);
                    break;
                case "EVT":
                    evt = parseLong(kv[1]);
                    break;
                case "EMAIL":
                    email = kv[1];
                    break;
                case "SIG":
                    sig = kv[1];
                    break;
            }
        }
        return (tkt != null && evt != null && email != null && sig != null) ? new Parsed(tkt, evt, email, sig) : null;
    }

    private Long parseLong(String x) {
        try {
            return Long.parseLong(x.trim());
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public List<Ticket> getTicketsByUser(String username) {
        return ticketRepository.findByUsername(username);
    }

    @Override
    public List<Ticket> getTicketsByEvent(Long eventId) {
        return ticketRepository.findByEventId(eventId);
    }

    @Override
    public Ticket getTicketById(Long ticketId) {
        return ticketRepository.findById(ticketId);
    }

    @Override
    public void markTicketAsAttended(Long ticketId) {
        ticketRepository.markAsAttended(ticketId);
    }

    @Override
    public List<Ticket> getTicketsByEventAndUser(Long eventId, String username) {
        return ticketRepository.findByEventIdAndUsername(eventId, username);
    }
}