package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;

public class AttendeeRow {
    private Long rsvpId;
    private Long eventId;
    private String eventTitle;

    private String attendeeName;
    private String attendeeEmail;

    private String rsvpStatus;
    private LocalDateTime rsvpAt;
    private boolean attended; 

    private int ticketsTotal; 
    private int ticketsCheckedIn; 

    public AttendeeRow() {
    }

    public AttendeeRow(Long rsvpId, Long eventId, String eventTitle,
            String attendeeName, String attendeeEmail,
            String rsvpStatus, LocalDateTime rsvpAt, boolean attended,
            int ticketsTotal, int ticketsCheckedIn) {
        this.rsvpId = rsvpId;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.rsvpStatus = rsvpStatus;
        this.rsvpAt = rsvpAt;
        this.attended = attended;
        this.ticketsTotal = ticketsTotal;
        this.ticketsCheckedIn = ticketsCheckedIn;
    }

    // getters & setters…
    public Long getRsvpId() {
        return rsvpId;
    }

    public void setRsvpId(Long rsvpId) {
        this.rsvpId = rsvpId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public String getAttendeeName() {
        return attendeeName;
    }

    public void setAttendeeName(String attendeeName) {
        this.attendeeName = attendeeName;
    }

    public String getAttendeeEmail() {
        return attendeeEmail;
    }

    public void setAttendeeEmail(String attendeeEmail) {
        this.attendeeEmail = attendeeEmail;
    }

    public String getRsvpStatus() {
        return rsvpStatus;
    }

    public void setRsvpStatus(String rsvpStatus) {
        this.rsvpStatus = rsvpStatus;
    }

    public LocalDateTime getRsvpAt() {
        return rsvpAt;
    }

    public void setRsvpAt(LocalDateTime rsvpAt) {
        this.rsvpAt = rsvpAt;
    }

    public boolean isAttended() {
        return attended;
    }

    public void setAttended(boolean attended) {
        this.attended = attended;
    }

    public int getTicketsTotal() {
        return ticketsTotal;
    }

    public void setTicketsTotal(int ticketsTotal) {
        this.ticketsTotal = ticketsTotal;
    }

    public int getTicketsCheckedIn() {
        return ticketsCheckedIn;
    }

    public void setTicketsCheckedIn(int ticketsCheckedIn) {
        this.ticketsCheckedIn = ticketsCheckedIn;
    }
}
