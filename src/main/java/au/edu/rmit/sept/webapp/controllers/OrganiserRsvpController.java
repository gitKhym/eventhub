package au.edu.rmit.sept.webapp.controllers;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;

// Modified by Saumya once database for RSVP is ready
class RsvpRow {
    public final Long id;
    public final Long eventId;
    public final String eventTitle;
    public final String attendeeName;
    public final String attendeeEmail;
    public final String status;
    public final java.time.LocalDateTime rsvpAt;

    RsvpRow(Rsvp r, String eventTitle) {
    this.id = r.getRsvpId();
    this.eventId = r.getEventId();
    this.eventTitle = eventTitle;
    this.attendeeName = r.getAttendeeName();
    this.attendeeEmail = r.getAttendeeEmail();
    this.status = r.getRsvpStatus();
    this.rsvpAt = r.getRsvpAt();
}
}

@Controller
@RequestMapping("/organiser")
public class OrganiserRsvpController {

    private final RsvpService rsvpService;
    private final EventService eventService;

    @Autowired
    public OrganiserRsvpController(RsvpService rsvpService, EventService eventService) {
        this.rsvpService = rsvpService;
        this.eventService = eventService;
    }

    @GetMapping("/rsvps")
    public String rsvpDashboard(Model model) {
        List<Rsvp> all = rsvpService.getAll();
        List<RsvpRow> rows = new ArrayList<>();
        for (Rsvp r : all) {
            Event e = eventService.getEventById(r.getEventId());
            String title = (e != null && e.getTitle() != null) ? e.getTitle() : ("Event #" + r.getEventId());
            rows.add(new RsvpRow(r, title));
        }
        model.addAttribute("rows", rows);
        return "organiser/rsvps-dashboard";
    }
}
