package au.edu.rmit.sept.webapp.controllers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;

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
        public String rsvpDashboard(
        @RequestParam(value = "q", required = false) String q,
        @RequestParam(value = "status", required = false) String status,
        Model model) {

        // ask service for filtered RSVPs (status may be "Going", "Interested", "Cancelled", or null/"")
        List<Rsvp> rsvps = rsvpService.getByFilters(q, (status == null || status.isBlank()) ? null : status.trim());

        // event titles map (unchanged)
        Map<Long, String> eventTitles = new HashMap<>();
        for (Rsvp r : rsvps) {
            Long eid = r.getEventId();
            if (!eventTitles.containsKey(eid)) {
                Event e = eventService.getEventById(eid);
                String title = (e != null && e.getTitle() != null) ? e.getTitle() : ("Event #" + eid);
                eventTitles.put(eid, title);
            }
        }

        // echo inputs back
        model.addAttribute("rsvps", rsvps);
        model.addAttribute("eventTitles", eventTitles);
        model.addAttribute("q", (q == null) ? "" : q);
        model.addAttribute("status", (status == null) ? "" : status.trim());

        return "organiser/rsvps-dashboard";
    }
}
