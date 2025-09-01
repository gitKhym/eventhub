package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class EventController {

    private final EventService eventService;

    @Autowired
    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/events")
    public String getAllEvents(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "category", required = false) String category,
            Model model) {

        List<Event> events;

        if (search != null && !search.isEmpty() && category != null && !category.isEmpty()) {
            // Both search and category provided
            events = eventService.searchEventsByCategory(search, category);
        } else if (search != null && !search.isEmpty()) {
            // Only search
            events = eventService.searchEvents(search);
        } else if (category != null && !category.isEmpty()) {
            // Only category filter
            events = eventService.getEventsByCategory(category);
        } else {
            // No filter → get all
            events = eventService.getAllEvents();
        }

        model.addAttribute("events", events);
        return "events/events"; // Thymeleaf template
    }
}
