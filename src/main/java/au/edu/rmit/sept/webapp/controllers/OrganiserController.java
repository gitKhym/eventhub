package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.TicketServiceImpl;
import au.edu.rmit.sept.webapp.models.Event;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/organiser")
public class OrganiserController {

    private final RsvpService rsvpService;
    private final FeedbackService feedbackService;
    private final EventService eventService;
    private final TicketServiceImpl ticketService;

    @Autowired
    public OrganiserController(RsvpService rsvpService, FeedbackService feedbackService, EventService eventService,
            TicketServiceImpl ticketService) {
        this.rsvpService = rsvpService;
        this.feedbackService = feedbackService;
        this.eventService = eventService;
        this.ticketService = ticketService;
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

    @GetMapping("/rsvps-dashboard")
    public String rsvpDashboard(@RequestParam("eventId") Long eventId,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) String status,
            HttpSession session, Model model) {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank())
            return "redirect:/login";

        List<Rsvp> rsvps = rsvpService.getByOrganiserAndEventIdAndFilters(
                organiser, eventId,
                (q == null || q.isBlank()) ? null : q.trim(),
                (status == null || status.isBlank()) ? null : status.trim());

        Event event = eventService.getEventById(eventId);
        int total, attended;
        if (event != null && event.isRestricted()) {
            total = ticketService.countByEvent(eventId);
            attended = ticketService.countAttendedByEvent(eventId);
        } else {
            total = rsvps.size();
            attended = (int) rsvps.stream().filter(Rsvp::isAttended).count();
        }

        model.addAttribute("rsvps", rsvps);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("status", status == null ? "" : status.trim());
        model.addAttribute("totalRsvps", total);
        model.addAttribute("attendedCount", attended);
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

    @GetMapping("/events-for-rsvps")
    public String eventsForRsvps(HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            return "redirect:/login";
        }
        model.addAttribute("events", eventService.getEventsByCreator(organiser)); // this bit
        return "organiser/event-list";
    }

    @GetMapping("/events/{eventId}/scanner")
    public String scannerPage(@PathVariable Long eventId, HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank())
            return "redirect:/login";
        model.addAttribute("eventId", eventId);
        return "organiser/qr-scanner";
    }

    @PostMapping(path = "/events/{eventId}/scanner/verify", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> verifyScan(@PathVariable Long eventId,
            @RequestBody Map<String, String> body,
            HttpSession session) {
        Map<String, Object> resp = new HashMap<>();
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            resp.put("ok", false);
            resp.put("message", "Not authenticated.");
            return resp;
        }

        String payload = body.get("payload");
        boolean ok;

        if (payload != null && payload.startsWith("TKT:")) {
            ok = ticketService.validateAndCheckIn(eventId, payload);
        } else {
            ok = rsvpService.validateAndCheckIn(eventId, payload);
        }

        resp.put("ok", ok);
        resp.put("message", ok ? "Check-in successful." : "Invalid QR or wrong event.");
        return resp;
    }

    @GetMapping("/events/{eventId}/attendees")
    public String attendeesPage(@PathVariable Long eventId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(name = "onlyCheckedIn", required = false) Boolean onlyCheckedIn,
            HttpSession session,
            Model model) {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank())
            return "redirect:/login";

        boolean effectiveOnlyCheckedIn = true;

        var rows = rsvpService.getAttendeeRowsForEvent(organiser, eventId, q, status, effectiveOnlyCheckedIn);

        List<Rsvp> rsvps = rsvpService.getByOrganiserAndEventIdAndFilters(
                organiser, eventId,
                (q == null || q.isBlank()) ? null : q.trim(),
                (status == null || status.isBlank()) ? null : status.trim());

        Event event = eventService.getEventById(eventId);
        int total, attended;
        if (event != null && event.isRestricted()) {
            total = ticketService.countByEvent(eventId);
            attended = ticketService.countAttendedByEvent(eventId);
        } else {
            total = rsvps.size();
            attended = (int) rsvps.stream().filter(Rsvp::isAttended).count();
        }
        model.addAttribute("rows", rows);
        model.addAttribute("eventId", eventId);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("onlyCheckedIn", effectiveOnlyCheckedIn); // always true now
        model.addAttribute("attendedCount", attended);
        model.addAttribute("totalRsvps", total);
        return "organiser/attendees";
    }

    private static String csv(String s) {
        if (s == null)
            return "";
        boolean needQuotes = s.indexOf(',') >= 0
                || s.indexOf('"') >= 0
                || s.indexOf('\n') >= 0
                || s.indexOf('\r') >= 0;
        String t = s.replace("\"", "\"\"");
        return needQuotes ? ("\"" + t + "\"") : t;
    }

    @GetMapping(value = "/events/{eventId}/attendees.csv")
    public void attendeesCsv(@PathVariable Long eventId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(name = "onlyCheckedIn", required = false) Boolean onlyCheckedIn,
            HttpSession session,
            HttpServletResponse response) throws java.io.IOException {

        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        boolean effectiveOnlyCheckedIn = true;
        var rows = rsvpService.getAttendeeRowsForEvent(organiser, eventId, q, status, effectiveOnlyCheckedIn);

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"attendees-" + eventId + ".csv\"");

        var df = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        var w = response.getWriter();
        w.write('\uFEFF');

        w.println("Full Name,Email,RSVP Status,RSVP Time,Tickets Total,Tickets Checked In,RSVP Attended");
        for (var r : rows) {
            String when = (r.getRsvpAt() == null) ? "" : df.format(r.getRsvpAt());
            w.println(csv(r.getAttendeeName()) + "," +
                    csv(r.getAttendeeEmail()) + "," +
                    csv(r.getRsvpStatus()) + "," +
                    csv(when) + "," +
                    r.getTicketsTotal() + "," +
                    r.getTicketsCheckedIn() + "," +
                    (r.isAttended() ? "Yes" : "No"));
        }
        w.flush();
    }

    @GetMapping("/my-events")
    public String myEvents(@RequestParam(name = "page", defaultValue = "1") int page,
            HttpSession session, Model model) {
        String organiser = (String) session.getAttribute("username");
        if (organiser == null || organiser.isBlank())
            return "redirect:/login";

        final int size = 6;

        var all = eventService.getEventsByCreator(organiser); // returns List<Event>
        int total = all == null ? 0 : all.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) size));

        page = Math.max(1, Math.min(page, totalPages));

        int from = Math.min((page - 1) * size, Math.max(0, total));
        int to = Math.min(from + size, total);
        var slice = (total == 0) ? java.util.List.<au.edu.rmit.sept.webapp.models.Event>of() : all.subList(from, to);

        model.addAttribute("organiser", organiser);
        model.addAttribute("events", slice);
        model.addAttribute("total", total);
        model.addAttribute("page", page);
        model.addAttribute("size", size);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("hasPrev", page > 1);
        model.addAttribute("hasNext", page < totalPages);

        return "organiser/my-events";
    }

}
