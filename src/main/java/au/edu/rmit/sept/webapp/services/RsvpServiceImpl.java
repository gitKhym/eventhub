package au.edu.rmit.sept.webapp.services;

// TODO: Modify by William to implement the actual methods
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;

@Service
public class RsvpServiceImpl implements RsvpService {
    private final RsvpRepository repo;

    @Autowired
    public RsvpServiceImpl(RsvpRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<Rsvp> getAll() {
        return repo.findAll();
    }
}
