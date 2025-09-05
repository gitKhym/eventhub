package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;

public class Rsvp {
    public Long id;
    public Long eventId;
    public String attendeeName;
    public String attendeeEmail;
    public String status; // "Going", "Interested", "Cancelled"
    public LocalDateTime rsvpAt;

    public Rsvp() {
    }

    public Rsvp(Long id, Long eventId, String name, String email, String status, LocalDateTime rsvpAt) {
        this.id = id;
        this.eventId = eventId;
        this.attendeeName = name;
        this.attendeeEmail = email;
        this.status = status;
        this.rsvpAt = rsvpAt;
    }

    //Getters
    public Long getId() {
    return id;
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

    public String getStatus() {
        return status;
    }

    public LocalDateTime getRsvpAt() {
        return rsvpAt;
    }

    //Setters
    public void setId(Long id) {
    this.id = id;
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

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRsvpAt(LocalDateTime rsvpAt) {
        this.rsvpAt = rsvpAt;
    }
}
