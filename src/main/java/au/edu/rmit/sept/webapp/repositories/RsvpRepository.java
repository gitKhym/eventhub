package au.edu.rmit.sept.webapp.repositories;

// TOD: Modify by William 

import java.util.List;
import au.edu.rmit.sept.webapp.models.Rsvp;

public interface RsvpRepository {
    List<Rsvp> findAll(); // all RSVPs across events
}
