package au.edu.rmit.sept.webapp.controllers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;
import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.services.TicketServiceImpl;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;
import com.google.zxing.WriterException;
import java.io.IOException;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.EventImage;
import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.models.Tag;
import au.edu.rmit.sept.webapp.services.EventImageService;
import java.util.Set;
import java.util.HashSet;
import au.edu.rmit.sept.webapp.models.RecommendedEvents;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class EventController {

    private final EventService eventService;
    private final RsvpService rsvpService;
    private final FeedbackService feedbackService;
    private final EventImageService eventImageService;

    private final TicketServiceImpl ticketService;

    @Autowired
    public EventController(EventService service, RsvpService rsvpService, FeedbackService feedbackService,
            EventImageService eventImageService, TicketServiceImpl ticketService) {
        this.eventService = service;
        this.rsvpService = rsvpService;
        this.feedbackService = feedbackService;
        this.eventImageService = eventImageService;
        this.ticketService = ticketService;
    }

    @GetMapping("/events")
    public String index(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String deleted,
            Model model,
            HttpSession session) {

        // Check if user is logged in
        if (session.getAttribute("email") == null) {
            return "redirect:/login";
        }

        List<Event> events = eventService.searchEvents(search, category, date)
                .stream()
                .filter(e -> e.getDate() != null && e.getDate().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(Event::getDate))
                .toList();

        model.addAttribute("events", events);
        model.addAttribute("paramSearch", search);
        model.addAttribute("paramCategory", category);
        model.addAttribute("paramDate", date);

        // Add success message if coming from delete
        if ("true".equals(deleted)) {
            model.addAttribute("deleteSuccess", "Event successfully deleted");
        }

        return "events/events";
    }

    @GetMapping("/events/{id}")
    public String eventDetails(@PathVariable("id") Long id,
            @RequestParam(required = false) String edited,
            @RequestParam(required = false) String feedbackSubmitted,
            @RequestParam(required = false) String rsvpCancelled,
            HttpSession session,
            Model model) {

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

        // Add success message if rsvp was cancelled
        if ("true".equals(rsvpCancelled)) {
            model.addAttribute("rsvpCancelled", "Your RSVP has been successfully cancelled");
        }

        String userEmail = (String) session.getAttribute("email");
        Rsvp rsvp = rsvpService.getRsvpByEventAndEmail(id, userEmail);
        model.addAttribute("rsvp", rsvp);

        if (rsvp != null && rsvp.getQrCode() != null) {
            model.addAttribute("qrCodeBase64", Base64.getEncoder().encodeToString(rsvp.getQrCode()));
        }

        boolean hasRsvped = rsvp != null;
        model.addAttribute("hasRsvped", hasRsvped);

        if (event.isRestricted() && userEmail != null) {
            List<Ticket> userTickets = ticketService.getTicketsByEventAndUser(id, userEmail);
            
            List<Map<String, Object>> ticketsWithQrCodes = new ArrayList<>();
            for (Ticket ticket : userTickets) {
                Map<String, Object> ticketData = new HashMap<>();
                ticketData.put("ticketId", ticket.getTicketId());
                ticketData.put("eventId", ticket.getEventId());
                ticketData.put("username", ticket.getUsername());
                ticketData.put("attended", ticket.isAttended());
                
                if (ticket.getQrCode() != null) {
                    String qrCodeBase64 = Base64.getEncoder().encodeToString(ticket.getQrCode());
                    ticketData.put("qrCodeBase64", qrCodeBase64);
                }
                ticketsWithQrCodes.add(ticketData);
            }
            model.addAttribute("tickets", ticketsWithQrCodes);
        }

        // Success message if feedback was submitted
        if ("true".equals(feedbackSubmitted)) {
            model.addAttribute("feedbackSuccessMessage", "Your feedback has been successfully submitted!");
        }

        // Check if event has passed
        boolean eventHasPassed = event.getDate().isBefore(LocalDateTime.now());

        // Check if user has already submitted feedback
        boolean hasSubmittedFeedback = false;
        if (userEmail != null) {
            hasSubmittedFeedback = feedbackService.userHasSubmittedFeedback(id, userEmail);
        }

        // Add flags to model

        model.addAttribute("eventHasPassed", eventHasPassed);
        model.addAttribute("hasSubmittedFeedback", hasSubmittedFeedback);

        model.addAttribute("feedback", new Feedback());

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
            @RequestParam(value = "tickets", defaultValue = "1") int tickets,
            Model model,
            HttpSession session) {
        String email = (String) session.getAttribute("email");
        if (email == null) {
            return "redirect:/login";
        }

        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        if (event.isRestricted()) {
            session.setAttribute("pendingRsvpEventId", id);
            session.setAttribute("pendingRsvpTickets", tickets);
            session.setAttribute("pendingRsvpStatus", status);
            return "redirect:/events/" + id + "/payment";
        }

        Rsvp rsvp = new Rsvp();
        rsvp.setEventId(id);
        rsvp.setAttendeeName((String) session.getAttribute("username"));
        rsvp.setAttendeeEmail(email);
        rsvp.setRsvpStatus(status);
        rsvp.setRsvpAt(LocalDateTime.now());

        rsvpService.saveRsvp(rsvp);
        model.addAttribute("event", event);

        return "events/eventRsvp/event-rsvp-confirmation.html";
    }

    @GetMapping("/events/create")
    public String newEvent(Model model, HttpSession session) {
        // Check if user is logged in
        if (session.getAttribute("email") == null) {
            return "redirect:/login";
        }
        model.addAttribute("event", new Event());
        return "events/create";
    }

    @PostMapping("/events/create")
    public String create(@ModelAttribute("event") Event event,
            @RequestParam(name = "tags", required = false) String tagsString,
            BindingResult bindingResult,
            Model model,
            HttpSession session) {

        if (event.getDate() != null && event.getDate().isBefore(LocalDateTime.now())) {
            bindingResult.rejectValue("date", "event.date.past", "Date must be in the future");
        }

        if (bindingResult.hasErrors()) {
            return "events/create";
        }

        if (tagsString != null && !tagsString.isBlank()) {
            String[] tagNames = tagsString.split(",");
            Set<Tag> tags = new HashSet<>();
            for (String tagName : tagNames) {
                tags.add(new Tag(tagName.trim()));
            }
            event.setTags(tags);
        }

        String currentUser = (String) session.getAttribute("username");
        event.setCreatedBy(currentUser);

        Event saved = eventService.createEvent(event);
        if (saved == null) {
            model.addAttribute("error", "Event could not be saved.");
            return "events/create";
        }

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

        String currentUser = (String) session.getAttribute("username");
        if (!event.getCreatedBy().equals(currentUser)) {
            return "redirect:/events/" + id + "?error=unauthorized";
        }

        model.addAttribute("event", event);

        // Add formatted date string for datetime-local input
        if (event.getDate() != null) {
            String formattedDate = event.getDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
            model.addAttribute("formattedDate", formattedDate);
        }

        if ("true".equals(showDeleteConfirm)) {
            model.addAttribute("showDeleteConfirmation", true);
        }

        return "events/editEvent.html";
    }

    @PostMapping("/events/{id}/edit")
    public String submitEditEvent(@PathVariable("id") Long id,
            @ModelAttribute("event") Event event,
            @RequestParam(name = "tags", required = false) String tagsString,
            BindingResult bindingResult,
            Model model) {

        if (event.getDate() != null && event.getDate().isBefore(LocalDateTime.now())) {
            bindingResult.rejectValue("date", "event.date.past", "Date must be in the future");
        }

        if (bindingResult.hasErrors()) {
            return "events/editEvent";
        }

        if (tagsString != null && !tagsString.isBlank()) {
            String[] tagNames = tagsString.split(",");
            Set<Tag> tags = new HashSet<>();
            for (String tagName : tagNames) {
                tags.add(new Tag(tagName.trim()));
            }
            event.setTags(tags);
        } else {
            event.setTags(new HashSet<>());
        }

        event.setId(id);
        Event updatedEvent = eventService.editEvent(event);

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

        return "redirect:/events/" + id + "?rsvpCancelled=true";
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
        existingRsvp.setRsvpAt(java.time.LocalDateTime.now());
        rsvpService.updateRsvp(existingRsvp);

        return "redirect:/events/" + id + "?rsvpUpdated=true";
    }

    @GetMapping("/rsvpEvents")
    public String getRsvpEvents(Model model, HttpSession session) {
        String userEmail = (String) session.getAttribute("email");
        List<Event> rsvpEvents = rsvpService.getRsvpsForUser(userEmail);

        model.addAttribute("rsvpEvents", rsvpEvents);

        return "events/rsvpEvents";
    }

    @GetMapping("/events/recommended")
    public String getRecommendedEvents(Model model, HttpSession session) {
        String username = (String) session.getAttribute("username");
        if (username == null) {
            return "redirect:/login";
        }

        RecommendedEvents recommendedEvents = eventService.getRecommendedEvents(username);
        model.addAttribute("recommendedEvents", recommendedEvents.getEvents());
        model.addAttribute("categoryCounts", recommendedEvents.getCategoryCounts());

        return "events/recommendedEvents";
    }

    @PostMapping("/events/{id}/feedback")
    public String submitFeedback(
            @PathVariable("id") Long eventId,
            @ModelAttribute("feedback") Feedback feedback,
            BindingResult bindingResult,
            HttpSession session,
            Model model) {

        Event event = eventService.getEventById(eventId);
        if (event == null) {
            model.addAttribute("id", eventId);
            return "error/event-not-found";
        }

        String userEmail = (String) session.getAttribute("email");
        if (userEmail == null || userEmail.isBlank()) {
            return "redirect:/events/" + eventId + "?error=unauthorized";
        }

        // Check if user already submitted feedback
        boolean hasSubmittedFeedback = feedbackService.userHasSubmittedFeedback(eventId, userEmail);
        if (hasSubmittedFeedback) {
            model.addAttribute("event", event);
            model.addAttribute("hasSubmittedFeedback", true);
            model.addAttribute("feedbackError", "You have already submitted feedback for this event.");
            model.addAttribute("feedback", new Feedback());

            // Add other required model attributes for the view
            boolean hasRsvped = rsvpService.hasUserRsvped(eventId, userEmail);
            boolean eventHasPassed = event.getDate().isBefore(LocalDateTime.now());
            model.addAttribute("hasRsvped", hasRsvped);
            model.addAttribute("eventHasPassed", eventHasPassed);

            return "events/eventDetails/event-details";
        }

        // Validate required fields
        if (feedback.getComments() == null || feedback.getComments().trim().isEmpty()) {
            bindingResult.rejectValue("comments", "feedback.comments.required",
                    "Please provide your feedback comments.");
        }

        if (feedback.getRating() == 0) {
            bindingResult.rejectValue("rating", "feedback.rating.required", "Please select a star rating.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("event", event);
            model.addAttribute("hasSubmittedFeedback", false);
            model.addAttribute("showFeedbackForm", true);

            // Add other required model attributes for the view
            boolean hasRsvped = rsvpService.hasUserRsvped(eventId, userEmail);
            boolean eventHasPassed = event.getDate().isBefore(LocalDateTime.now());
            model.addAttribute("hasRsvped", hasRsvped);
            model.addAttribute("eventHasPassed", eventHasPassed);

            return "events/eventDetails/event-details";
        }

        // Save feedback
        feedback.setEventID(eventId);
        feedback.setUser(userEmail);
        feedbackService.createAndSaveFeedback(feedback);

        return "redirect:/events/" + eventId + "?feedbackSubmitted=true";
    }

    @GetMapping("/events/{id}/share-link")
    public ResponseEntity<String> getEventShareLink(@PathVariable("id") Long id, HttpServletRequest request) {
        String baseUrl = String.format("%s://%s:%d", request.getScheme(), request.getServerName(),
                request.getServerPort());
        String eventUrl = baseUrl + "/events/" + id;
        return ResponseEntity.ok(eventUrl);
    }

    @GetMapping("/events/{id}/rsvps/export")
    public ResponseEntity<byte[]> exportRsvpsCsv(@PathVariable("id") Long id, HttpSession session) {
        Event event = eventService.getEventById(id);
        if (event == null) {

            byte[] body = ("Event " + id + " not found").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return ResponseEntity.status(404)
                    .header(HttpHeaders.CONTENT_TYPE, "text/plain; charset=UTF-8")
                    .body(body);
        }

        String currentUser = (String) session.getAttribute("username");
        if (currentUser == null || !Objects.equals(currentUser, event.getCreatedBy())) {

            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, "/events/" + id + "?error=unauthorized")
                    .build();
        }

        List<Rsvp> rsvps = rsvpService.findByEventId(id);

        StringBuilder csv = new StringBuilder();
        csv.append("Name,Email,Status,RSVP At\n");
        var dtf = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        for (Rsvp r : rsvps) {
            String name = csvSafe(r.getAttendeeName());
            String email = csvSafe(r.getAttendeeEmail());
            String status = csvSafe(r.getRsvpStatus());
            String at = (r.getRsvpAt() == null) ? "" : csvSafe(r.getRsvpAt().format(dtf));

            csv.append(name).append(",")
                    .append(email).append(",")
                    .append(status).append(",")
                    .append(at).append("\n");
        }

        byte[] bytes = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"event-" + id + "-rsvps.csv\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .body(bytes);
    }

    private static String csvSafe(String s) {
        if (s == null)
            return "";
        if (!s.isEmpty()) {
            char c = s.charAt(0);
            if (c == '=' || c == '+' || c == '-' || c == '@') {
                s = "'" + s;
            }
        }
        String v = s.replace("\"", "\"\"");
        boolean quote = v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r");
        return quote ? "\"" + v + "\"" : v;

    }

private boolean isOrganiser(HttpSession session, Event event) {
    String username = (String) session.getAttribute("username");
    return username != null && username.equals(event.getCreatedBy());
}

@PostMapping("/events/{id}/images")
public String uploadEventImages(@PathVariable Long id,
                                @RequestParam("files") List<MultipartFile> files,
                                HttpSession session,
                                RedirectAttributes ra) throws Exception {
    String username = (String) session.getAttribute("username");
    if (username == null) return "redirect:/login";

    Event event = eventService.getEventById(id);
    if (event == null) return "redirect:/events?error=notfound";

    if (!isOrganiser(session, event)) {
        return "redirect:/events/" + id + "?error=unauthorized";
    }

    if (event.getDate().isAfter(LocalDateTime.now())) {
        return "redirect:/events/" + id + "?error=not_past";
    }

    Path root = Paths.get(System.getProperty("user.dir")).resolve("uploads").resolve("events").resolve(String.valueOf(id));
    Files.createDirectories(root);

    List<EventImage> toSave = new ArrayList<>();
    for (MultipartFile file : files) {
        if (file.isEmpty()) continue;
        String original = Path.of(file.getOriginalFilename()).getFileName().toString();
        String safeName = UUID.randomUUID() + "_" + original.replaceAll("[\\s]+", "_");
        Path target = root.resolve(safeName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        EventImage img = new EventImage();
        img.setEventId(id);
        img.setFileName(original);
        img.setFilePath("/uploads/events/" + id + "/" + safeName);
        img.setUploadedBy(username);
        img.setUploadedAt(LocalDateTime.now());
        toSave.add(img);
    }
    if (!toSave.isEmpty()) {
        eventImageService.saveAll(toSave);
        ra.addFlashAttribute("successMessage", "Successfully uploaded images");
        return "redirect:/events/" + id + "?imagesUploaded=true";
    } else {
        return "redirect:/events/" + id + "?error=no_files";
    }
}

@GetMapping("/events/{id}/gallery")
public String eventGallery(@PathVariable Long id, Model model) {
    Event event = eventService.getEventById(id);
    if (event == null)
        return "redirect:/events?error=notfound";

    model.addAttribute("event", event);
    model.addAttribute("images", eventImageService.getByEvent(id));
    return "events/eventGallery/eventGallery"; 
}


    @PostMapping("/events/{id}/payment/process")
    public String processPayment(@PathVariable("id") Long id,
                            HttpSession session,
                            Model model) {
        String email = (String) session.getAttribute("email");
        if (email == null) {
            return "redirect:/login";
        }

        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        // Get RSVP details from session
        Integer tickets = (Integer) session.getAttribute("pendingRsvpTickets");
        String status = (String) session.getAttribute("pendingRsvpStatus");
        
        if (tickets == null) {
            tickets = 1;
        }
        if (status == null) {
            status = "Going";
        }

        try {
            Rsvp rsvp = new Rsvp();
            rsvp.setEventId(id);
            rsvp.setAttendeeName((String) session.getAttribute("username"));
            rsvp.setAttendeeEmail(email);
            rsvp.setRsvpStatus(status);
            rsvp.setRsvpAt(LocalDateTime.now());
            Rsvp savedRsvp = rsvpService.saveRsvp(rsvp);

            for (int i = 0; i < tickets; i++) {
                // Create and save ticket (QR code is generated automatically in TicketService)
                ticketService.createTicket(id, email);
            }

            // Clear session attributes
            session.removeAttribute("pendingRsvpEventId");
            session.removeAttribute("pendingRsvpTickets");
            session.removeAttribute("pendingRsvpStatus");

            model.addAttribute("event", event);
            model.addAttribute("ticketCount", tickets);
            return "events/eventRsvp/event-rsvp-confirmation";

        } catch (Exception e) {
            model.addAttribute("error", "Failed to process payment: " + e.getMessage());
            return "events/payment";
        }
    }
    @GetMapping("/events/{id}/payment")
    public String paymentPage(@PathVariable("id") Long id, HttpSession session, Model model) {
        String email = (String) session.getAttribute("email");
        if (email == null) {
            return "redirect:/login";
        }

        Event event = eventService.getEventById(id);
        if (event == null) {
            model.addAttribute("id", id);
            return "error/event-not-found";
        }

        // Get ticket count from session
        Integer tickets = (Integer) session.getAttribute("pendingRsvpTickets");
        if (tickets == null) {
            tickets = 1;
        }

        model.addAttribute("event", event);
        model.addAttribute("tickets", tickets);
        
        // Calculate total cost
        BigDecimal totalCost = event.getCost().multiply(BigDecimal.valueOf(tickets));
        model.addAttribute("totalCost", totalCost);

        return "events/payment";
    }

    @GetMapping("/events/{eventId}/tickets/{ticketId}/scan")
    public String scanTicket(@PathVariable Long eventId, 
                            @PathVariable Long ticketId,
                            RedirectAttributes redirectAttributes) {
        
        try {
            Ticket ticket = ticketService.getTicketById(ticketId);
            
            if (ticket == null) {
                redirectAttributes.addFlashAttribute("error", "Ticket not found");
                return "redirect:/events/" + eventId;
            }
            
            if (!ticket.getEventId().equals(eventId)) {
                redirectAttributes.addFlashAttribute("error", "Invalid ticket for this event");
                return "redirect:/events/" + eventId;
            }
            
            if (ticket.isAttended()) {
                redirectAttributes.addFlashAttribute("info", "Ticket already scanned");
                return "redirect:/events/" + eventId;
            }
            
            ticketService.markTicketAsAttended(ticketId);
            
            redirectAttributes.addFlashAttribute("ticketScanned", true);
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error scanning ticket: " + e.getMessage());
        }
        
        return "redirect:/events/" + eventId;
    }
}
