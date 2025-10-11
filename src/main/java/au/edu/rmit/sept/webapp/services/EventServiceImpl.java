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
            return new RecommendedEvents(List.of(), Map.of());
        }

        List<Event> rsvpdEvents = rsvpRepository.findByUserEmail(user.getEmail());
        Map<String, Long> categoryCounts = new HashMap<>();
        for (Event event : rsvpdEvents) {
            String category = event.getCategory();
            categoryCounts.put(category, categoryCounts.getOrDefault(category, 0L) + 1);
        }

        List<String> categories = new ArrayList<>(categoryCounts.keySet());

        List<Event> recommendedEvents = new ArrayList<>();
        for (String category : categories) {
            List<Event> eventsByCategory = eventRepository.findByCategory(category);
            for (Event event : eventsByCategory) {
                if (!rsvpdEvents.contains(event) && !recommendedEvents.contains(event)) {
                    recommendedEvents.add(event);
                }
            }
        }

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