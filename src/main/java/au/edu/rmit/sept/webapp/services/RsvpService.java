package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Rsvp;
import java.util.List;

public interface RsvpService {

    public List<Rsvp> getRsvpsByEventId(Long id);

    public List<Rsvp> getAll();

    public Rsvp saveRsvp(Rsvp rsvp);

    List<Rsvp> findByEventId(Long eventId);

    public List<Rsvp> getByFilters(String q, String status);

    public boolean userHasRsvpedToEvent(String email, Long eventId);
}
