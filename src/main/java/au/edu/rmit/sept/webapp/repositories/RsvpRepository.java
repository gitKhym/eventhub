package au.edu.rmit.sept.webapp.repositories;

import java.util.List;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;

public interface RsvpRepository {
    public List<Rsvp> findAll(); // all RSVPs across events

    public Rsvp findById(Long id);

    public Rsvp saveRsvp(Rsvp rsvp);

    public List<Rsvp> findByEventId(Long eventId);

    public List<Rsvp> findByFilters(String q, String status);

    public boolean existsRsvp(Long eventId, String email);

    public void deleteRsvp(Long eventId, String email);

    public Rsvp findByEventAndEmail(Long eventId, String email);

    public Rsvp updateRsvp(Rsvp rsvp);

    public List<Event> findByUserEmail(String email);

    List<Rsvp> findByOrganiser(String organiserUsername);

    List<Rsvp> findByOrganiserAndFilters(String organiserUsername, String q, String status);

    List<Rsvp> findByOrganiserAndEventIdAndFilters(String organiserUsername, Long eventId, String q, String status);

    int countByEventIdAndAttended(Long eventId, boolean attended);

    int countTotalRsvpsByOrganiser(String organiserUsername);
    void updateAttended(Long eventId, String attendeeEmail, boolean attended);
    

}
