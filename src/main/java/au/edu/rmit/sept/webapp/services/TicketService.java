package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.repositories.TicketRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;
import com.google.zxing.WriterException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    @Autowired
    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public Ticket createTicket(Long eventId, String username) {
        try {
            String qrData = String.format("Ticket|Event:%d|User:%s|Time:%d", 
                eventId, username, System.currentTimeMillis());
            
            byte[] qrCode = QrCodeGenerator.generateQRCodeImage(qrData, 250, 250);
            
            Ticket ticket = new Ticket(eventId, username, qrCode);
            return ticketRepository.save(ticket);
            
        } catch (WriterException | IOException e) {
            throw new RuntimeException("Failed to generate QR code for ticket", e);
        }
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

    public List<Ticket> getTicketsByEventAndUser(Long eventId, String username) {
        return ticketRepository.findByEventIdAndUsername(eventId, username);
    }
}