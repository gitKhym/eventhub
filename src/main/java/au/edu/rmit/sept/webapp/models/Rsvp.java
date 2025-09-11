package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;

public class Rsvp {
    private Long rsvpId;          // matches rsvp_id
    private Long eventId;         // matches event_id
    private String attendeeName;  // matches attendee_name
    private String attendeeEmail; // matches attendee_email
    private String rsvpStatus;    // matches rsvp_status
    private LocalDateTime rsvpAt; // matches rsvp_at
    private String eventTitle;

    public Rsvp() {
    }

    public Rsvp(Long rsvpId, Long eventId, String attendeeName, String attendeeEmail, String rsvpStatus, LocalDateTime rsvpAt) {
        this.rsvpId = rsvpId;
        this.eventId = eventId;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.rsvpStatus = rsvpStatus;
        this.rsvpAt = rsvpAt;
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
}