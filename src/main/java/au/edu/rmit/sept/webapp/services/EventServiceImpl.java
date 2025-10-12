package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.EventRepository;

import au.edu.rmit.sept.webapp.models.RecommendedEvents;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import au.edu.rmit.sept.webapp.models.Tag;

@Service
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final RsvpRepository rsvpRepository;
    private final UserRepository userRepository;

    @Autowired
    public EventServiceImpl(EventRepository eventRepository, RsvpRepository rsvpRepository,
            UserRepository userRepository) {
        this.eventRepository = eventRepository;
        this.rsvpRepository = rsvpRepository;
        this.userRepository = userRepository;
    }

    @Override
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    @Override
    public Event getEventById(Long id) {
        return eventRepository.findById(id);
    }

    @Override
    public Event createEvent(Event event) {
        return eventRepository.saveEvent(event);
    }

    @Override
    public List<Event> searchEvents(String keyword, String category, LocalDate date) {
        return eventRepository.searchEvents(keyword, category, date);
    }

    @Override
    public Event editEvent(Event event) {
        return eventRepository.updateEvent(event);
    }

    @Override
    public boolean deleteEvent(Long id) {
        return eventRepository.deleteEvent(id);
    }

    @Override
    public List<Event> getUnpublishedEvents(String username) {
        return eventRepository.findUnpublishedEvents(username);
    }

    @Override
    public List<Event> getEventsByCreator(String username) {
        return eventRepository.findByCreator(username);
    }

    @Override
    public RecommendedEvents getRecommendedEvents(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return new RecommendedEvents(List.of(), new HashMap<>());
        }

        List<Event> rsvpdEvents = rsvpRepository.findByUserEmail(user.getEmail());
        Set<Long> rsvpdEventIds = rsvpdEvents.stream().map(Event::getId).collect(Collectors.toSet());

        Set<Long> tagIds = rsvpdEvents.stream()
                .flatMap(event -> event.getTags().stream())
                .map(Tag::getId)
                .collect(Collectors.toSet());

        List<Event> allPublishedEvents = eventRepository.findAll(); // Get all published events

        List<Event> recommendedEvents = allPublishedEvents.stream()
                .filter(event -> !rsvpdEventIds.contains(event.getId())) // Exclude events user already RSVP'd to
                .filter(event -> event.getTags().stream().anyMatch(tag -> tagIds.contains(tag.getId()))) // Filter by tags from RSVP'd events
                .collect(Collectors.toList());

        // Calculate category counts
        Map<String, Long> categoryCounts = recommendedEvents.stream()
                .flatMap(event -> event.getTags().stream())
                .map(Tag::getName)
                .collect(Collectors.groupingBy(tagName -> tagName, Collectors.counting()));

        return new RecommendedEvents(recommendedEvents, categoryCounts);
    }

    @Override
    public boolean deleteEventAsAdmin(Long id, String adminUsername, String reason) {
        return eventRepository.deleteEventAsAdmin(id, adminUsername, reason);
    }

    @Override
    public List<Event> getAllEventsIncludingAdminDeleted() {
        return eventRepository.findAllIncludingAdminDeleted();
    }
}