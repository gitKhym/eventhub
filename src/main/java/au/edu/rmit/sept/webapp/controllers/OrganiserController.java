package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.services.EventService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/organiser")
public class OrganiserController {

    private final RsvpService rsvpService;
    private final FeedbackService feedbackService;
    private final EventService eventService;

    @Autowired
    public OrganiserController(RsvpService rsvpService, FeedbackService feedbackService, EventService eventService) {
        this.rsvpService = rsvpService;
        this.feedbackService = feedbackService;
        this.eventService = eventService;
    }

    @GetMapping({"", "/"})
    public String organiserHome(HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
        }
        model.addAttribute("organiser", organiser);
        return "organiser/index";
    }

    @GetMapping("/rsvps-dashboard")
    public String rsvpDashboard(
            @RequestParam(value = "eventId") Long eventId,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) String status,
            HttpSession session,
            Model model) {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";

        }

        List<Rsvp> rsvps = rsvpService.getByOrganiserAndEventIdAndFilters(
                organiser,
                eventId,
                (q == null || q.isBlank()) ? null : q.trim(),
                (status == null || status.isBlank()) ? null : status.trim());

        int totalRsvps = rsvps.size();
        int attendedCount = (int) rsvps.stream().filter(Rsvp::isAttended).count();

        model.addAttribute("rsvps", rsvps);
        model.addAttribute("q", (q == null) ? "" : q);
        model.addAttribute("status", (status == null) ? "" : status.trim());
        model.addAttribute("totalRsvps", totalRsvps);
        model.addAttribute("attendedCount", attendedCount);
        model.addAttribute("eventId", eventId);

        return "organiser/rsvps-dashboard";
    }

    @GetMapping("/feedback")
    public String feedbackDashboard(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "rating", required = false) Integer rating,
            HttpSession session,
            Model model) {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
        }

        List<Feedback> feedbacks = feedbackService.findByOrganiserAndFilters(
                organiser,
                (q == null || q.isBlank()) ? null : q.trim(),
                rating);

        model.addAttribute("feedbacks", feedbacks);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("rating", rating == null ? "" : rating);

        return "organiser/feedback-dashboard";
    }

    @GetMapping("/rsvp/{rsvpId}/check-in")
    public String checkInRsvp(@PathVariable("rsvpId") Long rsvpId, RedirectAttributes redirectAttributes) {
        Rsvp rsvp = rsvpService.getRsvpById(rsvpId);
        if (rsvp != null) {
            if (!rsvp.isAttended()) {
                rsvpService.checkInRsvp(rsvpId);
                redirectAttributes.addFlashAttribute("successMessage", "Check-in successful for " + rsvp.getAttendeeName());
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "User " + rsvp.getAttendeeName() + " has already been checked in.");
            }
            return "redirect:/organiser/rsvps-dashboard?eventId=" + rsvp.getEventId();
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid RSVP ID.");
            return "redirect:/organiser";
        }
    }

    @GetMapping("/events-for-rsvps")
    public String eventsForRsvps(HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
        }
        model.addAttribute("events", eventService.getEventsByCreator(organiser)); // this bit
        return "organiser/event-list";
    }
}
