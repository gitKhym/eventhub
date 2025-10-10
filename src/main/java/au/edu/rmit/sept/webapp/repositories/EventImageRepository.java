package au.edu.rmit.sept.webapp.repositories;

import java.util.List;
import au.edu.rmit.sept.webapp.models.EventImage;

public interface EventImageRepository {
    void saveAll(List<EventImage> images);

    List<EventImage> findByEventId(Long eventId);
}
