package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RsvpServiceImpl implements RsvpService {

    private final RsvpRepository rsvpRepository;

    @Autowired
    public RsvpServiceImpl(RsvpRepository rsvpRepository) {
        this.rsvpRepository = rsvpRepository;
    }

    @Override
    public List<Rsvp> getAll() {
        return rsvpRepository.findAll();
    }

    @Override
    public List<Rsvp> getRsvpsByEventId(Long id) {
        return rsvpRepository.findByEventId(id);
    }

    @Override
    public Rsvp saveRsvp(Rsvp rsvp) {
        return rsvpRepository.saveRsvp(rsvp);
    }

    @Override
    public List<Rsvp> getByFilters(String q, String status) {
        return rsvpRepository.findByFilters(q, status);
    }

    @Override

    public boolean hasUserRsvped(Long eventId, String email) {
        return rsvpRepository.existsRsvp(eventId, email);
    }

    @Override
    public void cancelRsvp(Long eventId, String email) {
        rsvpRepository.deleteRsvp(eventId, email);
    }

    @Override
    public Rsvp getRsvpByEventAndEmail(Long eventId, String email) {
        return rsvpRepository.findByEventAndEmail(eventId, email);
    }

    @Override
    public Rsvp updateRsvp(Rsvp rsvp) {
        return rsvpRepository.saveRsvp(rsvp);
    }

    @Override
    public List<Rsvp> findByEventId(Long eventId) {
        return rsvpRepository.findByEventId(eventId);
    }

    @Override
    public List<Event> getRsvpsForUser(String email) {
        return rsvpRepository.findByUserEmail(email);
    }

    @Override
    public List<Rsvp> getByOrganiser(String organiserUsername) {
        return rsvpRepository.findByOrganiser(organiserUsername);
    }

    @Override
    public List<Rsvp> getByOrganiserAndFilters(String organiserUsername, String q, String status) {
        return rsvpRepository.findByOrganiserAndFilters(organiserUsername, q, status);
    }
}
