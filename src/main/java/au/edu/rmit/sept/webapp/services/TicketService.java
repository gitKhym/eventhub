package au.edu.rmit.sept.webapp.services;

import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import au.edu.rmit.sept.webapp.models.Ticket;

public interface TicketService {

    public Ticket createTicket(Long eventId, String username);

    public int countByEvent(Long eventId);

    public int countAttendedByEvent(Long eventId);

    public boolean validateAndCheckIn(Long eventId, String qrPayload);

    public List<Ticket> getTicketsByUser(String username);

    public List<Ticket> getTicketsByEvent(Long eventId);

    public Ticket getTicketById(Long ticketId);

    public void markTicketAsAttended(Long ticketId);

    public List<Ticket> getTicketsByEventAndUser(Long eventId, String username);
}
