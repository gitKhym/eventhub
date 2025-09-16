package au.edu.rmit.sept.webapp.controllers;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpSession;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.services.FeedbackService;

@Controller
@RequestMapping("/organiser")
public class OrganiserRsvpController {

    private final RsvpService rsvpService;
    private final FeedbackService feedbackService;

    @Autowired
    public OrganiserRsvpController(RsvpService rsvpService, FeedbackService feedbackService) {
        this.rsvpService = rsvpService;
        this.feedbackService = feedbackService;
    }

    @GetMapping({ "", "/" })
    public String organiserHome(HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
        }
        model.addAttribute("organiser", organiser); 
        return "organiser/index";
    }

    @GetMapping("/rsvps")
    public String rsvpDashboard(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) String status,
            HttpSession session,
            Model model) {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
            
        }

        List<Rsvp> rsvps = rsvpService.getByOrganiserAndFilters(
                organiser,
                (q == null || q.isBlank()) ? null : q.trim(),
                (status == null || status.isBlank()) ? null : status.trim());

        model.addAttribute("rsvps", rsvps);
        model.addAttribute("q", (q == null) ? "" : q);
        model.addAttribute("status", (status == null) ? "" : status.trim());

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
}
