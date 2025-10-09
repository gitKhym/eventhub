package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Ticket;

import java.util.List;

public interface TicketRepository {
    Ticket save(Ticket ticket);
    Ticket findById(Long ticketId);
    List<Ticket> findByUsername(String username);
    List<Ticket> findByEventId(Long eventId);
    void markAsAttended(Long ticketId);
    List<Ticket> findByEventIdAndUsername(Long eventId, String username);
}