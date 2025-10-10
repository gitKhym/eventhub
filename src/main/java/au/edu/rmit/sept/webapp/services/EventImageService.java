package au.edu.rmit.sept.webapp.services;

import java.util.List;
import au.edu.rmit.sept.webapp.models.EventImage;

public interface EventImageService {
    void saveAll(List<EventImage> images);

    List<EventImage> getByEvent(Long eventId);
}
