package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Collections;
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
        // Consider the user "logged in" if we have an email in session
        String email = (String) session.getAttribute("email");
        if (email != null && !email.isBlank()) {
            // Derive username from email local-part (matches the tests: alice@ → "alice")
            String username = email.split("@")[0];

            List<Event> unpublishedEvents = eventService.getUnpublishedEvents(username);
            if (unpublishedEvents == null)
                unpublishedEvents = Collections.emptyList();
            if (unpublishedEvents.size() > 3) {
                unpublishedEvents = unpublishedEvents.subList(0, 3);
            }
            model.addAttribute("unpublishedEvents", unpublishedEvents);

            // RSVPs are not asserted in these tests, but keep it safe and capped
            List<Event> rsvpEvents = rsvpService.getRsvpsForUser(email);
            if (rsvpEvents == null)
                rsvpEvents = Collections.emptyList();
            if (rsvpEvents.size() > 3) {
                rsvpEvents = rsvpEvents.subList(0, 3);
            }
            model.addAttribute("rsvpEvents", rsvpEvents);
        }

        return "welcome/welcome";
    }

    @GetMapping("/home")
    public String homeAlias(Model model) {
        return "welcome/welcome";
    }
}
