package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;

public class Rsvp {
    private Long rsvpId;
    private Long eventId;
    private String attendeeName;
    private String attendeeEmail;
    private String rsvpStatus;
    private LocalDateTime rsvpAt;
    private String eventTitle;
    private byte[] qrCode;
    private boolean attended;

    private int tickets = 1;

    public Rsvp() {
    }

    public Rsvp(Long rsvpId, Long eventId, String attendeeName, String attendeeEmail, String rsvpStatus, LocalDateTime rsvpAt) {
        this.rsvpId = rsvpId;
        this.eventId = eventId;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.rsvpStatus = rsvpStatus;
        this.rsvpAt = rsvpAt;
        this.tickets = tickets;
    }

    // Getters
    public Long getRsvpId() { 
        return rsvpId; 
    }
    public Long getEventId() { 
        return eventId; 
    }
    public String getAttendeeName() { 
        return attendeeName; 
    }
    public String getAttendeeEmail() { 
        return attendeeEmail; 
    }
    public String getRsvpStatus() { 
        return rsvpStatus; 
    }
    public LocalDateTime getRsvpAt() { 
        return rsvpAt; 
    }

    public int getTickets() {   
        return tickets; 
    }

    public String getEventTitle() {
        return eventTitle;
    }

    // Setters
    public void setRsvpId(Long rsvpId) { 
        this.rsvpId = rsvpId; 
    }
    public void setEventId(Long eventId) { 
        this.eventId = eventId; 
    }
    public void setAttendeeName(String attendeeName) { 
        this.attendeeName = attendeeName; 
    }
    public void setAttendeeEmail(String attendeeEmail) { 
        this.attendeeEmail = attendeeEmail; 
    }
    public void setRsvpStatus(String rsvpStatus) { 
        this.rsvpStatus = rsvpStatus; 
    }
    public void setRsvpAt(LocalDateTime rsvpAt) { 
        this.rsvpAt = rsvpAt; 
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public void setTickets(int tickets) {  
        this.tickets = tickets; 
    }

    public byte[] getQrCode() {
        return qrCode;
    }

    public void setQrCode(byte[] qrCode) {
        this.qrCode = qrCode;
    }

    public boolean isAttended() {
        return attended;
    }

    public void setAttended(boolean attended) {
        this.attended = attended;
    }
    
}