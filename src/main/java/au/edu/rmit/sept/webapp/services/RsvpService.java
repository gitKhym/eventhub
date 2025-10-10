package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.AttendeeRow;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import java.util.List;

public interface RsvpService {

    public List<Rsvp> getRsvpsByEventId(Long id);

    public List<Rsvp> getAll();

    public Rsvp saveRsvp(Rsvp rsvp);

    List<Rsvp> findByEventId(Long eventId);

    public List<Rsvp> getByFilters(String q, String status);

    public boolean hasUserRsvped(Long eventId, String email);

    public void cancelRsvp(Long eventId, String email);

    public Rsvp getRsvpByEventAndEmail(Long eventId, String email);

    public Rsvp updateRsvp(Rsvp rsvp);
    public List<Event> getRsvpsForUser(String email);

    List<Rsvp> getByOrganiser(String organiserUsername);

    List<Rsvp> getByOrganiserAndFilters(String organiserUsername, String q, String status);

    List<Rsvp> getByOrganiserAndEventIdAndFilters(String organiserUsername, Long eventId, String q, String status);

    void checkInRsvp(Long rsvpId);

    Rsvp getRsvpById(Long rsvpId);
    
    boolean validateAndCheckIn(Long eventScopedId, String qrPayload);

    void markAttended(Long eventId, String attendeeEmail);

    List<AttendeeRow> getAttendeeRowsForEvent(
    String organiserUsername,
    Long eventId,
    String q,
    String status,
    Boolean onlyCheckedIn
);
}
