package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    @Autowired
    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public Ticket createTicket(Long eventId, String username, byte[] qrCode) {
        Ticket ticket = new Ticket(eventId, username, qrCode);
        return ticketRepository.save(ticket);
    }

    public List<Ticket> getTicketsByUser(String username) {
        return ticketRepository.findByUsername(username);
    }

    public List<Ticket> getTicketsByEvent(Long eventId) {
        return ticketRepository.findByEventId(eventId);
    }

    public Ticket getTicketById(Long ticketId) {
        return ticketRepository.findById(ticketId);
    }

    public void markTicketAsAttended(Long ticketId) {
        ticketRepository.markAsAttended(ticketId);
    }
}