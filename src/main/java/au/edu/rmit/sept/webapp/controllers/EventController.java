package au.edu.rmit.sept.webapp.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import java.time.LocalDateTime;

@Controller
public class EventController {

    private final EventService eventService;
    private final RsvpService rsvpService;

    @Autowired
    public EventController(EventService service, RsvpService rsvpService) {
        this.eventService = service;
        this.rsvpService = rsvpService;
    }

    @GetMapping("/events")
    public String index(Model model) {
        return "events/events.html";
    }

    @GetMapping("/events/{id}")
    public String eventDetails(@PathVariable("id") Long id, Model model) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }
        model.addAttribute("event", event);
        return "events/eventDetails/event-details.html";
    }

    @GetMapping("/events/{id}/rsvp")
    public String eventRsvp(@PathVariable("id") Long id, Model model) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }
        model.addAttribute("event", event);
        return "events/eventRsvp/event-rsvp.html";
    }

    @PostMapping("/events/{id}/rsvp/submit")
    public String submitRsvp(@PathVariable("id") Long id,
                            @RequestParam("status") String status,
                            @RequestParam("tickets") int tickets,
                            Model model) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        Rsvp rsvp = new Rsvp();
        rsvp.setEventId(id);
        rsvp.setAttendeeName("Mickey Mouse");
        rsvp.setAttendeeEmail("clubhouse@disney.com");
        rsvp.setRsvpStatus(status);
        rsvp.setRsvpAt(LocalDateTime.now());

        Rsvp savedRsvp = rsvpService.saveRsvp(rsvp);

        model.addAttribute("event", event);
        return "events/eventRsvp/event-rsvp-confirmation.html";
    }

    @GetMapping("/events/create")
    public String newEvent(Model model) {
        model.addAttribute("event", new Event());
        return "events/create";
    }

    @PostMapping("/events/create")
    public String create(@ModelAttribute("event") Event event, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            return "events/create";
        }
        Event saved = eventService.createEvent(event);
        return "redirect:/events/" + saved.getId();
    }
}