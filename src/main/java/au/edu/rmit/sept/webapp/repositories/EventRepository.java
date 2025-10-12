package au.edu.rmit.sept.webapp.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Tag;

public interface EventRepository {
    public List<Event> findAll();

    public Event findById(Long id);

    public Event saveEvent(Event event);

    public List<Event> searchEvents(String keyword, String category, LocalDate date);

    public Event updateEvent(Event event);

    public boolean deleteEvent(Long id);

    public List<Event> findUnpublishedEvents(String username);

    public List<Event> findByCreator(String username);

    public List<Event> findByCategory(String category);

    public boolean deleteEventAsAdmin(Long id, String adminUsername, String reason);

    public List<Event> findAllIncludingAdminDeleted();

    public Event findByIdIncludingDeleted(Long id);

    public Set<Tag> findTagsByEventId(Long eventId);

    public Tag saveTag(Tag tag);

    public void linkTagToEvent(Long eventId, Long tagId);

    public void unlinkAllTagsFromEvent(Long eventId);

    Tag findTagByName(String name);

    List<Event> findEventsByTagIds(Set<Long> tagIds);
}
