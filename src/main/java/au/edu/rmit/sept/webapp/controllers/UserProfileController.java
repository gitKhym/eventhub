package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;
import java.util.*;

@Controller
public class UserProfileController {

    @Autowired
    private RsvpRepository rsvpRepository;

    @GetMapping("/profile")
    public String showProfile(Model model, HttpSession session) {
        String username = (String) session.getAttribute("username");
        String email = (String) session.getAttribute("email");

        model.addAttribute("username", username);
        model.addAttribute("email", email);
        return "profile/profile";
    }

    @GetMapping("/profile/calendar")
    @ResponseBody
    public List<Map<String, Object>> getUserRsvpCalendar(HttpSession session) {
        String email = (String) session.getAttribute("email");
        if (email == null || email.isEmpty()) {
            return Collections.emptyList();
        }

        List<Event> events = rsvpRepository.findByUserEmail(email);
        List<Map<String, Object>> calendarEvents = new ArrayList<>();

        for (Event e : events) {
            if (e.getDate() == null) continue;

            Map<String, Object> map = new HashMap<>();
            map.put("id", e.getId());
            map.put("title", e.getTitle());
            map.put("start", e.getDate().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            map.put("url", "/events/details/" + e.getId());
            map.put("backgroundColor", "#FEC107");
            map.put("borderColor", "#FEC107");
            map.put("textColor", "#000000");
            calendarEvents.add(map);
        }

        return calendarEvents;
    }
}
