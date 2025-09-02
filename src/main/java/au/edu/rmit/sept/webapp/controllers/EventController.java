package au.edu.rmit.sept.webapp.controllers;
import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.models.Event;

@Controller
public class EventController {

    @Autowired
    private EventService eventService;

    @GetMapping("/events")
    public String index(Model model) {
        return "events/events.html";
    }

    @GetMapping("/events/{id}")
    public String eventDetails(@PathVariable("id") int id, Model model) {
        Event event = eventService.getEventById(id);
        model.addAttribute("event", event);
        return "events/eventDetails/event-details.html";
    }
}

