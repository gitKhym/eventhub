package au.edu.rmit.sept.webapp.models;

import java.math.BigDecimal;

public class Ticket {
    private Long ticketId;
    private Long eventId;
    private String username;
    private byte[] qrCode;
    private boolean attended = false;

    public Ticket() {}

    public Ticket(Long eventId, String username, byte[] qrCode) {
        this.eventId = eventId;
        this.username = username;
        this.qrCode = qrCode;
    }

    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long ticketId) { this.ticketId = ticketId; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public byte[] getQrCode() { return qrCode; }
    public void setQrCode(byte[] qrCode) { this.qrCode = qrCode; }

    public boolean isAttended() { return attended; }
    public void setAttended(boolean attended) { this.attended = attended; }
}