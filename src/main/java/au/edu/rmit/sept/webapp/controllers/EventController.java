package au.edu.rmit.sept.webapp.controllers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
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
import jakarta.servlet.http.HttpSession;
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
    public String index(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String deleted,
            Model model) {

        List<Event> events = eventService.searchEvents(search, category, date);

        model.addAttribute("events", events);
        model.addAttribute("paramSearch", search);
        model.addAttribute("paramCategory", category);
        model.addAttribute("paramDate", date);

        if (search != null && !search.isBlank() && search.trim().length() < 3) {
            model.addAttribute("shortKeywordWarning", true);
        }

        // Add success message if coming from delete
        if ("true".equals(deleted)) {
            model.addAttribute("deleteSuccess", "Event successfully deleted");
        }

        return "events/events";
    }

    @GetMapping("/events/{id}")
    public String eventDetails(@PathVariable("id") Long id,
            @RequestParam(required = false) String edited,
            Model model, HttpSession session) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        model.addAttribute("event", event);

        // Add success message if coming from edit
        if ("true".equals(edited)) {
            model.addAttribute("successMessage", "Event successfully edited");
        }

        String userEmail = (String) session.getAttribute("email");
        boolean hasRsvped = rsvpService.hasUserRsvped(id, userEmail);
        model.addAttribute("hasRsvped", hasRsvped);

        return "events/eventDetails/event-details";
    }

    public String eventRsvp(@PathVariable Long id, Model model, HttpSession session) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        String email = (String) session.getAttribute("email");
        Rsvp rsvp = rsvpService.getRsvpByEventAndEmail(id, email);

        model.addAttribute("event", event);
        model.addAttribute("rsvp", rsvp);

        if (rsvp != null) {
            model.addAttribute("rsvpAction", "/events/" + id + "/rsvp/update");
        } else {
            model.addAttribute("rsvpAction", "/events/" + id + "/rsvp/submit");
        }

        return "events/eventRsvp/event-rsvp";
    }

    @PostMapping("/events/{id}/rsvp/submit")
    public String submitRsvp(@PathVariable("id") Long id,
            @RequestParam("status") String status,
            Model model, HttpSession session) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        Rsvp rsvp = new Rsvp();
        rsvp.setEventId(id);
        rsvp.setAttendeeName((String) session.getAttribute("username"));
        rsvp.setAttendeeEmail((String) session.getAttribute("email"));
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
    public String create(@ModelAttribute("event") Event event, BindingResult bindingResult, Model model,
            HttpSession session) {
        if (bindingResult.hasErrors()) {
            return "events/create";
        }
        // Set the creator from session
        String currentUser = (String) session.getAttribute("username");
        event.setCreatedBy(currentUser);

        Event saved = eventService.createEvent(event);
        return "redirect:/events/" + saved.getId();
    }

    @GetMapping("/events/{id}/edit")
    public String editEvent(@PathVariable("id") Long id,
            @RequestParam(required = false) String showDeleteConfirm,
            Model model, HttpSession session) {
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        // Check if user is authorized to edit
        String currentUser = (String) session.getAttribute("username");
        if (!event.getCreatedBy().equals(currentUser)) {
            return "redirect:/events/" + id + "?error=unauthorized";
        }

        model.addAttribute("event", event);

        if ("true".equals(showDeleteConfirm)) {
            model.addAttribute("showDeleteConfirmation", true);
        }

        return "events/editEvent.html";
    }

    @PostMapping("/events/{id}/edit")
    public String submitEditEvent(@PathVariable("id") Long id, @ModelAttribute("event") Event event,
            BindingResult bindingResult, Model model) {

        if (bindingResult.hasErrors()) {
            return "events/editEvent";
        }

        event.setId(id);
        Event updatedEvent = eventService.editEvent(event);

        // Add success message for the redirect
        return "redirect:/events/" + updatedEvent.getId() + "?edited=true";
    }

    @PostMapping("/events/{id}/delete")
    public String deleteEvent(@PathVariable("id") Long id, Model model, HttpSession session) {
        try {
            // Check if event exists before trying to delete
            Event event = eventService.getEventById(id);
            if (event == null) {
                model.addAttribute("id", id);
                return "error/event-not-found";
            }

            // Check authorization
            String currentUser = (String) session.getAttribute("username");
            if (!event.getCreatedBy().equals(currentUser)) {
                return "redirect:/events/" + id + "?error=unauthorized";
            }

            boolean deleted = eventService.deleteEvent(id);

            if (deleted) {
                return "redirect:/events?deleted=true";
            } else {
                model.addAttribute("error", "Failed to delete event");
                model.addAttribute("event", event);
                return "events/editEvent";
            }

        } catch (RuntimeException e) {
            // Handle any exceptions during deletion
            Event event = eventService.getEventById(id);
            if (event == null) {
                model.addAttribute("id", id);
                return "error/event-not-found";
            }

            model.addAttribute("error", "Failed to delete event: " + e.getMessage());
            model.addAttribute("event", event);
            return "events/editEvent";
        }
    }

    @GetMapping("/unpublishedEvents")
    public String getUnpublishedEvents(Model model, HttpSession session) {
        String username = (String) session.getAttribute("username");
        List<Event> unpublishedEvents = eventService.getUnpublishedEvents(username);

        model.addAttribute("allUnpublishedEvents", unpublishedEvents);

        return "events/unpublishedEvents";
    }

    @PostMapping("/events/{id}/rsvp/cancel")
    public String cancelRsvp(@PathVariable Long id, HttpSession session, Model model) {
        String userEmail = (String) session.getAttribute("email");
        if (userEmail == null) {
            return "redirect:/login";
        }

        rsvpService.cancelRsvp(id, userEmail);

        return "redirect:/events/" + id + "?edited=true"; 
    }

    @GetMapping("/events/{id}/rsvp")
    public String rsvpPage(@PathVariable Long id, HttpSession session, Model model) {
        String email = (String) session.getAttribute("email");
        if (email == null) {
            return "redirect:/login";
        }
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        Rsvp rsvp = rsvpService.getRsvpByEventAndEmail(id, email);
        model.addAttribute("event", event);
        model.addAttribute("rsvp", rsvp);

        String rsvpAction = (rsvp != null) ? "/events/" + id + "/rsvp/update" : "/events/" + id + "/rsvp/submit";
        model.addAttribute("rsvpAction", rsvpAction);

        return "events/eventRsvp/event-rsvp";
    }

    @PostMapping("/events/{id}/rsvp/update")
    public String updateRsvp(@PathVariable("id") Long id,
                            @RequestParam("status") String status,
                            HttpSession session,
                            Model model) {

        String userEmail = (String) session.getAttribute("email");
        if (userEmail == null) {
            return "redirect:/login";
        }
        
        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        Rsvp existingRsvp = rsvpService.getRsvpByEventAndEmail(id, userEmail);
        if (existingRsvp == null) {
            return "redirect:/events/" + id + "/rsvp";
        }

        existingRsvp.setRsvpStatus(status);
        existingRsvp.setRsvpAt(LocalDateTime.now());
        rsvpService.updateRsvp(existingRsvp);

        model.addAttribute("event", event);
        return "events/eventRsvp/event-rsvp-confirmation.html";
    }
}
