package au.edu.rmit.sept.webapp.models;

// TODO: Modify by William to match the database 

import java.time.LocalDateTime;

public class Rsvp {
    public Long id;
    public Integer eventId;
    public String attendeeName;
    public String attendeeEmail;
    public String status; // "Going", "Interested", "Cancelled"
    public LocalDateTime rsvpAt;

    public Rsvp() {
    }

    public Rsvp(Long id, Integer eventId, String name, String email, String status, LocalDateTime rsvpAt) {
        this.id = id;
        this.eventId = eventId;
        this.attendeeName = name;
        this.attendeeEmail = email;
        this.status = status;
        this.rsvpAt = rsvpAt;
    }
}
