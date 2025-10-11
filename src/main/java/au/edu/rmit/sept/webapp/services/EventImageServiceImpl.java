package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.EventImage;
import au.edu.rmit.sept.webapp.repositories.EventImageRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventImageServiceImpl implements EventImageService {
    private final EventImageRepository repo;

    public EventImageServiceImpl(EventImageRepository repo) {
        this.repo = repo;
    }

    @Override
    public void saveAll(List<EventImage> images) {
        repo.saveAll(images);
    }

    @Override
    public List<EventImage> getByEvent(Long eventId) {
        return repo.findByEventId(eventId);
    }
}
