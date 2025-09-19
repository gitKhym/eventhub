package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.models.Rsvp;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class HomeController {

    private final EventService eventService;
    private final RsvpService rsvpService;

    @Autowired
    public HomeController(EventService eventService, RsvpService rsvpService) {
        this.eventService = eventService;
        this.rsvpService = rsvpService;
    }

    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        // Fetch 3 earliest upcoming events
        List<Event> events = eventService.getAllEvents();
        if (events.size() > 3) {
            events = events.subList(0, 3);
        }
        model.addAttribute("events", events);

        // Fetch 3 earliest unpublished events for logged-in user
        String username = (String) session.getAttribute("username");
        String userEmail = (String) session.getAttribute("email");
        if (username != null) {
            List<Event> unpublishedEvents = eventService.getUnpublishedEvents(username);
            if (unpublishedEvents.size() > 3) {
                unpublishedEvents = unpublishedEvents.subList(0, 3);
            }
            model.addAttribute("unpublishedEvents", unpublishedEvents);

            List<Event> rsvpEvents = rsvpService.getRsvpsForUser(userEmail);
            if (rsvpEvents.size() > 3) {
                rsvpEvents = rsvpEvents.subList(0, 3);
            }
            model.addAttribute("rsvpEvents", rsvpEvents);
        }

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
