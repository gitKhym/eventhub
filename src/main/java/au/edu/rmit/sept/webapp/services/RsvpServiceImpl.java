package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.AttendeeRow;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;
import com.google.zxing.WriterException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class RsvpServiceImpl implements RsvpService {

    private final RsvpRepository rsvpRepository;

    @Value("${app.qr.secret:CHANGE_ME}")
    private String qrSecret;
    private final TicketRepository ticketRepository; 

    @Autowired
    public RsvpServiceImpl(RsvpRepository rsvpRepository, TicketRepository ticketRepository) {
        this.rsvpRepository = rsvpRepository;
        this.ticketRepository = ticketRepository; 
    }

    @Override
    public List<Rsvp> getAll() {
        return rsvpRepository.findAll();
    }

    @Override
    public List<Rsvp> getRsvpsByEventId(Long id) {
        return rsvpRepository.findByEventId(id);
    }

    @Override
    public Rsvp saveRsvp(Rsvp rsvp) {
        Rsvp savedRsvp = rsvpRepository.saveRsvp(rsvp);
        try {
            String payload = buildSignedPayload(savedRsvp.getEventId(), savedRsvp.getRsvpId(),
                    savedRsvp.getAttendeeEmail());
            byte[] qrCodeImage = QrCodeGenerator.generateQRCodeImage(payload, 300, 300);
            savedRsvp.setQrCode(qrCodeImage);
            rsvpRepository.updateRsvp(savedRsvp);
        } catch (WriterException | IOException e) {
            e.printStackTrace();
        }
        return savedRsvp;
    }

    @Override
    public List<Rsvp> getByFilters(String q, String status) {
        return rsvpRepository.findByFilters(q, status);
    }

    @Override

    public boolean hasUserRsvped(Long eventId, String email) {
        return rsvpRepository.existsRsvp(eventId, email);
    }

    @Override
    public void cancelRsvp(Long eventId, String email) {
        rsvpRepository.deleteRsvp(eventId, email);
    }

    @Override
    public Rsvp getRsvpByEventAndEmail(Long eventId, String email) {
        return rsvpRepository.findByEventAndEmail(eventId, email);
    }

    @Override
    public Rsvp updateRsvp(Rsvp rsvp) {
        return rsvpRepository.updateRsvp(rsvp);
    }

    @Override
    public List<Rsvp> findByEventId(Long eventId) {
        return rsvpRepository.findByEventId(eventId);
    }

    @Override
    public List<Event> getRsvpsForUser(String email) {
        return rsvpRepository.findByUserEmail(email);
    }

    @Override
    public List<Rsvp> getByOrganiser(String organiserUsername) {
        return rsvpRepository.findByOrganiser(organiserUsername);
    }

    @Override
    public List<Rsvp> getByOrganiserAndFilters(String organiserUsername, String q, String status) {
        return rsvpRepository.findByOrganiserAndFilters(organiserUsername, q, status);
    }

    @Override
    public List<Rsvp> getByOrganiserAndEventIdAndFilters(String organiserUsername, Long eventId, String q, String status) {
        return rsvpRepository.findByOrganiserAndEventIdAndFilters(organiserUsername, eventId, q, status);
    }

    @Override
    public void checkInRsvp(Long rsvpId) {
        Rsvp rsvp = rsvpRepository.findById(rsvpId);
        if (rsvp != null) {
            rsvp.setAttended(true);
            rsvpRepository.updateRsvp(rsvp);
        }
    }

    @Override
    public Rsvp getRsvpById(Long rsvpId) {
        return rsvpRepository.findById(rsvpId);
    }

    // QR CODE STUFF //


    @Override
    public boolean validateAndCheckIn(Long eventScopedId, String qrPayload) {
        Parsed p = parsePayload(qrPayload);
        if (p == null)
            return false;
        if (!p.eventId.equals(eventScopedId))
            return false;
        if (!verifySignature(p.eventId, p.rsvpId, p.email, p.sig))
            return false;

        Rsvp r = rsvpRepository.findById(p.rsvpId);
        if (r == null)
            return false;
        if (!r.getEventId().equals(eventScopedId))
            return false;
        if (!r.getAttendeeEmail().equalsIgnoreCase(p.email))
            return false;

        if (!r.isAttended()) {
            r.setAttended(true);
            rsvpRepository.updateRsvp(r);
        }
        return true;
    }


    private String buildSignedPayload(Long eventId, Long rsvpId, String email) {
        String sig = sign(eventId, rsvpId, email);
        return "EVT:" + eventId + ";RSVP:" + rsvpId + ";EMAIL:" + email + ";SIG:" + sig;
    }

    private String sign(Long eventId, Long rsvpId, String email) {
        try {
            String msg = eventId + "|" + rsvpId + "|" + email;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(qrSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(msg.getBytes(StandardCharsets.UTF_8));
            return toHex(raw);
        } catch (Exception e) {
            throw new RuntimeException("Failed to sign QR payload", e);
        }
    }

    private boolean verifySignature(Long eventId, Long rsvpId, String email, String providedHex) {
        String expected = sign(eventId, rsvpId, email);
        return constantTimeEquals(expected, providedHex);
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int res = 0;
        for (int i = 0; i < a.length(); i++) res |= a.charAt(i) ^ b.charAt(i);
        return res == 0;
    }

    private String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte x : data) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }

    private Parsed parsePayload(String s) {
        if (s == null) return null;
        Long evt = null, rid = null;
        String email = null, sig = null;
        String[] parts = s.split(";");
        for (String part : parts) {
            String[] kv = part.split(":", 2);
            if (kv.length != 2) continue;
            switch (kv[0]) {
                case "EVT":   evt = parseLong(kv[1]); break;
                case "RSVP":  rid = parseLong(kv[1]); break;
                case "EMAIL": email = kv[1]; break;
                case "SIG":   sig = kv[1]; break;
            }
        }
        if (evt == null || rid == null || email == null || sig == null) return null;
        return new Parsed(evt, rid, email, sig);
    }

    private Long parseLong(String x) {
        try { return Long.parseLong(x.trim()); } catch (Exception e) { return null; }
    }

    private static final class Parsed {
        final Long eventId, rsvpId; final String email, sig;
        Parsed(Long e, Long r, String m, String s) { eventId = e; rsvpId = r; email = m; sig = s; }
    }

    @Override
    public void markAttended(Long eventId, String attendeeEmail) {
        rsvpRepository.updateAttended(eventId, attendeeEmail, true);
    }

    @Override
public List<AttendeeRow> getAttendeeRowsForEvent(
        String organiserUsername, Long eventId, String q, String status, Boolean onlyCheckedIn) {

    List<Rsvp> rsvps = rsvpRepository.findByOrganiserAndEventIdAndFilters(organiserUsername, eventId, q, status);

    List<AttendeeRow> rows = new java.util.ArrayList<>();

    for (Rsvp r : rsvps) {
        int total = ticketRepository.countByEventAndUsername(eventId, r.getAttendeeEmail());
        int checked = ticketRepository.countAttendedByEventAndUsername(eventId, r.getAttendeeEmail());

        if (Boolean.TRUE.equals(onlyCheckedIn) && checked == 0 && !r.isAttended()) {
            continue;
        }

        rows.add(new AttendeeRow(
                r.getRsvpId(),
                r.getEventId(),
                r.getEventTitle(),
                r.getAttendeeName(),
                r.getAttendeeEmail(),
                r.getRsvpStatus(),
                r.getRsvpAt(),
                r.isAttended(),
                total,
                checked
        ));
    }
    return rows;
}

}
