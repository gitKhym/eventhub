package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class HomeController {

    private final EventService eventService;

    @Autowired
    public HomeController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/")
    public String home(Model model) {
        // Fetch all upcoming events
        List<Event> events = eventService.getAllEvents();

        // Show only the first 3 (if there are more)
        if (events.size() > 3) {
            events = events.subList(0, 3);
        }

        model.addAttribute("events", events);
        return "welcome/welcome";
    }

    @GetMapping("/home")
    public String homeAlias(Model model) {
        // Same logic for /home
        List<Event> events = eventService.getAllEvents();

        if (events.size() > 3) {
            events = events.subList(0, 3);
        }

        model.addAttribute("events", events);
        return "welcome/welcome";
    }
}
