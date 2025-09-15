package au.edu.rmit.sept.webapp.repositories;

import java.util.List;
import au.edu.rmit.sept.webapp.models.Rsvp;

public interface RsvpRepository {
    public List<Rsvp> findAll(); // all RSVPs across events

    public Rsvp findById(Long id);

    public Rsvp saveRsvp(Rsvp rsvp);

    public List<Rsvp> findByEventId(Long eventId);

    public List<Rsvp> findByFilters(String q, String status);

    public boolean hasUserRsvpedToEvent(String email, Long eventId);
}
